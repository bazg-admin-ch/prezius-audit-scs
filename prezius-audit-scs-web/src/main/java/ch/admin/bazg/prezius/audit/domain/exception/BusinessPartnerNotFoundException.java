package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

public class BusinessPartnerNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "BusinessPartner with id %s not found";

    public BusinessPartnerNotFoundException(final String businessPartnerId) {
        super(MESSAGE.formatted(businessPartnerId));
    }
}
