package apps.sarafrika.elimika.course.integration;

import apps.sarafrika.elimika.testsupport.SharedPostgres;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The backfill in V202612281900 ran before this data existed (Flyway migrates an empty database),
 * so the test executes the same file again over seeded rows: it is idempotent by construction.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("Criterion link backfill: evidence rows first, then a competency's own rubrics")
class CriteriaLinksBackfillTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        SharedPostgres.register(registry);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Autowired private JdbcTemplate jdbc;

    @Test
    @DisplayName("an evidence row keeps its weight and rules; the rubric fills the rest; reruns add nothing")
    void backfill() throws Exception {
        UUID creatorUser = UUID.randomUUID(), creator = UUID.randomUUID(), course = UUID.randomUUID();
        jdbc.update("INSERT INTO users (uuid, first_name, last_name, email, user_no, created_by) VALUES (?, 'Test', 'Creator', ?, ?, 'test')",
                creatorUser, "c" + Long.toHexString(System.nanoTime()) + "@example.com", String.valueOf(100_000_000 + (int) (Math.random() * 899_999_999)));
        jdbc.update("INSERT INTO course_creators (uuid, user_uuid, full_name, admin_verified, created_by) VALUES (?, ?, 'Test Creator', true, 'test')",
                creator, creatorUser);
        jdbc.update("INSERT INTO courses (uuid, name, course_creator_uuid, status, active, created_by) VALUES (?, 'Piano', ?, 'draft', false, 'test')",
                course, creator);
        UUID rubric = UUID.randomUUID(), c1 = UUID.randomUUID(), c2 = UUID.randomUUID(), competency = UUID.randomUUID();
        jdbc.update("INSERT INTO assessment_rubrics (uuid, title, rubric_type, course_creator_uuid, status, total_weight, weight_unit, "
                + "uses_custom_levels, version_number, created_by) VALUES (?, 'Note values', 'performance', ?, 'draft', 100, 'percentage', false, 1, 'test')",
                rubric, creator);
        jdbc.update("INSERT INTO rubric_criteria (uuid, rubric_uuid, component_name, display_order, created_by) VALUES (?, ?, 'Symbols', 1, 'test')", c1, rubric);
        jdbc.update("INSERT INTO rubric_criteria (uuid, rubric_uuid, component_name, display_order, created_by) VALUES (?, ?, 'Values', 2, 'test')", c2, rubric);
        jdbc.update("INSERT INTO course_learning_outcome_competencies (uuid, course_uuid, code, name, rubric_uuids, display_order, created_by) "
                + "VALUES (?, ?, 'CMP-01', 'Note value recognition', ?, 1, 'test')", competency, course, new UUID[]{rubric});
        // A task already reads criterion 1 as evidence, with its own weight and rules.
        UUID component = UUID.randomUUID(), item = UUID.randomUUID();
        jdbc.update("INSERT INTO course_assessments (uuid, course_uuid, assessment_type, title, weight_percentage, created_by) "
                + "VALUES (?, ?, 'practical', 'Coursework', 100, 'test')", component, course);
        jdbc.update("INSERT INTO course_assessment_line_items (uuid, course_assessment_uuid, title, item_type, max_score, display_order, created_by) "
                + "VALUES (?, ?, 'Recital', 'assignment', 100, 1, 'test')", item, component);
        jdbc.update("INSERT INTO course_assessment_line_item_evidence (uuid, line_item_uuid, competency_uuid, rubric_uuid, criteria_uuid, "
                + "evidence_weight, required, minimum_percentage, display_order, created_by) VALUES (?, ?, ?, ?, ?, 2.00, true, 65.00, 1, 'test')",
                UUID.randomUUID(), item, competency, rubric, c1);

        String sql = new ClassPathResource("db/migration/V202612281900__backfill_criteria_competency_links.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        jdbc.execute(sql);

        Map<String, Object> fromEvidence = jdbc.queryForMap(
                "SELECT evidence_weight, required, minimum_percentage FROM rubric_criteria_competency_links WHERE criteria_uuid = ? AND competency_uuid = ?", c1, competency);
        assertThat((BigDecimal) fromEvidence.get("evidence_weight")).isEqualByComparingTo("2.00");
        assertThat(fromEvidence.get("required")).isEqualTo(true);
        assertThat((BigDecimal) fromEvidence.get("minimum_percentage")).isEqualByComparingTo("65.00");

        Map<String, Object> fromRubric = jdbc.queryForMap(
                "SELECT evidence_weight, required, minimum_percentage FROM rubric_criteria_competency_links WHERE criteria_uuid = ? AND competency_uuid = ?", c2, competency);
        assertThat((BigDecimal) fromRubric.get("evidence_weight")).isEqualByComparingTo("1.00");
        assertThat(fromRubric.get("required")).isEqualTo(false);
        assertThat(fromRubric.get("minimum_percentage")).isNull();

        jdbc.execute(sql);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM rubric_criteria_competency_links WHERE competency_uuid = ?", Long.class, competency)).isEqualTo(2L);
    }
}
