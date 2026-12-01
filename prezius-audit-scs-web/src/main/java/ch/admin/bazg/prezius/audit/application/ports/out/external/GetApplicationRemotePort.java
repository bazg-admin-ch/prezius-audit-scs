package ch.admin.bazg.prezius.audit.application.ports.out.external;

import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;

import java.time.LocalDate;
import java.util.UUID;

public interface GetApplicationRemotePort {

    ApplicationData getById(UUID applicationId);

    record ApplicationData(
            boolean auditPending,
            String applicationBusinessId,
            ApplicationType applicationType,
            LocalDate subjectRegistrationExpiresOn) {
    }
}
