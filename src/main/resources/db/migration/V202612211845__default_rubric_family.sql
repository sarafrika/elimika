-- A new rubric is version 1 of its own family: family_uuid = uuid unless the insert names a family
-- (a new version of an existing rubric). Done in the database so every writer gets it.

CREATE OR REPLACE FUNCTION assessment_rubrics_default_family()
    RETURNS TRIGGER AS
$$
BEGIN
    IF NEW.family_uuid IS NULL THEN
        NEW.family_uuid := NEW.uuid;
    END IF;
    IF NEW.version_number IS NULL THEN
        NEW.version_number := 1;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_assessment_rubrics_default_family ON assessment_rubrics;
CREATE TRIGGER trg_assessment_rubrics_default_family
    BEFORE INSERT ON assessment_rubrics
    FOR EACH ROW
EXECUTE FUNCTION assessment_rubrics_default_family();
