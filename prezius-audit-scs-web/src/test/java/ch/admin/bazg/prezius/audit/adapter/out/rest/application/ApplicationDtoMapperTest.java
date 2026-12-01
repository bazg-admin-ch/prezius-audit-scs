package ch.admin.bazg.prezius.audit.adapter.out.rest.application;

import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.publicapi.client.model.RegistrationApplicationDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = ApplicationDtoMapperImpl.class)
class ApplicationDtoMapperTest {

    @Autowired
    private ApplicationDtoMapper mapperUnderTest;

    @Test
    void givenApplicationDto_whenToModel_thenMapAuditRelevantFields() {
        final LocalDate subjectRegistrationExpiresOn = LocalDate.of(2027, 12, 31);
        final RegistrationApplicationDto applicationDto = RegistrationApplicationDto.builder()
                .auditPending(true)
                .businessId("application-business-id")
                .applicationType(ch.admin.bazg.prezius.application.publicapi.client.model.ApplicationType.RENEWAL)
                .subjectRegistrationExpiresOn(subjectRegistrationExpiresOn)
                .build();

        final var applicationData = mapperUnderTest.toModel(applicationDto);

        assertThat(applicationData.auditPending()).isTrue();
        assertThat(applicationData.applicationBusinessId()).isEqualTo("application-business-id");
        assertThat(applicationData.applicationType()).isEqualTo(ApplicationType.RENEWAL);
        assertThat(applicationData.subjectRegistrationExpiresOn()).isEqualTo(subjectRegistrationExpiresOn);
    }

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.application.publicapi.client.model.ApplicationType.class)
    void givenApplicationDto_whenToModel_thenMapCorrectApplicationType(
            final ch.admin.bazg.prezius.application.publicapi.client.model.ApplicationType applicationType) {
        final RegistrationApplicationDto applicationDto = RegistrationApplicationDto.builder()
                                                                                    .applicationType(applicationType)
                                                                                    .build();
        final var applicationData = mapperUnderTest.toModel(applicationDto);
        assertThat(applicationData.applicationType()).isEqualTo(ApplicationType.valueOf(applicationType.name()));
    }

    @Test
    void givenApplicationDtoWithoutApplicationType_whenToModel_thenKeepApplicationTypeNull() {
        final RegistrationApplicationDto applicationDto = RegistrationApplicationDto.builder()
                .auditPending(true)
                .businessId("application-business-id")
                .build();

        final var applicationData = mapperUnderTest.toModel(applicationDto);

        assertThat(applicationData.applicationType()).isNull();
    }

    @Test
    void givenApplicationDtoWithAuditPendingNull_whenToModel_thenAuditPendingIsFalse() {
        final RegistrationApplicationDto applicationDto = RegistrationApplicationDto.builder()
                                                                                    .auditPending(null)
                                                                                    .businessId("application-business-id")
                                                                                    .build();

        final var applicationData = mapperUnderTest.toModel(applicationDto);

        assertThat(applicationData.auditPending()).isFalse();
    }
}
