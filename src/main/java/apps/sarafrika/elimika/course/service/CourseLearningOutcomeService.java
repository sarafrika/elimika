package apps.sarafrika.elimika.course.service;

import apps.sarafrika.elimika.course.dto.CourseLearningOutcomeDTO;
import apps.sarafrika.elimika.course.dto.CourseLearningOutcomesRequest;

import java.util.List;
import java.util.UUID;

/** A course's learning outcomes, each linked to a competency and the rubrics that evidence it. */
public interface CourseLearningOutcomeService {

    /** The outcomes of a course the caller may read (404 otherwise), in display order. */
    List<CourseLearningOutcomeDTO> getOutcomes(UUID courseUuid);

    /**
     * Replaces the outcomes with the given list. On a live, approved course the change lands on its draft.
     * The caller's ownership is checked at the route.
     */
    List<CourseLearningOutcomeDTO> replaceOutcomes(UUID courseUuid, CourseLearningOutcomesRequest request);
}
