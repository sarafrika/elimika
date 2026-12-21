package apps.sarafrika.elimika.course.repository;

import apps.sarafrika.elimika.course.model.CourseAssessmentPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CourseAssessmentPolicyRepository extends JpaRepository<CourseAssessmentPolicy, Long> {

    Optional<CourseAssessmentPolicy> findByCourseUuid(UUID courseUuid);
}
