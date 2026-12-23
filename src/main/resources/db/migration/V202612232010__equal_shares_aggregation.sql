-- A component may share its weight equally among its graded tasks (the mean of their percentages).
ALTER TABLE course_assessments
    DROP CONSTRAINT IF EXISTS course_assessments_aggregation_strategy_check,
    ADD CONSTRAINT course_assessments_aggregation_strategy_check
        CHECK (aggregation_strategy IN ('points_sum', 'weighted_average', 'equal'));
