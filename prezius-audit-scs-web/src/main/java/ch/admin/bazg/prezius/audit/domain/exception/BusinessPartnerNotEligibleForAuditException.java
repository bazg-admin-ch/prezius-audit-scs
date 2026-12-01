package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class BusinessPartnerNotEligibleForAuditException extends PreziusBusinessLogicException {

    public BusinessPartnerNotEligibleForAuditException(final String businessPartnerId) {
        super("Business partner %s is not eligible for a manual audit".formatted(businessPartnerId));
    }
}
