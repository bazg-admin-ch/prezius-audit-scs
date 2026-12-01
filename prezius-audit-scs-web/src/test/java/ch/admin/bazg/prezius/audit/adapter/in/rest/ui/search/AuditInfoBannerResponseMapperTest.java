package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.model.InfoBannerKey;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveInfobannerUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditInfoBannerResponseMapperTest {

    private final AuditInfoBannerResponseMapper mapper = Mappers.getMapper(AuditInfoBannerResponseMapper.class);

    @ParameterizedTest
    @EnumSource(AuditInfoBannerKey.class)
    void givenBannerKey_whenMapping_thenPreservesApiValue(final AuditInfoBannerKey key) {
        assertThat(mapper.toDto(key)).hasToString(key.name());
    }

    @Test
    void givenMultipleBanners_whenMapping_thenPreservesKeysAndOrder() {
        final var output = new ResolveInfobannerUseCase.Output(List.of(
                AuditInfoBannerKey.DOCUMENTS_REQUIRED, AuditInfoBannerKey.UPLOAD_REPORT));

        assertThat(mapper.toDto(output).getBannerKeys()).containsExactly(
                InfoBannerKey.DOCUMENTS_REQUIRED, InfoBannerKey.UPLOAD_REPORT);
    }

    @Test
    void givenNoBanners_whenMapping_thenPreservesEmptyList() {
        assertThat(mapper.toDto(new ResolveInfobannerUseCase.Output(List.of())).getBannerKeys()).isEmpty();
    }
}
