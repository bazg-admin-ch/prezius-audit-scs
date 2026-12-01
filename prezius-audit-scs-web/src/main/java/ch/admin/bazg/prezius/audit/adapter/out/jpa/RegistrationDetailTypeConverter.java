package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Map;

/**
 * Persists RegistrationDetailType (a sealed interface implemented by enums) as "alias#ENUM_NAME",
 * where alias is a short, human-friendly identifier for the concrete enum type.
 */
@Converter(autoApply = true)
class RegistrationDetailTypeConverter implements AttributeConverter<RegistrationDetailType, String> {

    private static final String SEP = "#";

    private static final Map<String, Class<? extends Enum<?>>> ALIAS_TO_CLASS = Map.of(
            "MarkType", MarkType.class,
            "LicenceType", LicenceType.class,
            "AgreementType", AgreementType.class
    );

    @Override
    public String convertToDatabaseColumn(final RegistrationDetailType registrationDetailType) {
        if (registrationDetailType == null) {
            return null;
        }
        return registrationDetailType.getClass().getSimpleName() + SEP + registrationDetailType.getName();
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public RegistrationDetailType convertToEntityAttribute(final String dbData) {
        if (dbData == null || dbData.isEmpty()) {
            return null;
        }
        final int idx = dbData.indexOf(SEP);
        if (idx <= 0 || idx == dbData.length() - 1) {
            throw new IllegalArgumentException("Invalid stored RegistrationDetailType value: " + dbData);
        }
        final String typeToken = dbData.substring(0, idx);
        final String enumName = dbData.substring(idx + 1);

        final Class<?> rawClass = ALIAS_TO_CLASS.get(typeToken);
        if (rawClass == null) {
            throw new IllegalStateException("Unknown RegistrationDetailType alias: " + typeToken);
        }

        final Enum value = Enum.valueOf((Class<Enum>) rawClass, enumName);
        return (RegistrationDetailType) value;
    }
}
