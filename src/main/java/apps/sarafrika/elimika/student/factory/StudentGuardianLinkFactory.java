package apps.sarafrika.elimika.student.factory;

import apps.sarafrika.elimika.shared.enums.Gender;
import apps.sarafrika.elimika.student.dto.GuardianStudentLinkDTO;
import apps.sarafrika.elimika.student.dto.GuardianStudentSummaryDTO;
import apps.sarafrika.elimika.student.model.StudentGuardianLink;
import apps.sarafrika.elimika.tenancy.spi.ManagedLearnerAccountService.LearnerSignIn;

public final class StudentGuardianLinkFactory {

    private StudentGuardianLinkFactory() {
    }

    public static GuardianStudentLinkDTO toDTO(StudentGuardianLink link,
                                               String studentName,
                                               Gender studentGender,
                                               String guardianDisplayName) {
        return new GuardianStudentLinkDTO(
                link.getUuid(),
                link.getStudentUuid(),
                link.getGuardianUserUuid(),
                studentName,
                studentGender,
                guardianDisplayName,
                link.getRelationshipType(),
                link.getShareScope(),
                link.getStatus(),
                link.isPrimaryGuardian(),
                link.getLinkedDate(),
                link.getRevokedDate(),
                link.getNotes()
        );
    }

    public static GuardianStudentSummaryDTO toSummary(StudentGuardianLink link, String studentName, Gender studentGender,
                                                      LearnerSignIn signIn) {
        return new GuardianStudentSummaryDTO(
                link.getUuid(),
                link.getStudentUuid(),
                studentName,
                studentGender,
                link.getRelationshipType(),
                link.getShareScope(),
                link.getStatus(),
                link.isPrimaryGuardian(),
                signIn.status(),
                signIn.email()
        );
    }
}
