package apps.sarafrika.elimika.course.repository;

import apps.sarafrika.elimika.course.model.RubricCriterionCompetencyLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RubricCriterionCompetencyLinkRepository extends JpaRepository<RubricCriterionCompetencyLink, Long> {

    List<RubricCriterionCompetencyLink> findByCriteriaUuidInOrderByDisplayOrderAscIdAsc(Collection<UUID> criteriaUuids);

    List<RubricCriterionCompetencyLink> findByCompetencyUuidInOrderByDisplayOrderAscIdAsc(Collection<UUID> competencyUuids);

    List<RubricCriterionCompetencyLink> findByCriteriaUuidAndCompetencyUuidIn(UUID criteriaUuid, Collection<UUID> competencyUuids);
}
