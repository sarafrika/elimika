package apps.sarafrika.elimika.course.service;

import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesDTO;
import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesRequest;

import java.util.UUID;

/** A course's learning outcomes and the competencies that show them. */
public interface CourseLearningOutcomeService {

    /** The outcomes and competencies of a course the caller may read (404 otherwise), in display order. */
    CourseLearningOutcomesDTO getOutcomes(UUID courseUuid);

    /**
     * Replaces both lists. On a live, approved course the change lands on its draft.
     * The caller's ownership is checked at the route.
     */
    CourseLearningOutcomesDTO replaceOutcomes(UUID courseUuid, CourseLearningOutcomesRequest request);
}
