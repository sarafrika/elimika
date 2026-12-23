package apps.sarafrika.elimika.timetabling.spi;

import apps.sarafrika.elimika.timetabling.spi.ClassEnrolmentEligibilityDTO;
import apps.sarafrika.elimika.timetabling.spi.EnrollmentDTO;
import apps.sarafrika.elimika.timetabling.spi.EnrollmentRequestDTO;
import apps.sarafrika.elimika.timetabling.spi.StudentScheduleDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service Provider Interface for Timetable operations.
 * <p>
 * This interface defines the public API that other modules can use to interact
 * with the Timetabling module. It provides operations for scheduling classes,
 * managing enrollments, and querying schedules.
 * <p>
 * The SPI follows Spring Modulith patterns for inter-module communication
 * and maintains clean boundaries between modules.
 *
 * @author Wilfred Njuguna
 * @version 1.0
 * @since 2024-09-05
 */
public interface TimetableService {

    // ===== Scheduling Operations =====

    /**
     * Schedules a new class instance on the calendar.
     * This method performs conflict detection to ensure the instructor is available
     * and validates that the class definition exists.
     *
     * @param request The schedule request containing class definition, instructor, and time details
     * @return The created scheduled instance with generated UUID and audit fields
     * @throws IllegalArgumentException if request is null or contains invalid data
     * @throws RuntimeException if class definition is not found or instructor conflicts exist
     */
    ScheduledInstanceDTO scheduleClass(ScheduleRequestDTO request);

    /**
     * Cancels a scheduled instance with the provided reason.
     * This will also cancel all active enrollments for the instance.
     *
     * @param instanceUuid The UUID of the scheduled instance to cancel
     * @param reason The reason for cancellation
     * @throws IllegalArgumentException if instanceUuid is null or reason is empty
     * @throws RuntimeException if scheduled instance is not found or cannot be cancelled
     */
    void cancelScheduledInstance(UUID instanceUuid, String reason);

    /**
     * Updates the status of a scheduled instance (e.g., from SCHEDULED to ONGOING).
     * This is typically used for automated status transitions.
     *
     * @param instanceUuid The UUID of the scheduled instance to update
     * @param newStatus The new status to set
     * @throws IllegalArgumentException if instanceUuid is null or status is invalid
     * @throws RuntimeException if scheduled instance is not found
     */
    void updateScheduledInstanceStatus(UUID instanceUuid, String newStatus);

    /** Names the course lesson a session teaches, so attendance grades that lesson; null clears it. */
    void assignLesson(UUID instanceUuid, UUID lessonUuid);

    /**
     * Reschedules a scheduled class instance while keeping the same UUID and enrollments.
     *
     * @param instanceUuid The UUID of the scheduled instance to reschedule
     * @param request The new time window
     * @return Updated scheduled instance
     * @throws IllegalArgumentException if the request is invalid, conflicts exist, or the instance is not reschedulable
     * @throws RuntimeException if scheduled instance is not found
     */
    ScheduledInstanceDTO rescheduleScheduledInstance(UUID instanceUuid, ScheduledInstanceRescheduleRequestDTO request);

    /**
     * Explicitly starts a scheduled class instance and records the actual start timestamp.
     *
     * @param instanceUuid The UUID of the scheduled instance to start
     * @return Updated scheduled instance
     * @throws IllegalArgumentException if the instance cannot be started
     * @throws RuntimeException if scheduled instance is not found
     */
    ScheduledInstanceDTO startScheduledInstance(UUID instanceUuid);

    /**
     * Explicitly concludes a scheduled class instance and records the actual conclusion timestamp.
     *
     * @param instanceUuid The UUID of the scheduled instance to end
     * @return Updated scheduled instance
     * @throws IllegalArgumentException if the instance cannot be ended
     * @throws RuntimeException if scheduled instance is not found
     */
    ScheduledInstanceDTO endScheduledInstance(UUID instanceUuid);

    // ===== Enrollment Operations =====

    /**
     * Enrolls a student into a class definition.
     * This method performs capacity checks and conflict detection for each scheduled instance and
     * creates enrollments across all sessions tied to the class.
     *
     * @param request The enrollment request containing student and class definition details
     * @return The created enrollments with generated UUID and audit fields
     * @throws IllegalArgumentException if request is null or contains invalid data
     * @throws RuntimeException if any scheduled instance is full or student has conflicts
     */
    List<EnrollmentDTO> enrollStudent(EnrollmentRequestDTO request);

    /**
     * Judges whether a student may join a class, from the records the platform already holds.
     * <p>
     * The same rules {@link #enrollStudent} enforces, evaluated without throwing so they can be
     * shown before any money is taken. Enrolment now happens after payment is captured, which makes
     * a rule discovered at enrolment time a charge with nothing delivered.
     */
    ClassEnrolmentEligibilityDTO getClassEnrolmentEligibility(UUID classDefinitionUuid, UUID studentUuid);

    /**
     * Holds every scheduled seat of a class for a student until the given moment, so a payment in
     * flight cannot lose its place to a concurrent buyer.
     *
     * @return false when any seat could not be held
     */
    boolean reserveSeatsForClass(UUID classDefinitionUuid, UUID studentUuid, java.time.LocalDateTime reservedUntil);

    /**
     * Releases seats held for a student whose payment did not complete.
     */
    void releaseSeatsForClass(UUID classDefinitionUuid, UUID studentUuid);

    /**
     * Enrolls a student into a specific scheduled instance.
     * This is intended for booking-driven enrollments and skips commerce paywall checks.
     *
     * @param instanceUuid The UUID of the scheduled instance
     * @param studentUuid The UUID of the student
     * @return The created enrollment
     * @throws IllegalArgumentException if any parameter is null or invalid
     * @throws RuntimeException if the instance is full, cancelled, or student has conflicts
     */
    EnrollmentDTO enrollStudentInInstance(UUID instanceUuid, UUID studentUuid);

    /**
     * Cancels a student enrollment.
     *
     * @param enrollmentUuid The UUID of the enrollment to cancel
     * @param reason The reason for cancellation
     * @throws IllegalArgumentException if enrollmentUuid is null or reason is empty
     * @throws RuntimeException if enrollment is not found or cannot be cancelled
     */
    void cancelEnrollment(UUID enrollmentUuid, String reason);

    /**
     * Marks attendance for a student enrollment.
     *
     * @param enrollmentUuid The UUID of the enrollment
     * @param attended Whether the student attended (true) or was absent (false)
     * @throws IllegalArgumentException if enrollmentUuid is null
     * @throws RuntimeException if enrollment is not found or attendance already marked
     */
    void markAttendance(UUID enrollmentUuid, boolean attended);

    /** Marks or corrects attendance, with the instrument's condition and a comment as on the register. */
    void markAttendance(UUID enrollmentUuid, boolean attended, InstrumentCondition instrumentCondition, String comment);

    /** Marks a seat ATTENDED, ABSENT or EXCUSED; excused sessions are left out of attendance. */
    void markAttendance(UUID enrollmentUuid, EnrollmentStatus status, InstrumentCondition instrumentCondition, String comment);

    /** As above, noting a late arrival and the minutes attended; the course's attendance policy credits them. */
    void markAttendance(UUID enrollmentUuid, EnrollmentStatus status, InstrumentCondition instrumentCondition, String comment,
                        Boolean late, Integer minutesAttended);

    /** What was taught in a session: its recorded topic, remarks and duration. */
    SessionRecordDTO getSessionRecord(UUID instanceUuid);

    /** Records what was actually taught in a session. */
    SessionRecordDTO recordSession(UUID instanceUuid, String topicCovered, String instructorRemarks);

    // ===== Query Operations =====

    /**
     * Retrieves the schedule for a specific instructor within a date range.
     *
     * @param instructorUuid The UUID of the instructor
     * @param start The start date of the range (inclusive)
     * @param end The end date of the range (inclusive)
     * @return List of scheduled instances for the instructor (empty list if none found)
     * @throws IllegalArgumentException if any parameter is null or start is after end
     */
    List<ScheduledInstanceDTO> getScheduleForInstructor(UUID instructorUuid, LocalDate start, LocalDate end);

    /**
     * Retrieves scheduled-instance enrollments for a specific student ordered by scheduled start time.
     *
     * @param studentUuid The UUID of the student
     * @param pageable pagination information
     * @return Page of scheduled-instance enrollments for the student
     * @throws IllegalArgumentException if studentUuid is null
     */
    Page<EnrollmentDTO> getEnrollmentsForStudent(UUID studentUuid, Pageable pageable);

    /**
     * Retrieves the student's enrollments at class-definition level.
     *
     * @param studentUuid The UUID of the student
     * @param pageable pagination information
     * @return Page of overall class enrollment data grouped by class definition
     * @throws IllegalArgumentException if studentUuid is null
     */
    Page<StudentClassEnrollmentSummaryDTO> getClassEnrollmentsForStudent(UUID studentUuid, Pageable pageable);

    /**
     * Retrieves the student's enrollments at course level.
     *
     * @param studentUuid The UUID of the student
     * @param pageable pagination information
     * @return Page of overall course enrollment data
     * @throws IllegalArgumentException if studentUuid is null
     */
    Page<StudentCourseEnrollmentSummaryDTO> getCourseEnrollmentsForStudent(UUID studentUuid, Pageable pageable);

    /**
     * The learner's current or next sitting of each given class, keyed by class definition UUID.
     * Classes with nothing left to attend are absent. Costs one query regardless of class count.
     */
    Map<UUID, ScheduledInstanceDTO> getNextSessionsForStudent(UUID studentUuid, Collection<UUID> classDefinitionUuids);

    /**
     * Retrieves the schedule for a specific student within a date range.
     * This includes enrollment information and attendance status.
     *
     * @param studentUuid The UUID of the student
     * @param start The start date of the range (inclusive)
     * @param end The end date of the range (inclusive)
     * @return List of student schedule entries (empty list if none found)
     * @throws IllegalArgumentException if any parameter is null or start is after end
     */
    List<StudentScheduleDTO> getScheduleForStudent(UUID studentUuid, LocalDate start, LocalDate end);

    /**
     * Retrieves a specific scheduled instance by its UUID.
     *
     * @param instanceUuid The UUID of the scheduled instance
     * @return The scheduled instance
     * @throws IllegalArgumentException if instanceUuid is null
     * @throws RuntimeException if scheduled instance is not found
     */
    ScheduledInstanceDTO getScheduledInstance(UUID instanceUuid);

    /**
     * Retrieves a specific enrollment by its UUID.
     *
     * @param enrollmentUuid The UUID of the enrollment
     * @return The enrollment
     * @throws IllegalArgumentException if enrollmentUuid is null
     * @throws RuntimeException if enrollment is not found
     */
    EnrollmentDTO getEnrollment(UUID enrollmentUuid);

    /**
     * Retrieves all enrollments for a specific scheduled instance.
     *
     * @param instanceUuid The UUID of the scheduled instance
     * @return List of enrollments for the instance (empty list if none found)
     * @throws IllegalArgumentException if instanceUuid is null
     */
    List<EnrollmentDTO> getEnrollmentsForInstance(UUID instanceUuid);

    /**
     * Searches enrollments with flexible criteria.
     *
     * @param searchParams search parameters for filtering
     * @param pageable pagination information
     * @return Page of enrollments that match the criteria
     */
    Page<EnrollmentDTO> searchEnrollments(Map<String, String> searchParams, Pageable pageable);

    /**
     * Retrieves all enrollments for a class definition across its scheduled instances.
     *
     * @param classDefinitionUuid The UUID of the class definition
     * @return List of enrollments for the class (empty list if none found)
     * @throws IllegalArgumentException if classDefinitionUuid is null
     */
    List<EnrollmentDTO> getEnrollmentsForClass(UUID classDefinitionUuid);

    /**
     * Retrieves distinct active student UUIDs enrolled in a class definition.
     *
     * @param classDefinitionUuid The UUID of the class definition
     * @return distinct active student UUIDs for the class
     * @throws IllegalArgumentException if classDefinitionUuid is null
     */
    List<UUID> getActiveStudentUuidsForClass(UUID classDefinitionUuid);

    /**
     * Retrieves all scheduled instances for a class definition.
     *
     * @param classDefinitionUuid The UUID of the class definition
     * @return List of scheduled instances (empty list if none found)
     * @throws IllegalArgumentException if classDefinitionUuid is null
     */
    List<ScheduledInstanceDTO> getScheduledInstancesForClassDefinition(UUID classDefinitionUuid);

    /**
     * Retrieves scheduled instances for a class definition with pagination.
     *
     * @param classDefinitionUuid The UUID of the class definition
     * @param pageable pagination information
     * @return Page of scheduled instances
     * @throws IllegalArgumentException if classDefinitionUuid is null
     */
    Page<ScheduledInstanceDTO> getScheduledInstancesForClassDefinition(UUID classDefinitionUuid, Pageable pageable);

    /** Every scheduled instance of the given classes in one query, ordered by start time. */
    List<ScheduledInstanceDTO> getScheduledInstancesForClassDefinitions(Collection<UUID> classDefinitionUuids);

    /**
     * Counts scheduled instances for a class definition.
     *
     * @param classDefinitionUuid The UUID of the class definition
     * @return count of scheduled instances
     * @throws IllegalArgumentException if classDefinitionUuid is null
     */
    long countScheduledInstancesForClassDefinition(UUID classDefinitionUuid);

    /**
     * Checks if an instructor has scheduling conflicts with the proposed time slot.
     *
     * @param instructorUuid The UUID of the instructor
     * @param request The schedule request to validate
     * @return true if there are conflicts, false otherwise
     * @throws IllegalArgumentException if any parameter is null
     */
    boolean hasInstructorConflict(UUID instructorUuid, ScheduleRequestDTO request);

    /**
     * Checks if a student has enrollment conflicts with the proposed time slot.
     *
     * @param studentUuid The UUID of the student
     * @param request The schedule request to validate against
     * @return true if there are conflicts, false otherwise
     * @throws IllegalArgumentException if any parameter is null
     */
    boolean hasStudentConflict(UUID studentUuid, ScheduleRequestDTO request);

    /**
     * Blocks an instructor's calendar for non-teaching time.
     *
     * @param instructorUuid The instructor to block
     * @param request Block request payload
     * @return The created blocked entry as a scheduled instance DTO
     */
    apps.sarafrika.elimika.timetabling.spi.ScheduledInstanceDTO blockInstructorTime(UUID instructorUuid, apps.sarafrika.elimika.timetabling.dto.BlockInstructorTimeRequest request);

    /**
     * Gets the current enrollment count for a scheduled instance.
     *
     * @param instanceUuid The UUID of the scheduled instance
     * @return Current active enrollment count
     * @throws IllegalArgumentException if instanceUuid is null
     */
    long getEnrollmentCount(UUID instanceUuid);

    /**
     * Checks if a scheduled instance has available capacity for new enrollments.
     *
     * @param instanceUuid The UUID of the scheduled instance
     * @return true if capacity is available, false otherwise
     * @throws IllegalArgumentException if instanceUuid is null
     */
    boolean hasCapacityForEnrollment(UUID instanceUuid);

    /**
     * Checks if any scheduled instance for a class definition still has capacity.
     *
     * @param classDefinitionUuid The class definition identifier
     * @return true if at least one scheduled instance can accept enrollments
     */
    boolean hasCapacityForClassDefinition(UUID classDefinitionUuid);

    /**
     * Adds a student to the waitlist for all scheduled instances of a class definition
     * when capacity has been reached.
     *
     * @param request enrollment request containing student and class identifiers
     * @return list of waitlist records created
     */
    List<EnrollmentDTO> joinWaitlist(EnrollmentRequestDTO request);

    /**
     * Monthly enrolment trend for an organisation — the number of enrolments per
     * calendar month across all classes the organisation owns.
     *
     * @param organisationUuid the organisation to scope the trend to
     * @param months how many months back to include (inclusive of the current month)
     * @return ordered list of {@link EnrolmentTrendPointDTO}, oldest month first
     */
    List<EnrolmentTrendPointDTO> getEnrolmentTrendsForOrganisation(UUID organisationUuid, int months);

    /**
     * Today's hourly enrolment activity for an organisation — the number of
     * enrolments recorded in each hour of the current day across the organisation's
     * classes.
     *
     * @param organisationUuid the organisation to scope to
     * @return ordered list of {@link TodayGrowthPointDTO}, earliest hour first
     */
    List<TodayGrowthPointDTO> getTodayGrowthForOrganisation(UUID organisationUuid);

    /**
     * Weekly enrolment growth for an organisation — the number of distinct
     * students-per-course enrolled in each ISO week over the requested span,
     * across the organisation's classes.
     *
     * @param organisationUuid the organisation to scope to
     * @param weeks            number of ISO weeks to include (inclusive of the current week)
     * @return ordered list of {@link WeeklyGrowthPointDTO}, oldest week first
     */
    List<WeeklyGrowthPointDTO> getWeeklyGrowthForOrganisation(UUID organisationUuid, int weeks);

    /**
     * Active enrolment counts per class definition for an organisation.
     *
     * @param organisationUuid the organisation to scope to
     * @return one {@link ClassEnrolmentCountDTO} per class definition that has enrolments
     */
    List<ClassEnrolmentCountDTO> getClassEnrolmentCountsForOrganisation(UUID organisationUuid);

    /** Distinct active-enrolment counts for several classes in one query; classes with none map to zero. */
    Map<UUID, Long> getActiveEnrolmentCounts(Collection<UUID> classDefinitionUuids);

    /**
     * Recent activity for an organisation — students enrolling, classes opening and instructors
     * being paid — newest first, capped at {@code limit} events.
     *
     * @param organisationUuid the organisation to scope to
     * @param limit            the maximum number of events to return
     * @return ordered list of {@link OrganisationActivityEventDTO}, newest first
     */
    List<OrganisationActivityEventDTO> getActivityFeedForOrganisation(UUID organisationUuid, int limit);

    /**
     * Per-student enrolment/attendance summaries for an organisation.
     *
     * @param organisationUuid the organisation to scope to
     * @return one {@link StudentEnrolmentSummaryDTO} per student with enrolments
     */
    List<StudentEnrolmentSummaryDTO> getStudentEnrolmentSummariesForOrganisation(UUID organisationUuid);

    /**
     * One student's per-class performance within a single organisation.
     * <p>
     * Scoped by construction: results are joined through the organisation's own class
     * definitions, so a student's learning at any other institution cannot appear here.
     *
     * @param organisationUuid the organisation asking
     * @param studentUuid      the student
     * @return per-class performance, most recently active first
     */
    List<OrganisationStudentPerformanceDTO> getStudentPerformanceForOrganisation(UUID organisationUuid,
                                                                                 UUID studentUuid);
}
