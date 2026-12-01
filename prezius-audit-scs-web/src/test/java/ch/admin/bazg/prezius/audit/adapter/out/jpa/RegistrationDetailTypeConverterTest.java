package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistrationDetailTypeConverterTest {

    private final RegistrationDetailTypeConverter converterUnderTest = new RegistrationDetailTypeConverter();

    private static Stream<RegistrationDetailType> registrationDetailTypes() {
        return Stream.of(
                        Arrays.stream(MarkType.values()).map(type -> (RegistrationDetailType) type),
                        Arrays.stream(LicenceType.values()).map(type -> (RegistrationDetailType) type),
                        Arrays.stream(AgreementType.values()).map(type -> (RegistrationDetailType) type))
                .flatMap(typeStream -> typeStream);
    }

    @ParameterizedTest
    @MethodSource("registrationDetailTypes")
    void convertToDatabaseColumn_whenRegistrationDetailTypeIsGiven_thenReturnsTypeAndName(
            final RegistrationDetailType registrationDetailType) {
        final String databaseValue = converterUnderTest.convertToDatabaseColumn(registrationDetailType);

        assertThat(databaseValue)
                .isEqualTo(registrationDetailType.getClass().getSimpleName() + "#" + registrationDetailType.getName());
    }

    @Test
    void convertToDatabaseColumn_whenRegistrationDetailTypeIsNull_thenReturnsNull() {
        assertThat(converterUnderTest.convertToDatabaseColumn(null)).isNull();
    }

    @ParameterizedTest
    @MethodSource("registrationDetailTypes")
    void convertToEntityAttribute_whenStoredValueContainsKnownTypeAndName_thenReturnsRegistrationDetailType(
            final RegistrationDetailType expectedRegistrationDetailType) {
        final String databaseValue = expectedRegistrationDetailType.getClass().getSimpleName()
                + "#" + expectedRegistrationDetailType.getName();

        final RegistrationDetailType actualRegistrationDetailType =
                converterUnderTest.convertToEntityAttribute(databaseValue);

        assertThat(actualRegistrationDetailType).isSameAs(expectedRegistrationDetailType);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void convertToEntityAttribute_whenStoredValueIsNullOrEmpty_thenReturnsNull(final String databaseValue) {
        assertThat(converterUnderTest.convertToEntityAttribute(databaseValue)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"MarkType", "#MELTERS_MARK", "MarkType#", "#"})
    void convertToEntityAttribute_whenStoredValueHasInvalidFormat_thenThrowsIllegalArgumentException(
            final String databaseValue) {
        assertThatThrownBy(() -> converterUnderTest.convertToEntityAttribute(databaseValue))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid stored RegistrationDetailType value: " + databaseValue);
    }

    @Test
    void convertToEntityAttribute_whenStoredValueHasUnknownType_thenThrowsIllegalStateException() {
        assertThatThrownBy(() -> converterUnderTest.convertToEntityAttribute("UnknownType#MELTERS_MARK"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Unknown RegistrationDetailType alias: UnknownType");
    }

    @Test
    void convertToEntityAttribute_whenStoredValueHasUnknownName_thenThrowsIllegalArgumentException() {
        assertThatThrownBy(() -> converterUnderTest.convertToEntityAttribute("MarkType#UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
