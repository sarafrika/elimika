package apps.sarafrika.elimika.course.repository;

import apps.sarafrika.elimika.course.model.CourseLearningOutcomeCompetency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface CourseLearningOutcomeCompetencyRepository extends JpaRepository<CourseLearningOutcomeCompetency, Long> {

    List<CourseLearningOutcomeCompetency> findByCourseUuidOrderByDisplayOrderAscIdAsc(UUID courseUuid);

    List<CourseLearningOutcomeCompetency> findByUuidIn(Collection<UUID> uuids);
}
