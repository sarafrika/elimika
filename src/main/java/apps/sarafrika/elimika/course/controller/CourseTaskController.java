package apps.sarafrika.elimika.course.controller;

import apps.sarafrika.elimika.course.dto.CourseTaskDTO;
import apps.sarafrika.elimika.course.dto.CourseTaskRequest;
import apps.sarafrika.elimika.course.internal.CourseTaskService;
import apps.sarafrika.elimika.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** The builder's Assessment tasks step: the course's tasks across lessons and components. */
@RestController
@RequestMapping(CourseTaskController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Course Gradebook")
public class CourseTaskController {

    public static final String API_ROOT_PATH = "/api/v1/courses";
    static final String MANAGE = "@courseSecurityService.canManageCourseGradebook(#courseUuid) or @domainSecurityService.isPlatformAdmin()";

    private final CourseTaskService tasks;

    @Operation(operationId = "listCourseTasks", summary = "List a course's assessment tasks",
            description = "Every active task across the course's components, in lesson order, with its lesson, component, instrument, "
                    + "the outcomes and competencies it tracks, its share of the course score and the problems the preview reports on it.")
    @GetMapping("/{courseUuid}/tasks")
    @PreAuthorize("@courseSecurityService.canReadCourseContent(#courseUuid) or @domainSecurityService.isPlatformAdmin()")
    public ResponseEntity<ApiResponse<List<CourseTaskDTO>>> list(@PathVariable UUID courseUuid) {
        return ResponseEntity.ok(ApiResponse.success(tasks.list(courseUuid), "Tasks retrieved successfully"));
    }

    @Operation(operationId = "createCourseTask", summary = "Add an assessment task to a lesson",
            description = "Creates the gradebook line item under the chosen component. A task whose work is submitted (audio, video, file) "
                    + "gets a backing assignment under the lesson so the learner can submit; an observed or quiz task needs none. "
                    + "Criteria and evidence are chosen afterwards on the line item.")
    @PostMapping("/{courseUuid}/tasks")
    @PreAuthorize(MANAGE)
    public ResponseEntity<ApiResponse<CourseTaskDTO>> create(@PathVariable UUID courseUuid, @Valid @RequestBody CourseTaskRequest body) {
        return ResponseEntity.ok(ApiResponse.success(tasks.create(courseUuid, body), "Task created successfully"));
    }

    @Operation(operationId = "updateCourseTask", summary = "Change a task's details",
            description = "An omitted field keeps its value. Changing the component moves the task; the backing assignment follows the title, "
                    + "instructions, due date and maximum score.")
    @PutMapping("/{courseUuid}/tasks/{lineItemUuid}")
    @PreAuthorize(MANAGE)
    public ResponseEntity<ApiResponse<CourseTaskDTO>> update(@PathVariable UUID courseUuid, @PathVariable UUID lineItemUuid,
                                                             @Valid @RequestBody CourseTaskRequest body) {
        return ResponseEntity.ok(ApiResponse.success(tasks.update(courseUuid, lineItemUuid, body), "Task updated successfully"));
    }

    @Operation(operationId = "deleteCourseTask", summary = "Remove a task",
            description = "Deletes the line item and its backing assignment unless a learner has already submitted to it.")
    @DeleteMapping("/{courseUuid}/tasks/{lineItemUuid}")
    @PreAuthorize(MANAGE)
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID courseUuid, @PathVariable UUID lineItemUuid) {
        tasks.delete(courseUuid, lineItemUuid);
        return ResponseEntity.ok(ApiResponse.success(null, "Task removed successfully"));
    }
}
