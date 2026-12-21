package apps.sarafrika.elimika.course.repository;

import apps.sarafrika.elimika.course.model.CourseAssessmentLineItemCriterion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface CourseAssessmentLineItemCriterionRepository extends JpaRepository<CourseAssessmentLineItemCriterion, Long> {

    List<CourseAssessmentLineItemCriterion> findByLineItemUuidOrderByDisplayOrderAscIdAsc(UUID lineItemUuid);

    List<CourseAssessmentLineItemCriterion> findByLineItemUuidInOrderByDisplayOrderAscIdAsc(Collection<UUID> lineItemUuids);

    void deleteByLineItemUuid(UUID lineItemUuid);
}
