package apps.sarafrika.elimika.course.repository;

import apps.sarafrika.elimika.course.model.CourseLearningOutcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CourseLearningOutcomeRepository extends JpaRepository<CourseLearningOutcome, Long> {

    List<CourseLearningOutcome> findByCourseUuidOrderByDisplayOrderAscIdAsc(UUID courseUuid);

    /**
     * The course's master rubric: every rubric a competency of one of its outcomes links. Counts the
     * live course when it is a shadow draft, and the shadow draft when it is live, since components and
     * line items are written on either side of a pending edit (line items always on the live course).
     */
    @Query(value = """
            SELECT DISTINCT r.rubric_uuid
            FROM course_learning_outcome_competencies k
                     CROSS JOIN LATERAL UNNEST(k.rubric_uuids) AS r(rubric_uuid)
                     JOIN course_learning_outcomes o ON o.uuid = k.outcome_uuid
                     JOIN courses c ON c.uuid = o.course_uuid
            WHERE COALESCE(c.parent_course_uuid, c.uuid) =
                  (SELECT COALESCE(parent_course_uuid, uuid) FROM courses WHERE uuid = :courseUuid)
            """, nativeQuery = true)
    List<UUID> findLinkedRubricUuids(@Param("courseUuid") UUID courseUuid);
}
