package apps.sarafrika.elimika.course.service;

import apps.sarafrika.elimika.course.dto.CourseEditDiffDTO;
import apps.sarafrika.elimika.course.model.Course;
import tools.jackson.databind.JsonNode;

import java.util.Optional;
import java.util.UUID;

/**
 * Draft-over-live editing for published courses.
 * <p>
 * An edit to a published, admin-approved course is held on a shadow "draft" course row
 * rather than applied to the live row, so the live course keeps serving its last-approved
 * content while the edit awaits review. Approving promotes the draft onto the live course;
 * rejecting simply discards the draft, which is why a rejected edit needs no rollback —
 * the live course was never touched.
 *
 * @see CoursePendingEditService for the review state around a draft
 */
public interface CourseDraftService {

    /**
     * The open draft for a live course, creating one by cloning the live course tree if
     * none exists. Idempotent: repeated calls return the same draft, so a creator making
     * several edits keeps building on one working copy.
     *
     * @param liveCourseUuid the published course being edited
     * @return the draft course row
     */
    Course openDraft(UUID liveCourseUuid);

    /**
     * The open draft for a live course, if one exists.
     */
    Optional<Course> findDraft(UUID liveCourseUuid);

    /**
     * Copies a course into a new, independent draft course owned by the same creator, so a
     * creator can start a course from an existing one instead of re-entering it.
     * <p>
     * The copy carries the authoring tree: categories, lessons (as unpublished drafts) with their
     * text and link content, quizzes, assignments and practice activities, the assessment structure,
     * requirements, training requirements, prerequisites and skill tags. Stored files are left out —
     * course media, uploaded lesson files and assignment attachments — because a shared file would be
     * deleted for both courses when either removes it. Learner data, class-specific quizzes, assignments
     * and line items, approval and version history are not copied either. Rubrics are shared library
     * objects and are referenced, not copied.
     *
     * @param sourceCourseUuid a root course (not a shadow draft)
     * @param name             the copy's name
     * @param courseCode       the copy's code, already normalised and checked for uniqueness; may be null
     * @return the new course
     * @throws apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException if the source does
     *         not exist or is a shadow draft
     */
    Course duplicate(UUID sourceCourseUuid, String name, String courseCode);

    /**
     * Applies the draft's content onto the live course and deletes the draft.
     * <p>
     * The live course row and its lesson uuids are preserved — lessons are matched by
     * {@code sourceLessonUuid} and updated in place — so enrollments, catalogue entries and
     * learner progress stay intact. Writes a {@code CourseVersionSnapshot} of the resulting
     * live tree.
     *
     * @param liveCourseUuid the published course receiving the edit
     * @param pendingEditUuid the edit being promoted, recorded on the snapshot
     */
    void promote(UUID liveCourseUuid, UUID pendingEditUuid);

    /**
     * Deletes the open draft for a course. The live course is not modified.
     */
    void discard(UUID liveCourseUuid);

    /**
     * Serializes a course's full tree — course fields, category uuids, lessons and their
     * content — for the version history. Media fields hold storage keys, not resolved URLs.
     */
    JsonNode snapshotTree(UUID courseUuid);

    /**
     * What the open draft would change about the live course if approved.
     */
    CourseEditDiffDTO diff(UUID liveCourseUuid);

    /**
     * Loads an approved version back into the course's draft, ready for review.
     * <p>
     * Restore deliberately does not touch the live course. It materialises the snapshot into the
     * shadow draft and stops, so putting an old version back travels the same review-and-promote
     * road as any other edit — and a creator can look at the diff before anyone commits to it.
     * <p>
     * Rows the snapshot shares a uuid with are linked back to their live counterparts, so promotion
     * updates them in place and learner progress survives. A lesson the snapshot carries that no
     * longer exists live is re-added; a live lesson the snapshot never had is dropped on promotion.
     *
     * @param liveCourseUuid the published course to restore into
     * @param versionNumber  the version to load, from {@code course_version_snapshots}
     * @return the draft holding the restored content
     * @throws apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException if that version
     *         does not exist for that course
     * @throws IllegalStateException if an edit is already open — restoring would silently discard it
     */
    Course restore(UUID liveCourseUuid, Integer versionNumber);

    /**
     * The course a creator's authoring write should actually land on.
     * <p>
     * For a live, approved course this is its draft — opened on demand — so lesson and content
     * edits are reviewed like any other material change. For anything else it is the course
     * itself. Lets the existing lesson endpoints stay unchanged: they simply operate on the
     * uuid this returns.
     */
    UUID resolveEditableCourseUuid(UUID courseUuid);

    /**
     * The lesson a creator's authoring write should actually land on, given the lesson they
     * named and the course they named it under.
     * <p>
     * Also closes an authorization gap: the lesson endpoints authorize on the path course but
     * previously acted on the lesson uuid alone, so a creator could edit a lesson belonging to
     * someone else's course by naming their own course in the path. This verifies the lesson
     * really belongs to that course before returning anything.
     *
     * @throws apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException if the lesson
     *         does not belong to the course (or its draft)
     */
    UUID resolveEditableLessonUuid(UUID courseUuid, UUID lessonUuid);

    /**
     * The lesson content a creator's authoring write should land on, given the course, lesson
     * and content they named. Same purpose as {@link #resolveEditableLessonUuid}: verifies the
     * content really hangs off that lesson under that course, and redirects to the draft's copy
     * while an edit is awaiting review.
     *
     * @throws apps.sarafrika.elimika.shared.exceptions.ResourceNotFoundException if the content
     *         does not belong to the lesson, or the lesson to the course
     */
    UUID resolveEditableContentUuid(UUID courseUuid, UUID lessonUuid, UUID contentUuid);

    /**
     * The assessment a creator's authoring write should land on, redirecting to the draft's
     * copy while an edit is awaiting review and verifying the assessment belongs to the course.
     */
    UUID resolveEditableAssessmentUuid(UUID courseUuid, UUID assessmentUuid);

    /**
     * The course requirement a creator's authoring write should land on, redirecting to the
     * draft's copy while an edit is awaiting review.
     */
    UUID resolveEditableRequirementUuid(UUID courseUuid, UUID requirementUuid);

    /**
     * The training requirement a creator's authoring write should land on, redirecting to the
     * draft's copy while an edit is awaiting review.
     */
    UUID resolveEditableTrainingRequirementUuid(UUID courseUuid, UUID requirementUuid);
}
