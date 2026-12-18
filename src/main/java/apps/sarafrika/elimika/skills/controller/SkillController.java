package apps.sarafrika.elimika.skills.controller;

import apps.sarafrika.elimika.shared.dto.ApiResponse;
import apps.sarafrika.elimika.skills.dto.SkillDTO;
import apps.sarafrika.elimika.skills.dto.SkillProposalRequest;
import apps.sarafrika.elimika.skills.internal.SkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
/** The skill picker used when tagging courses and jobs, and the way creators name new competencies. */
@RestController
@RequestMapping(SkillController.API_ROOT_PATH)
@RequiredArgsConstructor
@Tag(name = "Skills", description = "The admin-curated skills taxonomy used to tag courses and jobs")
public class SkillController {

    public static final String API_ROOT_PATH = "/api/v1/skills";

    private final SkillService skillService;

    @Operation(operationId = "listTaxonomySkills", summary = "List active skills",
            description = "Active skills only, for tag pickers. q matches names, slugs and aliases in memory over the "
                    + "small curated list: an exact match first, then names starting with q, then any containing it. "
                    + "Without q, skills are in name order. limit is 1-500 (default 50).")
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<ApiResponse<List<SkillDTO>>> list(
            @Parameter(description = "Optional text; at most 200 characters")
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "limit", required = false) Integer limit) {
        return ResponseEntity.ok(ApiResponse.success(skillService.listActive(q, limit), "Skills retrieved successfully"));
    }

    @Operation(operationId = "proposeSkill", summary = "Name a competency, adding it to the taxonomy if new",
            description = """
                    For course creators and instructors naming a competency that the picker does not offer. The name is
                    matched against existing skills by slug and alias; a match answers 200 with that skill, so the same
                    competency keeps one identity across courses and in the Skills Wallet. Otherwise the skill is added,
                    active and without a parent, and the response is 201. A name matching a retired skill answers 409.
                    """)
    @PreAuthorize("@domainSecurityService.hasAnyDomain("
            + "T(apps.sarafrika.elimika.shared.utils.enums.UserDomain).course_creator, "
            + "T(apps.sarafrika.elimika.shared.utils.enums.UserDomain).instructor, "
            + "T(apps.sarafrika.elimika.shared.utils.enums.UserDomain).admin)")
    @PostMapping
    public ResponseEntity<ApiResponse<SkillDTO>> propose(@Valid @RequestBody SkillProposalRequest request) {
        SkillService.Proposal proposal = skillService.propose(request.name());
        return ResponseEntity.status(proposal.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ApiResponse.success(proposal.skill(),
                        proposal.created() ? "Skill created successfully" : "Existing skill reused"));
    }
}
