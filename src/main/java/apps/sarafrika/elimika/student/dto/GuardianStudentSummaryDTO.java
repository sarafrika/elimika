package apps.sarafrika.elimika.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import apps.sarafrika.elimika.shared.enums.Gender;
import apps.sarafrika.elimika.student.util.enums.GuardianLinkStatus;
import apps.sarafrika.elimika.student.util.enums.GuardianRelationshipType;
import apps.sarafrika.elimika.student.util.enums.GuardianShareScope;
import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService.SignInStatus;

import java.util.UUID;

public record GuardianStudentSummaryDTO(
        @JsonProperty("link_uuid") UUID linkUuid,
        @JsonProperty("student_uuid") UUID studentUuid,
        @JsonProperty("student_name") String studentName,
        /** The child's gender from their profile; null when they have not given one. */
        @JsonProperty("student_gender") Gender studentGender,
        @JsonProperty("relationship_type") GuardianRelationshipType relationshipType,
        @JsonProperty("share_scope") GuardianShareScope shareScope,
        @JsonProperty("status") GuardianLinkStatus status,
        @JsonProperty("primary_guardian") boolean primaryGuardian,
        /** NONE for a child with no login (the parent may set one up), PENDING_EMAIL_CONFIRMATION, or ACTIVE. */
        @JsonProperty("sign_in_status") SignInStatus signInStatus,
        /** The email the child signs in with; null when no sign-in is set up. */
        @JsonProperty("sign_in_email") String signInEmail
) {
}
