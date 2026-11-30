package apps.sarafrika.elimika.shared.utils.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** Approval state of a domain mapping; only {@link #APPROVED} grants access. */
public enum DomainApprovalStatus {

    /** Requested at registration or by creating a profile, awaiting a platform admin. */
    PENDING("PENDING"),

    /** Approved by a platform admin, or granted by a flow that needs no review. */
    APPROVED("APPROVED"),

    /** Turned down by a platform admin before it was ever approved. */
    REJECTED("REJECTED"),

    /** Approved once, then withdrawn by a platform admin. */
    SUSPENDED("SUSPENDED"),

    /** Sent back by a platform admin for changes; resubmitting returns it to {@link #PENDING}. */
    CHANGES_REQUESTED("CHANGES_REQUESTED");

    private final String value;

    @JsonCreator
    DomainApprovalStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static DomainApprovalStatus fromValue(String value) {
        if (value == null) {
            return null;
        }
        try {
            return DomainApprovalStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown DomainApprovalStatus: " + value);
        }
    }
}
