package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.shared.dto.PagedDTO;
import apps.sarafrika.elimika.course.dto.*;
import apps.sarafrika.elimika.course.service.*;
import apps.sarafrika.elimika.course.model.Course;
import apps.sarafrika.elimika.course.util.enums.ContentStatus;
import apps.sarafrika.elimika.course.util.enums.CourseTrainingApplicationStatus;
import apps.sarafrika.elimika.course.util.enums.TrainingRateUpdateStatus;
import apps.sarafrika.elimika.shared.storage.config.StorageProperties;
import apps.sarafrika.elimika.shared.storage.service.MediaServeService;
import apps.sarafrika.elimika.shared.storage.service.MediaStorageService;
import apps.sarafrika.elimika.shared.storage.service.MediaUploadRequest;
import apps.sarafrika.elimika.shared.storage.service.StorageService;
import apps.sarafrika.elimika.shared.storage.service.StoredMedia;
import apps.sarafrika.elimika.shared.storage.util.MediaCategory;
import apps.sarafrika.elimika.shared.storage.util.MediaOwnerType;
import apps.sarafrika.elimika.shared.storage.util.StoragePathUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

/**
 * REST Controller for comprehensive course management operations.
 */
@RestController
@RequestMapping(CourseController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Management", description = "Complete course lifecycle management including content, assessments, media, analytics, and category management")
public class CourseController {

    public static final String API_ROOT_PATH = "/api/v1/courses";

    private static final String COURSE_QUERY_DOC = """
                **Free-text search (`q`):** served only by the courses search index. The query is matched
                typo-tolerantly and ranked by relevance (unless `sort` names a sortable field: name,
                created_date, price, rating_avg, enrolment_count). With `q` the other parameters must be
                filterable on the index (status, active, admin_approved, is_public, course_creator_uuid,
                category_uuids, difficulty_uuid, is_free, price, uuid, created_at; `lifecycle_stage` and
                `is_published` / `is_draft` / `is_archived` / `is_in_review` are accepted as `status`) or the
                request is a 400 naming the key; visibility rules still apply. There is no database
                fallback: with search or the index's reads off, or the engine down, `q` answers 503
                ("Search is unavailable"). The `_like`, `_startswith` and `_endswith` operators were
                removed and answer 400.
                """;

    private static Map<String, String> queryOnly(String q) {
        return q == null || q.isBlank() ? Map.of() : Map.of("q", q);
    }

    /**
     * A course's outline, readable by teaching staff or by a learner enrolled in it.
     * <p>
     * Previously these endpoints carried no authorization at all, so any authenticated caller could
     * enumerate any course's lessons. The staff clause is domain-based to match
     * {@code learnerContentAccess}, so instructors keep the access they had.
     */
    private static final String COURSE_LEARNER_READ =
            "@learnerContentAccess.isStaff() or @courseSecurityService.canReadCourseAsLearner(#courseUuid)";

    /**
     * A single lesson and its content. Decided on the lesson rather than the path's course, so an
     * unpublished lesson stays invisible to learners even inside a course they are enrolled in.
     * <p>
     * The administrator clause goes through {@code learnerContentAccess} rather than straight to
     * {@code domainSecurityService}, so that it is capped by the dashboard the request came from.
     * Asked of the account, it answered yes on a learner's page too, and handed the lesson body to
     * an administrator who had never enrolled.
     */
    private static final String LESSON_LEARNER_READ =
            "@learnerContentAccess.canReadLesson(#lessonUuid) or @learnerContentAccess.isPlatformAdmin()";

    private final CourseService courseService;
    private final CourseDraftService courseDraftService;
    private final CoursePendingEditService coursePendingEditService;
    private final LessonService lessonService;
    private final LessonContentService lessonContentService;
    private final CourseAssessmentService courseAssessmentService;
    private final CourseRequirementService courseRequirementService;
    private final CourseTrainingRequirementService courseTrainingRequirementService;
    private final CourseTrainingApplicationService courseTrainingApplicationService;
    private final CourseTrainingRateUpdateService courseTrainingRateUpdateService;
    private final CourseTrainerDirectoryService courseTrainerDirectoryService;
    private final CourseEnrollmentService courseEnrollmentService;
    private final CourseCategoryService courseCategoryService;
    private final CourseReviewService courseReviewService;
    private final CourseRecommendationService courseRecommendationService;
    private final CourseContentService courseContentService;
    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final MediaStorageService mediaStorageService;
    private final MediaServeService mediaServeService;

    // ===== COURSE BASIC OPERATIONS =====

    @Operation(
            summary = "Create a new course",
            description = """
                Creates a new course with default DRAFT status and inactive state. Supports multiple categories.
                
                **Category Assignment:**
                - Use `category_uuids` field to assign multiple categories to the course
                - Categories are validated to ensure they exist before assignment
                - A course can belong to multiple categories for better organization and discoverability
                
                **Example Request Body:**
                ```json
                {
                    "name": "Advanced Java Programming",
                    "instructor_uuid": "instructor-uuid-here",
                    "category_uuids": ["java-uuid", "programming-uuid"],
                    "description": "Comprehensive Java course",
                    "duration_hours": 40,
                    "duration_minutes": 0
                }
                ```
                """,
            responses = {
                    @ApiResponse(responseCode = "201", description = "Course created successfully",
                            content = @Content(schema = @Schema(implementation = CourseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid request data or category not found")
            }
    )
    @PreAuthorize("@domainSecurityService.isCourseCreator()")
    @PostMapping
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> createCourse(
            @Valid @RequestBody CourseDTO courseDTO) {
        CourseDTO createdCourse = courseService.createCourse(courseDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdCourse, "Course created successfully"));
    }

    @Operation(
            summary = "Duplicate a course",
            description = """
                    Creates a new **draft** course from one of the caller's existing courses, so a creator
                    can start from it instead of re-entering lessons and assessments.

                    **Copied:** course details, categories, lessons (as unpublished drafts) with their
                    text and link content, quizzes, assignments and practice activities, the assessment
                    structure and line items, requirements, training requirements, prerequisites and
                    skill tags. Rubrics are shared and referenced, not copied.

                    **Not copied:** media and uploaded files (thumbnail, banner, intro video, uploaded
                    lesson files, assignment attachments) — upload them again on the copy; enrollments
                    and learner data; classes and class-specific quizzes, assignments and line items;
                    approval status; version history; and lessons that were removed from the source course.

                    The copy is `draft`, inactive and unapproved, and goes through the normal publish and
                    approval flow. Its name defaults to "Copy of <source name>" and it has no course code
                    unless one is given, because course codes are unique.

                    **Authorization:** Only the owner of the source course.
                    """,
            responses = {
                    @ApiResponse(responseCode = "201", description = "Course duplicated",
                            content = @Content(schema = @Schema(implementation = CourseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid name or course code"),
                    @ApiResponse(responseCode = "403", description = "Not the owner of the source course"),
                    @ApiResponse(responseCode = "404", description = "Source course not found"),
                    @ApiResponse(responseCode = "409", description = "Course code already in use")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping("/{uuid}/duplicate")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> duplicateCourse(
            @Parameter(description = "UUID of the course to copy") @PathVariable UUID uuid,
            @Valid @RequestBody(required = false) CourseDuplicateRequest request) {
        CourseDTO copy = courseService.duplicateCourse(uuid, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(copy, "Course duplicated successfully"));
    }

    @Operation(
            summary = "Get course recommendations for a learner",
            description = """
                Public courses recommended for a learner ("rules-v2"), built from their enrolments and
                progress, prerequisites, co-enrolment, categories, declared skill goals and the
                organisations and instructors they learn with. Courses the learner is enrolled in and
                courses outside their age band never appear. Each item carries `reasons[]`
                (`code`, `text`, `related_uuid`), a `score`, the response's `recommendation_id`
                (quote it on `POST /api/v1/discovery/events`), `surface` and `model_version`.
                A learner with no history gets the most enrolled courses of the last 30 days.

                - `surface=for_you` (default): the personal list, at most 2 per category in the top 6
                  plus one course from a category the learner has not tried.
                - `surface=next_steps`: courses that follow on from the learner's own, including
                  ones with a prerequisite still to finish ("Complete X first").
                - `student_uuid`: a learner's list, for the learner, a guardian whose share scope is
                  FULL or ACADEMICS, or a platform admin.
                - `user_uuid` defaults to the caller; only a platform admin may name another user.
                """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Recommendations retrieved successfully"),
                    @ApiResponse(responseCode = "400", description = "Unknown surface, or both user_uuid and student_uuid"),
                    @ApiResponse(responseCode = "403", description = "Requested a learner the caller may not see")
            }
    )
    @GetMapping("/recommendations")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<java.util.List<RecommendedCourseDTO>>> getCourseRecommendations(
            @Parameter(description = "UUID of the user to recommend for; defaults to the caller")
            @RequestParam(value = "user_uuid", required = false) java.util.UUID userUuid,
            @Parameter(description = "Student profile to recommend for (the learner, a guardian with a FULL or ACADEMICS share, or an admin)")
            @RequestParam(value = "student_uuid", required = false) java.util.UUID studentUuid,
            @Parameter(description = "for_you (default) or next_steps")
            @RequestParam(value = "surface", required = false) String surface,
            @Parameter(description = "Maximum number of recommendations to return (default 6, max 50)")
            @RequestParam(value = "limit", defaultValue = "6") int limit) {
        java.util.List<RecommendedCourseDTO> recommendations =
                courseRecommendationService.recommendForCaller(userUuid, studentUuid, surface, limit);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(recommendations, "Course recommendations retrieved successfully"));
    }

    @Operation(
            summary = "Get course by UUID",
            description = """
                Retrieves a complete course profile including computed properties and category information.
                
                **Response includes:**
                - All course details and metadata
                - `category_uuids`: List of category UUIDs the course belongs to
                - `category_names`: List of category names for display (read-only)
                - `category_count`: Number of categories assigned to the course
                - `has_multiple_categories`: Boolean indicating if course has multiple categories

                **Anonymous callers** (no token) may read public courses only - published, active,
                admin-approved and not a pending-edit draft - and get 404 for anything else. Their copy
                leaves out `minimum_training_fee`, `creator_share_percentage`,
                `instructor_share_percentage`, `revenue_share_notes`, `created_by` and `updated_by`.
                Signed-in callers are unaffected.
                """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Course found"),
                    @ApiResponse(responseCode = "404", description = "Course not found")
            }
    )
    @GetMapping("/{uuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> getCourseByUuid(
            @PathVariable UUID uuid) {
        CourseDTO courseDTO = courseService.getVisibleCourseByUuid(uuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(courseDTO, "Course retrieved successfully"));
    }

    @Operation(
            summary = "Get all courses",
            description = """
                Retrieves paginated list of all courses with category information and filtering support.
                """ + COURSE_QUERY_DOC
    )
    @GetMapping
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseDTO>>> getAllCourses(
            @Parameter(description = "Optional free-text query over name, categories, creator, difficulty, description and objectives")
            @RequestParam(value = "q", required = false) String q,
            Pageable pageable) {
        Page<CourseDTO> courses = courseService.searchVisible(queryOnly(q), pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(courses, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Courses retrieved successfully"));
    }

    @Operation(
            summary = "Update course",
            description = """
                Updates an existing course with selective field updates including category management.

                **Category Updates:**
                - Provide `category_uuids` to completely replace existing categories
                - To add categories, include existing + new category UUIDs
                - To remove all categories, provide an empty array
                - Changes to categories are applied atomically

                **Authorization:** Only the course owner can update the course.
                """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Course updated successfully"),
                    @ApiResponse(responseCode = "404", description = "Course not found"),
                    @ApiResponse(responseCode = "400", description = "Invalid category UUIDs provided"),
                    @ApiResponse(responseCode = "403", description = "Not authorized - only course owner can update")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PutMapping("/{uuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> updateCourse(
            @PathVariable UUID uuid,
            @Valid @RequestBody CourseDTO courseDTO) {
        CourseDTO updatedCourse = courseService.updateCourse(uuid, courseDTO);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedCourse, "Course updated successfully"));
    }

    @Operation(
            summary = "Unpublish course",
            description = """
            Unpublishes a course, changing it from PUBLISHED to DRAFT status.
            
            **Smart Active Status Logic:**
            - If NO active enrollments: Course becomes DRAFT and ACTIVE (available for new enrollments)
            - If HAS active enrollments: Course becomes DRAFT and INACTIVE (existing students continue, no new enrollments)
            
            **Business Rules:**
            - Course status always changes from PUBLISHED to DRAFT
            - Active status depends on current enrollment situation
            - Existing enrollments are never affected
            - Course can be published again later
            
            **Use Cases:**
            - Temporarily remove course from catalog while keeping it available
            - Stop new enrollments while allowing current students to continue
            - Prepare course for updates before republishing
            """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Course unpublished successfully"),
                    @ApiResponse(responseCode = "404", description = "Course not found")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping("/{uuid}/unpublish")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> unpublishCourse(
            @PathVariable UUID uuid) {

        CourseDTO unpublishedCourse = courseService.unpublishCourse(uuid);

        String message = Boolean.TRUE.equals(unpublishedCourse.active()) ?
                "Course unpublished successfully and remains active for new enrollments" :
                "Course unpublished successfully and set to inactive due to existing enrollments";

        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(unpublishedCourse, message));
    }

    @Operation(
            summary = "Archive course",
            description = """
            Archives a course, making it completely unavailable.
            
            **Important:**
            - This is typically a permanent action
            - Course becomes completely inaccessible to new students
            - Existing enrollments may be handled differently based on business rules
            - Course data is preserved for historical/audit purposes
            """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Course archived successfully"),
                    @ApiResponse(responseCode = "404", description = "Course not found")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping("/{uuid}/archive")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> archiveCourse(
            @PathVariable UUID uuid) {

        CourseDTO archivedCourse = courseService.archiveCourse(uuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(archivedCourse, "Course archived successfully"));
    }

    @Operation(
            summary = "Get available status transitions",
            description = """
            Returns the list of valid status transitions for a course based on its current state and business rules.
            
            **Status Transition Rules:**
            - DRAFT → IN_REVIEW, ARCHIVED
            - IN_REVIEW → DRAFT, PUBLISHED, ARCHIVED  
            - PUBLISHED → DRAFT (if no active enrollments), ARCHIVED
            - ARCHIVED → (no transitions - permanent state)
            """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Available transitions retrieved successfully")
            }
    )
    @GetMapping("/{uuid}/status-transitions")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<List<ContentStatus>>> getStatusTransitions(
            @PathVariable UUID uuid) {

        List<ContentStatus> availableTransitions = courseService.getAvailableStatusTransitions(uuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(availableTransitions, "Available status transitions retrieved successfully"));
    }

    @Operation(
            summary = "Delete course",
            description = "Permanently removes a course, its category associations, and all associated data.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Course deleted successfully"),
                    @ApiResponse(responseCode = "404", description = "Course not found")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @DeleteMapping("/{uuid}")
    public ResponseEntity<Void> deleteCourse(@PathVariable UUID uuid) {
        courseService.deleteCourse(uuid);
        return ResponseEntity.noContent().build();
    }

    // ===== COURSE CATEGORY MANAGEMENT =====

    @Operation(
            summary = "Get course categories",
            description = "Retrieves all categories assigned to a specific course."
    )
    @GetMapping("/{courseUuid}/categories")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<List<CourseCategoryMappingDTO>>> getCourseCategories(
            @PathVariable UUID courseUuid) {
        List<CourseCategoryMappingDTO> mappings = courseCategoryService.getCourseCategoryMappings(courseUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(mappings, "Course categories retrieved successfully"));
    }

    @Operation(
            summary = "Remove category from course",
            description = "Removes a specific category from a course without affecting other categories."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/categories/{categoryUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<String>> removeCategoryFromCourse(
            @PathVariable UUID courseUuid,
            @PathVariable UUID categoryUuid) {
        courseCategoryService.removeCategoryFromCourse(courseUuid, categoryUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success("Category removed from course successfully", "Category association deleted"));
    }

    @Operation(
            summary = "Remove all categories from course",
            description = "Removes all category associations from a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/categories")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<String>> removeAllCategoriesFromCourse(
            @PathVariable UUID courseUuid) {
        long removedCount = courseCategoryService.getCategoryCountForCourse(courseUuid);
        courseCategoryService.removeAllCategoriesFromCourse(courseUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(String.format("Removed %d categories from course", removedCount),
                        "All category associations deleted"));
    }

    @Operation(
            summary = "Search courses with enhanced category filtering",
            description = """
                Advanced course search with flexible criteria and operators, including category-based filtering.
                
                **Category-Specific Search Examples:**
                - `categoryUuids_in=uuid1,uuid2` - Courses in any of these categories
                - `categoryUuids_contains=uuid` - Courses containing specific category
                - `categoryCount_gte=2` - Courses assigned to 2 or more categories
                - `hasMultipleCategories=true` - Courses with multiple category assignments
                
                **Combined Search Examples:**
                - `status=PUBLISHED&categoryUuids_in=uuid1,uuid2&price_lte=100` - Published courses under $100 in specific categories
                
                For complete operator documentation, see the general course search endpoint.
                """ + COURSE_QUERY_DOC
    )
    @GetMapping("/search")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseDTO>>> searchCourses(
            @Parameter(
                    description = "Optional search parameters for filtering",
                    schema = @Schema(type = "object", additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
                    explode = Explode.TRUE
            )
            @RequestParam Map<String, String> searchParams,
            Pageable pageable) {
        Page<CourseDTO> courses = courseService.searchVisible(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(courses, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course search completed successfully"));
    }

    @Operation(
            summary = "Publish course",
            description = "Publishes a course making it available for enrollment.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Course published successfully"),
                    @ApiResponse(responseCode = "400", description = "Course not ready for publishing")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping("/{uuid}/publish")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> publishCourse(
            @PathVariable UUID uuid) {
        if (!courseService.isCourseReadyForPublishing(uuid)) {
            return ResponseEntity.badRequest()
                    .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                            .error("Course is not ready for publishing.",
                                    null));
        }

        CourseDTO publishedCourse = courseService.publishCourse(uuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(publishedCourse, "Course published successfully"));
    }

    // ===== COURSE MEDIA MANAGEMENT =====

    @Operation(
            summary = "Upload course thumbnail",
            description = """
                Uploads a thumbnail image for the specified course. The thumbnail is typically used in course 
                listings, search results, and course cards throughout the application.
                
                **File Requirements:**
                - Supported formats: JPG, PNG, GIF, WebP
                - Maximum file size: 5MB
                - Recommended dimensions: 400x300 pixels or 4:3 aspect ratio
                - Files will be automatically optimized for web delivery
                
                **Usage Guidelines:**
                - Thumbnails should clearly represent the course content
                - Use high-quality, professional images
                - Avoid images with too much text or small details
                - Consider accessibility and contrast for text overlays
                
                **Storage Details:**
                - Files are stored in the course_thumbnails folder
                - Previous thumbnail will be replaced if a new one is uploaded
                - Generated URL will be automatically set in the course record
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Thumbnail uploaded successfully",
                            content = @Content(schema = @Schema(implementation = CourseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Course not found",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid file format or size exceeds limit",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    )
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping(value = "/{uuid}/thumbnail", consumes = MULTIPART_FORM_DATA_VALUE, produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> uploadCourseThumbnail(
            @Parameter(
                    description = "UUID of the course to upload thumbnail for. Must be an existing course identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001",
                    required = true
            )
            @PathVariable UUID uuid,

            @Parameter(
                    description = "Thumbnail image file to upload. Supported formats: JPG, PNG, GIF, WebP. Maximum size: 5MB.",
                    required = true
            )
            @RequestParam(value = "thumbnail", required = true) MultipartFile thumbnail) {

        CourseDTO updatedCourse = courseService.uploadThumbnail(uuid, thumbnail);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedCourse, "Course thumbnail uploaded successfully"));
    }

    @Operation(
            summary = "Upload course banner",
            description = """
                Uploads a banner image for the specified course. The banner is typically used on the course 
                detail page as a hero image and in promotional materials.
                
                **File Requirements:**
                - Supported formats: JPG, PNG, GIF, WebP
                - Maximum file size: 10MB
                - Recommended dimensions: 1200x400 pixels or 3:1 aspect ratio
                - Files will be automatically optimized for web delivery
                
                **Usage Guidelines:**
                - Banners should be visually striking and professional
                - Consider responsive design - banner should work on mobile and desktop
                - Use images that complement your course branding
                - Ensure good contrast if overlaying text
                
                **Storage Details:**
                - Files are stored in the course_banners folder
                - Previous banner will be replaced if a new one is uploaded
                - Generated URL will be automatically set in the course record
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Banner uploaded successfully",
                            content = @Content(schema = @Schema(implementation = CourseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Course not found",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid file format or size exceeds limit",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    )
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping(value = "/{uuid}/banner", consumes = MULTIPART_FORM_DATA_VALUE, produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> uploadCourseBanner(
            @Parameter(
                    description = "UUID of the course to upload banner for. Must be an existing course identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001",
                    required = true
            )
            @PathVariable UUID uuid,

            @Parameter(
                    description = "Banner image file to upload. Supported formats: JPG, PNG, GIF, WebP. Maximum size: 10MB.",
                    required = true
            )
            @RequestParam(value = "banner", required = true) MultipartFile banner) {

        CourseDTO updatedCourse = courseService.uploadBanner(uuid, banner);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedCourse, "Course banner uploaded successfully"));
    }

    @Operation(
            summary = "Upload course introduction video",
            description = """
                Uploads an introduction video for the specified course. The intro video is used for course 
                previews, marketing, and helping students understand what they'll learn.
                
                **File Requirements:**
                - Supported formats: MP4, WebM, MOV, AVI
                - Maximum file size: 100MB
                - Recommended duration: 1-3 minutes
                - Recommended resolution: 720p or 1080p
                
                **Content Guidelines:**
                - Keep intro videos concise and engaging
                - Clearly explain what students will learn
                - Include instructor introduction if appropriate
                - Ensure good audio quality
                - Consider adding captions for accessibility
                
                **Storage Details:**
                - Files are stored in the course_intro_videos folder
                - Previous intro video will be replaced if a new one is uploaded
                - Generated URL will be automatically set in the course record
                - Consider video compression for optimal streaming performance
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Introduction video uploaded successfully",
                            content = @Content(schema = @Schema(implementation = CourseDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Course not found",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid file format or size exceeds limit",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    )
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping(value = "/{uuid}/intro-video", consumes = MULTIPART_FORM_DATA_VALUE, produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> uploadCourseIntroVideo(
            @Parameter(
                    description = "UUID of the course to upload intro video for. Must be an existing course identifier.",
                    example = "550e8400-e29b-41d4-a716-446655440001",
                    required = true
            )
            @PathVariable UUID uuid,

            @Parameter(
                    description = "Introduction video file to upload. Supported formats: MP4, WebM, MOV, AVI. Maximum size: 100MB.",
                    required = true
            )
            @RequestParam(value = "intro_video", required = true) MultipartFile introVideo) {

        CourseDTO updatedCourse = courseService.uploadIntroVideo(uuid, introVideo);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedCourse, "Course introduction video uploaded successfully"));
    }

    @Operation(
            summary = "Get course media by file name",
            description = """
                Retrieves course media files (thumbnails, banners, intro videos) by their file name. 
                This endpoint serves the actual media files with appropriate content types and caching headers.
                
                **File Types Served:**
                - Course thumbnails from course_thumbnails folder
                - Course banners from course_banners folder  
                - Course intro videos from course_intro_videos folder
                
                **Response Features:**
                - Automatic content type detection
                - Optimized caching headers for performance
                - Support for range requests (for videos)
                - Proper file serving with inline disposition
                
                **Usage:**
                - File names are typically returned from upload endpoints
                - URLs are automatically generated and stored in course records
                - Direct access via this endpoint for custom implementations
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Media file retrieved successfully",
                            content = @Content(mediaType = "application/octet-stream")
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Media file not found",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    )
            }
    )
    @GetMapping("/media/{*filePath}")
    public ResponseEntity<Resource> getCourseMedia(
            @Parameter(
                    description = "Stored relative path of the course media file, or a legacy flat filename from older records.",
                    example = "course_thumbnails/550e8400-e29b-41d4-a716-446655440001.jpg",
                    required = true
            )
            @PathVariable String filePath) {

        return mediaServeService.serve(resolveCourseMediaPath(filePath));
    }

    @Operation(
            summary = "Get uploaded lesson content media",
            description = """
                Retrieves uploaded lesson content files by their stored relative path.
                This is the canonical preview endpoint for course content media such as images,
                PDFs, audio, and video attached during lesson authoring.
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Lesson content media retrieved successfully",
                            content = @Content(mediaType = "application/octet-stream")
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Lesson content media not found",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    )
            }
    )
    @GetMapping("/content-media/{*filePath}")
    public ResponseEntity<Resource> getCourseContentMedia(
            @Parameter(
                    description = "Stored relative path of the lesson content media file.",
                    example = "course_materials/course-uuid/lessons/lesson-uuid/file.pdf",
                    required = true
            )
            @PathVariable String filePath) {

        return mediaServeService.serve(filePath);
    }

    // ===== COURSE LESSONS =====

    @Operation(
            summary = "Add lesson to course",
            description = "Creates a new lesson associated with the specified course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/lessons")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<LessonDTO>> addCourseLesson(
            @PathVariable UUID courseUuid,
            @Valid @RequestBody LessonDTO lessonDTO) {
        // The lesson always belongs to the course in the path, never to whatever the body
        // claims, and lands on the draft when the course is live and awaiting review.
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        LessonDTO createdLesson = lessonService.createLesson(lessonDTO.withCourseUuid(targetCourseUuid));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdLesson, "Lesson added successfully"));
    }

    @Operation(
            summary = "Get course lessons",
            description = "Retrieves all lessons for a specific course in sequence order."
    )
    @GetMapping("/{courseUuid}/lessons")
    @PreAuthorize(COURSE_LEARNER_READ)
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<LessonDTO>>> getCourseLessons(
            @PathVariable UUID courseUuid,
            Pageable pageable) {
        Page<LessonDTO> lessons = lessonService.getCourseLessonsForCaller(courseUuid, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(lessons, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course lessons retrieved successfully"));
    }

    @Operation(
            summary = "Get lesson by UUID",
            description = """
                Retrieves a specific lesson by its UUID within a course context.
                
                **Lesson Retrieval Details:**
                - Returns complete lesson profile including computed properties
                - Validates that the lesson belongs to the specified course
                - Includes lesson content count and duration calculations
                - Provides lesson status and completion tracking information
                
                **Response includes:**
                - Basic lesson information (title, description, objectives)
                - Lesson metadata (duration, sequence number, status)
                - Associated course UUID validation
                - Content summary statistics
                - Computed properties (isCompleted, progressPercentage for authenticated users)
                
                **Use Cases:**
                - Direct lesson navigation from course content
                - Lesson detail page rendering
                - Progress tracking and analytics
                - Content validation and prerequisites checking
                
                **Security Considerations:**
                - Validates lesson belongs to specified course
                - Respects course enrollment status for detailed information
                - May return limited data for unenrolled users depending on course visibility settings
                """,
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Lesson retrieved successfully",
                            content = @Content(schema = @Schema(implementation = LessonDTO.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Lesson not found or does not belong to the specified course",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "403",
                            description = "Access denied - insufficient permissions to view lesson details",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid UUID format provided",
                            content = @Content(schema = @Schema(implementation = apps.sarafrika.elimika.shared.dto.ApiResponse.class))
                    )
            }
    )
    @GetMapping("/{courseUuid}/lessons/{lessonUuid}")
    @PreAuthorize(LESSON_LEARNER_READ)
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<LessonDTO>> getCourseLesson(
            @PathVariable("courseUuid")
            @Schema(description = "UUID of the course containing the lesson",
                    example = "123e4567-e89b-12d3-a456-426614174000")
            UUID courseUuid,

            @PathVariable("lessonUuid")
            @Schema(description = "UUID of the lesson to retrieve",
                    example = "987fcdeb-51a2-43d7-8f9e-123456789abc")
            UUID lessonUuid) {
        LessonDTO lesson = lessonService.getLessonByUuid(lessonUuid);

        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(lesson, "Lesson retrieved successfully"));
    }

    @Operation(
            summary = "Update course lesson",
            description = "Updates a specific lesson within a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PutMapping("/{courseUuid}/lessons/{lessonUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<LessonDTO>> updateCourseLesson(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid,
            @Valid @RequestBody LessonDTO lessonDTO) {
        UUID targetLessonUuid = courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid);
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        LessonDTO updatedLesson = lessonService.updateLesson(targetLessonUuid, lessonDTO.withCourseUuid(targetCourseUuid));
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedLesson, "Lesson updated successfully"));
    }

    @Operation(
            summary = "Delete course lesson",
            description = "Removes a lesson from a course including all associated content."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/lessons/{lessonUuid}")
    public ResponseEntity<Void> deleteCourseLesson(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid) {
        // On a live course this removes the lesson from the draft only; the live lesson is
        // deactivated when an admin approves the edit, so learner progress survives.
        lessonService.deleteLesson(courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid));
        return ResponseEntity.noContent().build();
    }

    // ===== PENDING EDITS (course creator) =====

    @Operation(
            summary = "Get this course's pending edit",
            description = """
                    Returns the edit awaiting admin review for this course, if there is one.

                    While an edit is pending the course stays published and keeps serving its
                    last-approved content to learners. The proposed content lives on the draft
                    course referenced by `draft_course_uuid`, which only the course owner can see.

                    **Authorization:** Only the course owner.
                    """,
            // Response schemas are inferred from the return type so the generated clients see
            // the real ApiResponse envelope rather than the bare payload.
            responses = {
                    @ApiResponse(responseCode = "200", description = "Pending edit retrieved"),
                    @ApiResponse(responseCode = "204", description = "No edit awaiting review"),
                    @ApiResponse(responseCode = "403", description = "Not the course owner")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @GetMapping("/{uuid}/pending-edit")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CoursePendingEditDTO>> getPendingEdit(
            @Parameter(description = "UUID of the course") @PathVariable UUID uuid) {
        return coursePendingEditService.findPending(uuid)
                .map(edit -> ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(edit, "Pending edit retrieved successfully")))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Operation(
            summary = "Withdraw this course's pending edit",
            description = """
                    Abandons the edit awaiting review and discards the draft. The live course is
                    not affected — it was never modified while the edit was pending.

                    **Authorization:** Only the course owner.
                    """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Pending edit withdrawn"),
                    @ApiResponse(responseCode = "404", description = "No edit awaiting review"),
                    @ApiResponse(responseCode = "403", description = "Not the course owner")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @DeleteMapping("/{uuid}/pending-edit")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CoursePendingEditDTO>> withdrawPendingEdit(
            @Parameter(description = "UUID of the course") @PathVariable UUID uuid) {
        CoursePendingEditDTO withdrawn = coursePendingEditService.withdraw(uuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(withdrawn, "Pending edit withdrawn successfully"));
    }

    @Operation(
            summary = "Get this course's approved version history",
            description = """
                    Returns each approved version of the course's content, newest first. A version
                    is recorded every time an admin approves an edit and it is promoted onto the
                    live course.

                    **Authorization:** Only the course owner.
                    """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Version history retrieved"),
                    @ApiResponse(responseCode = "403", description = "Not the course owner")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @GetMapping("/{uuid}/versions")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseVersionSnapshotDTO>>> getCourseVersions(
            @Parameter(description = "UUID of the course") @PathVariable UUID uuid,
            Pageable pageable) {
        Page<CourseVersionSnapshotDTO> versions = coursePendingEditService.getVersions(uuid, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(versions, ServletUriComponentsBuilder.fromCurrentRequestUri().build().toString()),
                        "Course version history retrieved successfully"));
    }

    @Operation(
            summary = "Restore a course version",
            description = """
                    Loads an approved version back into the course's **draft**, ready for review.

                    Restore never touches the live course. The snapshot is materialised into the
                    shadow draft row, so putting an old version back travels the same
                    review-and-promote road as any other edit — `GET /{uuid}/edit/diff` shows what
                    it would change before anyone commits to it, and the live course keeps serving
                    its current content until the edit is approved.

                    Rows the version shares a uuid with are linked back to their live counterparts,
                    so promotion updates them in place and learner progress survives. A lesson the
                    version carries that no longer exists live is re-added; a live lesson the
                    version never had is dropped when the edit is promoted.

                    Fails with 409 if an edit is already open — restoring over it would silently
                    discard work that was never reviewed. Promote or discard that edit first.

                    **Authorization:** Only the course owner.
                    """,
            responses = {
                    @ApiResponse(responseCode = "200", description = "Version restored into the draft"),
                    @ApiResponse(responseCode = "403", description = "Not the course owner"),
                    @ApiResponse(responseCode = "404", description = "No such version for this course"),
                    @ApiResponse(responseCode = "409", description = "An edit is already open")
            }
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#uuid)")
    @PostMapping("/{uuid}/versions/{versionNumber}/restore")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseDTO>> restoreCourseVersion(
            @Parameter(description = "UUID of the course") @PathVariable UUID uuid,
            @Parameter(description = "Version number to restore") @PathVariable Integer versionNumber) {
        Course draft = courseDraftService.restore(uuid, versionNumber);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse.success(
                courseService.getCourseByUuid(draft.getUuid()),
                "Version " + versionNumber + " restored into the draft; review and promote it to go live"));
    }

    // ===== LESSON CONTENT =====

    @Operation(
            summary = "Add content to lesson",
            description = "Adds new content item to a specific lesson with automatic ordering."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/lessons/{lessonUuid}/content")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<LessonContentDTO>> addLessonContent(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid,
            @Valid @RequestBody LessonContentDTO contentDTO) {
        UUID targetLessonUuid = courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid);
        LessonContentDTO createdContent =
                lessonContentService.createLessonContent(contentDTO.withLessonUuid(targetLessonUuid));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdContent, "Content added successfully"));
    }

    @Operation(
            summary = "Upload media for lesson content",
            description = """
                Uploads a media file (PDF, image, audio, video) for a specific lesson and creates a LessonContent record.

                **Use cases:**
                - Course creators attaching PDFs, videos, or audio during course content authoring.
                - Rich text editors (e.g. Tiptap) uploading inline images and receiving a public URL to embed in HTML.

                **File handling:**
                - Files are stored via the platform StorageService under the `course_materials` folder, partitioned by course and lesson UUID.
                - The returned LessonContentDTO will have `file_url`, `mime_type`, and `file_size_bytes` populated.

                To use this for a rich text editor image upload, call this endpoint with an `image` content type
                and then embed the returned `file_url` in the editor HTML.
                """
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping(
            value = "/{courseUuid}/lessons/{lessonUuid}/content/upload",
            consumes = MULTIPART_FORM_DATA_VALUE,
            produces = APPLICATION_JSON_VALUE
    )
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<LessonContentDTO>> uploadLessonMedia(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid,
            @RequestParam("file") MultipartFile file,
            @RequestParam("content_type_uuid") UUID contentTypeUuid,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "is_required", required = false) Boolean isRequired
    ) {
        // On a live course the media attaches to the draft's copy of the lesson, so it is
        // reviewed with the rest of the edit rather than appearing live immediately.
        UUID targetLessonUuid = courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid);

        String folder = storageProperties.getFolders().getCourseMaterials()
                + "/" + courseUuid
                + "/lessons/" + targetLessonUuid;

        StoredMedia storedMedia = mediaStorageService.store(new MediaUploadRequest(
                file, MediaCategory.DOCUMENT, folder, MediaOwnerType.LESSON_CONTENT, targetLessonUuid, null));

        LessonContentDTO requestDto = new LessonContentDTO(
                null,
                targetLessonUuid,
                contentTypeUuid,
                title,
                description,
                null,
                storedMedia.key(),
                storedMedia.sizeBytes(),
                storedMedia.mimeType(),
                null,
                isRequired,
                null,
                null,
                null,
                null
        );

        LessonContentDTO createdContent = lessonContentService.createLessonContent(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdContent, "Lesson media uploaded successfully"));
    }

    @Operation(
            summary = "Get lesson content",
            description = """
                    Retrieves all content for a lesson in display order with computed properties.

                    Restricted to the course owner, a member of an organisation approved to train
                    the course, or a platform admin — so lesson content is never readable by
                    arbitrary authenticated callers.
                    """
    )
    @PreAuthorize(LESSON_LEARNER_READ)
    @GetMapping("/{courseUuid}/lessons/{lessonUuid}/content")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<List<LessonContentDTO>>> getLessonContent(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid) {
        List<LessonContentDTO> content = lessonContentService.getContentByLesson(lessonUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(content, "Lesson content retrieved successfully"));
    }

    @Operation(
            summary = "Get course content scoped to the caller",
            description = """
                    Returns a course's content on whatever footing the caller stands, and says which
                    footing that is.

                    The response carries an `access` string — one of `creator`, `admin`,
                    `organisation`, `instructor`, `student`, `pending`, `applicant` or `prospect` —
                    resolved server-side, first match wins. It is the single input a client needs to
                    decide what page to render; clients must not re-derive it from the signed-in
                    user's domain, because only the server knows whether an application was approved
                    or an approval has since been revoked.

                    - **`creator`, `admin`, `organisation`, `instructor`, `student`:** `full_access`
                      is true and every lesson arrives with its `uuid` and `contents`.
                    - **`pending`, `applicant`, `prospect`:** `full_access` is false and the lessons
                      carry an outline only — title, description, objectives and a content count.
                      Neither the content items nor the lesson `uuid` are transmitted, so there is
                      nothing to filter client-side and nothing to fetch one lesson at a time.

                    Content is read-only here whatever the access; only the course creator can edit it.

                    Open to anonymous callers, who resolve to `prospect` and receive the same public
                    summary the catalogue already shows.

                    A course the public catalogue does not show (a draft, unapproved, inactive or a
                    shadow draft) has no public summary. A signed-in `prospect` then receives 200 with
                    an empty payload — `course_uuid`, `access=prospect`, `full_access=false`,
                    `total_lessons=0`, no lessons, no reviews and no `course` profile. An anonymous
                    caller receives 404.
                    """
    )
    @PreAuthorize("permitAll()")
    @GetMapping("/{courseUuid}/content")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<OrganisationCourseContentDTO>> getCourseContent(
            @PathVariable UUID courseUuid) {
        OrganisationCourseContentDTO content = courseContentService.getContentForCaller(courseUuid);
        String message = content.fullAccess()
                ? "Full course content retrieved"
                : "Course summary retrieved (caller has no full-content access)";
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse.success(content, message));
    }

    @Operation(
            summary = "Get course content for an organisation (deprecated)",
            deprecated = true,
            description = """
                    **Deprecated — use `GET /api/v1/courses/{courseUuid}/content`.**

                    Superseded because it can only answer for a viewer who has an organisation: a
                    course creator has none, and held at `prospect` forever. Retained as an alias so
                    existing clients keep working; it delegates to the same assembly and returns the
                    same shape, with `access` resolved for the organisation in the path rather than
                    for the caller.

                    Restricted to members of the organisation named in the path (or a platform admin), so
                    one organisation's approval can never be used to read content on another's behalf.
                    """
    )
    @Deprecated(since = "2.142.0", forRemoval = true)
    @SuppressWarnings("removal")
    @PreAuthorize("@organisationSecurityService.canReadOrganisation(#organisationUuid)")
    @GetMapping("/{courseUuid}/organisations/{organisationUuid}/content")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<OrganisationCourseContentDTO>> getOrganisationCourseContent(
            @PathVariable UUID courseUuid,
            @PathVariable UUID organisationUuid) {
        OrganisationCourseContentDTO content =
                courseContentService.getContentForOrganisation(courseUuid, organisationUuid);
        String message = content.fullAccess()
                ? "Full course content retrieved"
                : "Course summary retrieved (organisation not approved to train)";
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse.success(content, message));
    }

    @Operation(
            summary = "Update lesson content",
            description = "Updates a specific content item within a lesson."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PutMapping("/{courseUuid}/lessons/{lessonUuid}/content/{contentUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<LessonContentDTO>> updateLessonContent(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid,
            @PathVariable UUID contentUuid,
            @Valid @RequestBody LessonContentDTO contentDTO) {
        UUID targetContentUuid = courseDraftService.resolveEditableContentUuid(courseUuid, lessonUuid, contentUuid);
        UUID targetLessonUuid = courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid);
        LessonContentDTO updatedContent =
                lessonContentService.updateLessonContent(targetContentUuid, contentDTO.withLessonUuid(targetLessonUuid));
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedContent, "Content updated successfully"));
    }

    @Operation(
            summary = "Delete lesson content",
            description = "Removes content from a lesson."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/lessons/{lessonUuid}/content/{contentUuid}")
    public ResponseEntity<Void> deleteLessonContent(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid,
            @PathVariable UUID contentUuid) {
        lessonContentService.deleteLessonContent(
                courseDraftService.resolveEditableContentUuid(courseUuid, lessonUuid, contentUuid));
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Reorder lesson content",
            description = "Updates the display order of content items within a lesson."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/lessons/{lessonUuid}/content/reorder")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<String>> reorderLessonContent(
            @PathVariable UUID courseUuid,
            @PathVariable UUID lessonUuid,
            @RequestBody List<UUID> contentUuids) {
        UUID targetLessonUuid = courseDraftService.resolveEditableLessonUuid(courseUuid, lessonUuid);
        List<UUID> targetContentUuids = contentUuids.stream()
                .map(contentUuid -> courseDraftService.resolveEditableContentUuid(courseUuid, lessonUuid, contentUuid))
                .toList();
        lessonContentService.reorderContent(targetLessonUuid, targetContentUuids);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success("Content reordered successfully", "Lesson content order updated"));
    }

    // ===== COURSE ASSESSMENTS =====

    @Operation(
            summary = "Add assessment to course",
            description = "Creates a new assessment for the course with optional rubric association."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/assessments")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseAssessmentDTO>> addCourseAssessment(
            @PathVariable UUID courseUuid,
            @Valid @RequestBody CourseAssessmentDTO assessmentDTO) {
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        CourseAssessmentDTO createdAssessment =
                courseAssessmentService.createCourseAssessment(targetCourseUuid, assessmentDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdAssessment, "Assessment added successfully"));
    }

    @Operation(
            summary = "Get course assessments",
            description = "Retrieves all assessments for a specific course."
    )
    @GetMapping("/{courseUuid}/assessments")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseAssessmentDTO>>> getCourseAssessments(
            @PathVariable UUID courseUuid,
            Pageable pageable) {
        Map<String, String> searchParams = Map.of("courseUuid", courseUuid.toString());
        Page<CourseAssessmentDTO> assessments = courseAssessmentService.search(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(assessments, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course assessments retrieved successfully"));
    }

    @Operation(
            summary = "Update course assessment",
            description = "Updates a specific assessment within a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PutMapping("/{courseUuid}/assessments/{assessmentUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseAssessmentDTO>> updateCourseAssessment(
            @PathVariable UUID courseUuid,
            @PathVariable UUID assessmentUuid,
            @Valid @RequestBody CourseAssessmentDTO assessmentDTO) {
        UUID targetCourseUuid = courseDraftService.resolveEditableCourseUuid(courseUuid);
        UUID targetAssessmentUuid = courseDraftService.resolveEditableAssessmentUuid(courseUuid, assessmentUuid);
        CourseAssessmentDTO updatedAssessment =
                courseAssessmentService.updateCourseAssessment(targetCourseUuid, targetAssessmentUuid, assessmentDTO);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedAssessment, "Assessment updated successfully"));
    }

    @Operation(
            summary = "Delete course assessment",
            description = "Removes an assessment from a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/assessments/{assessmentUuid}")
    public ResponseEntity<Void> deleteCourseAssessment(
            @PathVariable UUID courseUuid,
            @PathVariable UUID assessmentUuid) {
        courseAssessmentService.deleteCourseAssessment(
                courseDraftService.resolveEditableAssessmentUuid(courseUuid, assessmentUuid));
        return ResponseEntity.noContent().build();
    }

    // ===== COURSE REQUIREMENTS =====

    @Operation(
            summary = "Add requirement to course",
            description = "Adds a new requirement or prerequisite to a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/requirements")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseRequirementDTO>> addCourseRequirement(
            @PathVariable UUID courseUuid,
            @Valid @RequestBody CourseRequirementDTO requirementDTO) {
        CourseRequirementDTO createdRequirement = courseRequirementService.createCourseRequirement(
                courseDraftService.resolveEditableCourseUuid(courseUuid), requirementDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdRequirement, "Requirement added successfully"));
    }

    @Operation(
            summary = "Get course requirements",
            description = "Retrieves all requirements for a specific course."
    )
    @GetMapping("/{courseUuid}/requirements")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseRequirementDTO>>> getCourseRequirements(
            @PathVariable UUID courseUuid,
            Pageable pageable) {
        Map<String, String> searchParams = Map.of("courseUuid", courseUuid.toString());
        Page<CourseRequirementDTO> requirements = courseRequirementService.search(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(requirements, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course requirements retrieved successfully"));
    }

    @Operation(
            summary = "Update course requirement",
            description = "Updates a specific requirement for a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PutMapping("/{courseUuid}/requirements/{requirementUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseRequirementDTO>> updateCourseRequirement(
            @PathVariable UUID courseUuid,
            @PathVariable UUID requirementUuid,
            @Valid @RequestBody CourseRequirementDTO requirementDTO) {
        CourseRequirementDTO updatedRequirement = courseRequirementService.updateCourseRequirement(
                courseDraftService.resolveEditableCourseUuid(courseUuid),
                courseDraftService.resolveEditableRequirementUuid(courseUuid, requirementUuid),
                requirementDTO);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedRequirement, "Requirement updated successfully"));
    }

    @Operation(
            summary = "Delete course requirement",
            description = "Removes a requirement from a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/requirements/{requirementUuid}")
    public ResponseEntity<Void> deleteCourseRequirement(
            @PathVariable UUID courseUuid,
            @PathVariable UUID requirementUuid) {
        courseRequirementService.deleteCourseRequirement(
                courseDraftService.resolveEditableCourseUuid(courseUuid),
                courseDraftService.resolveEditableRequirementUuid(courseUuid, requirementUuid));
        return ResponseEntity.noContent().build();
    }

    // ===== COURSE TRAINING REQUIREMENTS =====

    @Operation(
            summary = "Add training delivery requirement",
            description = "Adds a new material, equipment, or facility requirement necessary to deliver the course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/training-requirements")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainingRequirementDTO>> addCourseTrainingRequirement(
            @PathVariable UUID courseUuid,
            @Valid @RequestBody CourseTrainingRequirementDTO requirementDTO) {
        CourseTrainingRequirementDTO createdRequirement = courseTrainingRequirementService.create(
                courseDraftService.resolveEditableCourseUuid(courseUuid), requirementDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(createdRequirement, "Training requirement added successfully"));
    }

    @Operation(
            summary = "Get training delivery requirements",
            description = "Retrieves all operational training requirements for a specific course."
    )
    @GetMapping("/{courseUuid}/training-requirements")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseTrainingRequirementDTO>>> getCourseTrainingRequirements(
            @PathVariable UUID courseUuid,
            Pageable pageable) {
        Map<String, String> searchParams = Map.of("courseUuid", courseUuid.toString());
        Page<CourseTrainingRequirementDTO> requirements = courseTrainingRequirementService.search(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(requirements, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course training requirements retrieved successfully"));
    }

    @Operation(
            summary = "Update training delivery requirement",
            description = "Updates a specific training delivery requirement for a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PutMapping("/{courseUuid}/training-requirements/{requirementUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainingRequirementDTO>> updateCourseTrainingRequirement(
            @PathVariable UUID courseUuid,
            @PathVariable UUID requirementUuid,
            @Valid @RequestBody CourseTrainingRequirementDTO requirementDTO) {
        CourseTrainingRequirementDTO updatedRequirement = courseTrainingRequirementService.update(
                courseDraftService.resolveEditableCourseUuid(courseUuid),
                courseDraftService.resolveEditableTrainingRequirementUuid(courseUuid, requirementUuid),
                requirementDTO);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updatedRequirement, "Training requirement updated successfully"));
    }

    @Operation(
            summary = "Delete training delivery requirement",
            description = "Removes a training delivery requirement from a course."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @DeleteMapping("/{courseUuid}/training-requirements/{requirementUuid}")
    public ResponseEntity<Void> deleteCourseTrainingRequirement(
            @PathVariable UUID courseUuid,
            @PathVariable UUID requirementUuid) {
        courseTrainingRequirementService.delete(
                courseDraftService.resolveEditableCourseUuid(courseUuid),
                courseDraftService.resolveEditableTrainingRequirementUuid(courseUuid, requirementUuid));
        return ResponseEntity.noContent().build();
    }

    // ===== COURSE TRAINER DIRECTORY =====

    @Operation(
            summary = "List approved trainers",
            description = """
                    Who is approved to deliver this course: the instructors and organisations a learner,
                    an organisation or the creator would find on the course record.

                    **What each caller gets**
                    - Everyone sees the approved list — name, where the trainer works, when they were
                      approved, and how many active classes they run on this course.
                    - The course creator and platform admins additionally see each trainer's `rate_card`
                      and the `pending_count` of applications still awaiting a decision. For anyone else
                      those keys are **absent from the JSON**, not null and not zero: the rates are never
                      loaded, so there is nothing to redact.

                    **Sorting** is limited to `display_name`, `approved_at` and `active_class_count`.
                    Any other sort property — a rate column above all — is rejected with `400`, because
                    ordering by a hidden field reads it back one comparison at a time.

                    `location` is a place in words, such as the organisation's town or the instructor's
                    stated locality. It is never coordinates.
                    """
    )
    @GetMapping("/{courseUuid}/trainers")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainerDirectoryDTO>> getCourseTrainers(
            @PathVariable UUID courseUuid,
            @PageableDefault(size = 200) Pageable pageable) {

        CourseTrainerDirectoryDTO directory = courseTrainerDirectoryService.getTrainerDirectory(courseUuid, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(directory, "Course trainers retrieved successfully"));
    }

    // ===== COURSE TRAINING APPLICATIONS =====

    @Operation(
            summary = "Submit training application",
            description = """
                    Allows an instructor or organisation to apply for permission to deliver the specified course.
                    
                    **Application Workflow:**
                    - Applicants submit once per course. Rejected applications can be resubmitted, which reopens the request.
                    - Duplicate pending or approved submissions are rejected with clear error messages. Revoked applicants must resubmit to regain access.
                    - Course creators review applications using the approval endpoints below.
                    """
    )
    @PostMapping("/{courseUuid}/training-applications")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainingApplicationDTO>> submitTrainingApplication(
            @PathVariable UUID courseUuid,
            @Valid @RequestBody CourseTrainingApplicationRequest request) {
        CourseTrainingApplicationDTO application = courseTrainingApplicationService.submitApplication(courseUuid, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse
                        .success(application, "Training application submitted successfully"));
    }

    @Operation(
            summary = "List training applications",
            description = """
                    Retrieves applications for a course. Optionally filter by status using `status=pending|approved|rejected|revoked`.

                    Scoped like the search endpoint: the course creator and platform admins read every application in
                    full, an applicant reads its own, and everybody else sees only the *approved* ones - the course's
                    instructor directory - stripped of the rate card and the review notes, which are the applicant's
                    and the course creator's business alone.
                    """
    )
    @GetMapping("/{courseUuid}/training-applications")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseTrainingApplicationDTO>>> listTrainingApplications(
            @PathVariable UUID courseUuid,
            @RequestParam(value = "status", required = false) String status,
            Pageable pageable) {

        Optional<CourseTrainingApplicationStatus> statusFilter = Optional.ofNullable(status)
                .filter(s -> !s.isBlank())
                .map(CourseTrainingApplicationStatus::fromValue);

        Page<CourseTrainingApplicationDTO> applications =
                courseTrainingApplicationService.getApplications(courseUuid, statusFilter, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(applications, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Training applications retrieved successfully"));
    }

    @Operation(
            summary = "Search training applications",
            description = """
                    Advanced search for training applications using flexible operators on any DTO field.
                    Supports filters such as `status`, `applicantType`, `courseUuid`, `applicantUuid`, `course_creator_uuid`,
                    `createdDate_between`, and more.

                    Every caller reads in full only what they are a party to: their own instructor applications,
                    those of organisations they belong to, and every application on courses they created. Platform
                    admins read everything. Approved applications are additionally visible to anyone - that is the
                    course's instructor directory - but with the rate card, the notes and the reviewer stripped off,
                    and with any filter or sort naming one of those fields ignored so the page cannot be used to
                    read them back.
                    """
    )
    @GetMapping("/training-applications/search")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseTrainingApplicationDTO>>> searchTrainingApplications(
            @RequestParam Map<String, String> searchParams,
            Pageable pageable) {

        Page<CourseTrainingApplicationDTO> applications = courseTrainingApplicationService.search(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(applications, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Training application search completed successfully"));
    }

    @Operation(
            summary = "Get training application",
            description = """
                    Retrieves a specific training application for a course. Readable by the course creator, the
                    applicant and platform admins; anyone else receives 404. The course creator's first read is
                    recorded and surfaces as `first_opened_at`.
                    """
    )
    @GetMapping("/{courseUuid}/training-applications/{applicationUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainingApplicationDTO>> getTrainingApplication(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid) {
        CourseTrainingApplicationDTO application = courseTrainingApplicationService.getApplication(courseUuid, applicationUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(application, "Training application retrieved successfully"));
    }

    @Operation(
            summary = "Get training application history",
            description = """
                    The application's history, newest first: submitted, edited, opened_by_creator, approved, rejected,
                    revoked, withdrawn and every rate update step, each with its actor and notes. Readable by the
                    applicant and the course creator; anyone else receives 404.
                    """
    )
    @GetMapping("/{courseUuid}/training-applications/{applicationUuid}/history")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<List<TrainingApplicationEventDTO>>> getTrainingApplicationHistory(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid) {
        List<TrainingApplicationEventDTO> history =
                courseTrainingApplicationService.getApplicationHistory(courseUuid, applicationUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(history, "Training application history retrieved successfully"));
    }

    @Operation(
            summary = "Decide on training application",
            description = """
                    Applies a decision to an instructor or organisation application to deliver the course.
                    Use the `action` query parameter with values `approve`, `reject`, or `revoke`.
                    """
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/training-applications/{applicationUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainingApplicationDTO>> decideOnTrainingApplication(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid,
            @RequestParam("action") String action,
            @Valid @RequestBody(required = false) CourseTrainingApplicationDecisionRequest decisionRequest) {

        CourseTrainingApplicationDecisionRequest payload =
                decisionRequest != null ? decisionRequest : new CourseTrainingApplicationDecisionRequest(null);

        CourseTrainingApplicationDTO application = switch (action.toLowerCase()) {
            case "approve" -> courseTrainingApplicationService.approveApplication(courseUuid, applicationUuid, payload);
            case "reject" -> courseTrainingApplicationService.rejectApplication(courseUuid, applicationUuid, payload);
            case "revoke" -> courseTrainingApplicationService.revokeApplication(courseUuid, applicationUuid, payload);
            default -> throw new IllegalArgumentException("Unsupported action '" + action + "'. Allowed values: approve, reject, revoke.");
        };

        String message = switch (action.toLowerCase()) {
            case "approve" -> "Training application approved successfully";
            case "reject" -> "Training application rejected successfully";
            case "revoke" -> "Training access revoked successfully";
            default -> "Training application updated";
        };

        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse.success(application, message));
    }

    @Operation(
            summary = "Update training application",
            description = """
                    Allows the applicant (instructor or organisation) to edit the rate card and notes on their own
                    training application while it is still PENDING. Requests for applications that are not pending, or
                    that are not owned by the caller, are rejected.
                    """
    )
    @PutMapping("/{courseUuid}/training-applications/{applicationUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseTrainingApplicationDTO>> updateTrainingApplication(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid,
            @Valid @RequestBody CourseTrainingApplicationUpdateRequest request) {
        CourseTrainingApplicationDTO application =
                courseTrainingApplicationService.updateApplication(courseUuid, applicationUuid, request);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(application, "Training application updated successfully"));
    }

    @Operation(
            summary = "Withdraw training application",
            description = """
                    Allows the applicant (instructor or organisation) to withdraw their own training application while
                    it is still PENDING. Only pending applications owned by the caller can be withdrawn.
                    """
    )
    @DeleteMapping("/{courseUuid}/training-applications/{applicationUuid}")
    public ResponseEntity<Void> withdrawTrainingApplication(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid) {
        courseTrainingApplicationService.withdrawApplication(courseUuid, applicationUuid);
        return ResponseEntity.noContent().build();
    }

    // ===== TRAINING RATE UPDATES =====

    @Operation(
            summary = "Propose a rate update",
            description = """
                    Lets an approved applicant (the instructor, or a manager of the applicant organisation) propose a
                    replacement rate card. The body carries the full card as it should read after approval, validated
                    like a new application's card. The application must be APPROVED and have no other pending update.
                    The course creator approves or rejects it; the current rates stay in force until then.
                    """,
            responses = {
                    @ApiResponse(responseCode = "201", description = "Rate update submitted for review"),
                    @ApiResponse(responseCode = "400", description = "Rate card invalid"),
                    @ApiResponse(responseCode = "403", description = "Caller is not the applicant"),
                    @ApiResponse(responseCode = "404", description = "Application not found for this course"),
                    @ApiResponse(responseCode = "409", description = "Application not approved, or an update is already pending")
            }
    )
    @PostMapping("/{courseUuid}/training-applications/{applicationUuid}/rate-updates")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<TrainingRateUpdateDTO>> submitTrainingRateUpdate(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid,
            @Valid @RequestBody TrainingRateUpdateRequest request) {
        TrainingRateUpdateDTO update = courseTrainingRateUpdateService.submitRateUpdate(courseUuid, applicationUuid, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apps.sarafrika.elimika.shared.dto.ApiResponse.success(update, "Rate update submitted for review"));
    }

    @Operation(
            summary = "List rate updates on a training application",
            description = "Every rate update on the application, newest first. Readable by the applicant and the course creator; anyone else receives 404."
    )
    @GetMapping("/{courseUuid}/training-applications/{applicationUuid}/rate-updates")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<List<TrainingRateUpdateDTO>>> listTrainingRateUpdates(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid) {
        List<TrainingRateUpdateDTO> updates = courseTrainingRateUpdateService.getRateUpdates(courseUuid, applicationUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(updates, "Rate updates retrieved successfully"));
    }

    @Operation(
            summary = "List rate updates to review on a course",
            description = "The course creator's queue of rate updates across the course's applications. Filter with `status=pending|approved|rejected|withdrawn`."
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @GetMapping("/{courseUuid}/training-rate-updates")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<TrainingRateUpdateDTO>>> listCourseTrainingRateUpdates(
            @PathVariable UUID courseUuid,
            @RequestParam(value = "status", required = false) String status,
            @PageableDefault(sort = "createdDate", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        Optional<TrainingRateUpdateStatus> statusFilter = Optional.ofNullable(status)
                .filter(value -> !value.isBlank())
                .map(TrainingRateUpdateStatus::fromValue);
        Page<TrainingRateUpdateDTO> updates =
                courseTrainingRateUpdateService.getRateUpdatesForReview(courseUuid, statusFilter, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(updates, ServletUriComponentsBuilder.fromCurrentRequestUri().build().toString()),
                        "Rate updates retrieved successfully"));
    }

    @Operation(
            summary = "Decide on a rate update",
            description = """
                    The course creator approves or rejects a pending rate update with `action=approve|reject`. Approval
                    re-validates the proposed card and copies it onto the application in the same transaction; the
                    application stays APPROVED throughout. Rejection leaves the current rates unchanged.
                    """
    )
    @PreAuthorize("@courseSecurityService.isCourseOwner(#courseUuid)")
    @PostMapping("/{courseUuid}/training-applications/{applicationUuid}/rate-updates/{updateUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<TrainingRateUpdateDTO>> decideOnTrainingRateUpdate(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid,
            @PathVariable UUID updateUuid,
            @RequestParam("action") String action,
            @Valid @RequestBody(required = false) TrainingRateUpdateDecisionRequest decisionRequest) {
        TrainingRateUpdateDTO update = switch (action.toLowerCase()) {
            case "approve" -> courseTrainingRateUpdateService.approveRateUpdate(courseUuid, applicationUuid, updateUuid, decisionRequest);
            case "reject" -> courseTrainingRateUpdateService.rejectRateUpdate(courseUuid, applicationUuid, updateUuid, decisionRequest);
            default -> throw new IllegalArgumentException("Unsupported action '" + action + "'. Allowed values: approve, reject.");
        };
        String message = "approve".equalsIgnoreCase(action) ? "Rate update approved" : "Rate update rejected";
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse.success(update, message));
    }

    @Operation(
            summary = "Withdraw a rate update",
            description = "The applicant withdraws their own pending rate update. Only pending updates can be withdrawn."
    )
    @DeleteMapping("/{courseUuid}/training-applications/{applicationUuid}/rate-updates/{updateUuid}")
    public ResponseEntity<Void> withdrawTrainingRateUpdate(
            @PathVariable UUID courseUuid,
            @PathVariable UUID applicationUuid,
            @PathVariable UUID updateUuid) {
        courseTrainingRateUpdateService.withdrawRateUpdate(courseUuid, applicationUuid, updateUuid);
        return ResponseEntity.noContent().build();
    }

    // ===== COURSE ENROLLMENTS =====

    @GetMapping("/enrollments/students/{studentUuid}")
    @PreAuthorize("@domainSecurityService.isStudentWithUuid(#studentUuid) "
            + "or @domainSecurityService.managesOrganisationOfStudent(#studentUuid) "
            + "or @domainSecurityService.isPlatformAdmin()")
    @Operation(summary = "List a learner's course enrolments",
            description = "For the learner, managers of an organisation they belong to, and platform admins. Opening each enrolment's grades is checked separately.")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseEnrollmentDTO>>> getStudentCourseEnrollments(
            @PathVariable UUID studentUuid,
            Pageable pageable) {
        Page<CourseEnrollmentDTO> enrollments = courseEnrollmentService.getEnrollmentsForStudent(studentUuid, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(enrollments, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course enrollments retrieved successfully"));
    }

    @Operation(
            summary = "Get course enrollments",
            description = """
                    Retrieves enrollment data for a specific course with analytics.

                    The roster is scoped to the caller by the enrolment service: the course creator, instructors and
                    organisations approved to deliver the course, and platform admins read every enrolment; a learner
                    enrolled in the course reads only their own; anybody else browsing the catalogue gets the
                    enrolment tally alone, with no learner identity, progress or grade on it.
                    """
    )
    @GetMapping("/{courseUuid}/enrollments")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseEnrollmentDTO>>> getCourseEnrollments(
            @PathVariable UUID courseUuid,
            Pageable pageable) {
        Page<CourseEnrollmentDTO> enrollments = courseEnrollmentService.getCourseEnrollmentsForCaller(courseUuid, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(enrollments, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Course enrollments retrieved successfully"));
    }

    @Operation(
            summary = "Get course completion rate",
            description = "Returns the completion rate percentage for a course."
    )
    @GetMapping("/{courseUuid}/completion-rate")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<Double>> getCourseCompletionRate(
            @PathVariable UUID courseUuid) {
        double completionRate = courseService.getCourseCompletionRate(courseUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(completionRate, "Course completion rate retrieved successfully"));
    }

    // ===== COURSE ANALYTICS =====

    @Operation(
            summary = "Get active courses",
            description = "Retrieves all currently active and published courses."
    )
    @GetMapping("/active")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseDTO>>> getActiveCourses(
            Pageable pageable) {
        Map<String, String> searchParams = Map.of("active", "true", "admin_approved", "true", "status", "PUBLISHED");
        Page<CourseDTO> activeCourses = courseService.searchVisible(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(activeCourses, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Active courses retrieved successfully"));
    }

    @Operation(
            summary = "Get published courses",
            description = """
                Retrieves all published courses available for enrollment.
                """ + COURSE_QUERY_DOC
    )
    @GetMapping("/published")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseDTO>>> getPublishedCourses(
            @Parameter(description = "Optional free-text query over name, categories, creator, difficulty, description and objectives")
            @RequestParam(value = "q", required = false) String q,
            Pageable pageable) {
        Map<String, String> searchParams = new java.util.HashMap<>(Map.of("status", "PUBLISHED", "admin_approved", "true"));
        searchParams.putAll(queryOnly(q));
        Page<CourseDTO> publishedCourses = courseService.searchVisible(searchParams, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(publishedCourses, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Published courses retrieved successfully"));
    }

    @Operation(
            summary = "Get courses by instructor",
            description = """
                Retrieves the courses an instructor may deliver: courses authored by the instructor's
                user, approved for them personally, approved for an organisation they teach for, or
                inside a programme approved on either footing. Limited to the courses the caller may see.
                """
    )
    @GetMapping("/instructor/{instructorUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseDTO>>> getCoursesByInstructor(
            @PathVariable UUID instructorUuid,
            Pageable pageable) {
        Page<CourseDTO> instructorCourses = courseService.getCoursesForInstructor(instructorUuid, pageable);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(instructorCourses, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Instructor courses retrieved successfully"));
    }

    @Operation(
            summary = "Get courses by category",
            description = """
                Retrieves all courses in a specific category.
                
                **Enhanced Category Search:**
                This endpoint now supports the many-to-many relationship, returning courses that have 
                the specified category assigned to them, regardless of what other categories they may also have.
                """
    )
    @GetMapping("/category/{categoryUuid}")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<PagedDTO<CourseDTO>>> getCoursesByCategory(
            @PathVariable UUID categoryUuid,
            Pageable pageable) {

        // Get course UUIDs for this category from the mapping service
        List<UUID> courseUuids = courseCategoryService.getCourseUuidsByCategory(categoryUuid);

        if (courseUuids.isEmpty()) {
            // Return empty page if no courses found for this category
            Page<CourseDTO> emptyCourses = Page.empty(pageable);
            return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                    .success(PagedDTO.from(emptyCourses, ServletUriComponentsBuilder
                                    .fromCurrentRequestUri().build().toString()),
                            "No courses found for this category"));
        }

        // Convert UUIDs to comma-separated string for search
        String courseUuidsList = courseUuids.stream()
                .map(UUID::toString)
                .collect(java.util.stream.Collectors.joining(","));

        Map<String, String> searchParams = Map.of("uuid_in", courseUuidsList);
        Page<CourseDTO> categoryCourses = courseService.searchVisible(searchParams, pageable);

        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(PagedDTO.from(categoryCourses, ServletUriComponentsBuilder
                                .fromCurrentRequestUri().build().toString()),
                        "Category courses retrieved successfully"));
    }

    // ===== COURSE REVIEWS =====

    @Operation(
            summary = "Submit or update a course review",
            description = """
                    Allows enrolled students to leave a review for a course. Each student can leave
                    one review per course and may update it anytime.
                    """
    )
    @PostMapping("/{courseUuid}/reviews")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<CourseReviewDTO>> submitCourseReview(
            @PathVariable UUID courseUuid,
            @Valid @RequestBody CourseReviewDTO reviewDTO) {
        CourseReviewDTO payload = new CourseReviewDTO(
                null,
                courseUuid,
                reviewDTO.studentUuid(),
                reviewDTO.rating(),
                reviewDTO.headline(),
                reviewDTO.comments(),
                reviewDTO.isAnonymous(),
                null,
                null,
                null,
                null
        );

        CourseReviewDTO saved = courseReviewService.saveCourseReview(courseUuid, payload);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(saved, "Course review saved successfully"));
    }

    @Operation(
            summary = "Get reviews for a course",
            description = "Returns all reviews left for the specified course."
    )
    @GetMapping("/{courseUuid}/reviews")
    public ResponseEntity<apps.sarafrika.elimika.shared.dto.ApiResponse<List<CourseReviewDTO>>> getCourseReviews(
            @PathVariable UUID courseUuid) {
        List<CourseReviewDTO> reviews = courseReviewService.getReviewsForCourse(courseUuid);
        return ResponseEntity.ok(apps.sarafrika.elimika.shared.dto.ApiResponse
                .success(reviews, "Course reviews fetched successfully"));
    }

    /**
     * Determines the full storage path for a course media file
     * This method tries different folders based on file patterns or types
     */
    private String resolveCourseMediaPath(String filePath) {
        String normalizedFilePath = StoragePathUtils.normalizeRelativePath(filePath);

        if (normalizedFilePath.contains("/")) {
            return normalizedFilePath;
        }

        return determineLegacyCourseMediaPath(normalizedFilePath);
    }

    private String determineLegacyCourseMediaPath(String fileName) {
        String lowerFileName = fileName.toLowerCase();

        if (lowerFileName.contains("thumbnail")) {
            return storageProperties.getFolders().getCourseThumbnails() + "/" + fileName;
        } else if (lowerFileName.contains("banner")) {
            return storageProperties.getFolders().getCourseThumbnails() + "/" + fileName; // Using same folder
        } else if (storageService.isVideo(fileName)) {
            return storageProperties.getFolders().getCourseMaterials() + "/" + fileName;
        } else if (storageService.isImage(fileName)) {
            return storageProperties.getFolders().getCourseThumbnails() + "/" + fileName;
        } else {
            return storageProperties.getFolders().getCourseMaterials() + "/" + fileName;
        }
    }

}
