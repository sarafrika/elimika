package apps.sarafrika.elimika.course.repository;

import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface CourseAssessmentLineItemEvidenceRepository extends JpaRepository<CourseAssessmentLineItemEvidence, Long> {

    List<CourseAssessmentLineItemEvidence> findByLineItemUuidOrderByDisplayOrderAscIdAsc(UUID lineItemUuid);

    List<CourseAssessmentLineItemEvidence> findByLineItemUuidInOrderByDisplayOrderAscIdAsc(Collection<UUID> lineItemUuids);

    List<CourseAssessmentLineItemEvidence> findByCompetencyUuidInOrderByDisplayOrderAscIdAsc(Collection<UUID> competencyUuids);

    void deleteByLineItemUuid(UUID lineItemUuid);
}
