package ch.admin.bazg.prezius.audit.application.implementation.createapplicationauditcase;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateApplicationAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetApplicationRemotePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.StoreAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.ApplicationTypeMissingException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class CreateApplicationAuditCaseHandler implements CreateApplicationAuditCaseUseCase {

    private final GetBusinessPartnerPort getBusinessPartnerPort;
    private final GetApplicationRemotePort getApplicationRemotePort;
    private final StoreAuditCasePort storeAuditCasePort;

    @Override
    public void process(final Input input) {
        final BusinessPartner businessPartner = getBusinessPartnerPort.getById(input.businessPartnerId())
                .orElseThrow(() -> new BusinessPartnerNotFoundException(input.businessPartnerId()));
        final GetApplicationRemotePort.ApplicationData application = getApplicationRemotePort.getById(input.applicationId());

        if (!application.auditPending()) {
            return;
        }
        if (application.applicationType() == null) {
            throw new ApplicationTypeMissingException(input.applicationId());
        }

        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCase.createNew(
                input.applicationId(),
                application.applicationBusinessId(),
                input.registrationDetailType(),
                application.applicationType(),
                application.subjectRegistrationExpiresOn(),
                businessPartner);
        storeAuditCasePort.store(applicationAuditCase);
    }
}
