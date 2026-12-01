package ch.admin.bazg.prezius.audit.domain.persisted;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BusinessPartnerGenerator {

    public static BusinessPartner generate() {
        return generate(null);
    }

    public static BusinessPartner generate(final UnaryOperator<BusinessPartner.BusinessPartnerBuilder> decorator) {
        final BusinessPartner businessPartner = BusinessPartner.createNew(
                "1000131412",
                "Rolex", "Rue Rue du soleil la Rochette", "1b",
                "1234", "Genève",
                "CH", "0123456789",
                "office@rolex.ch", "de");
        if (decorator != null) {
            return decorator.apply(businessPartner.toBuilder()).build();
        }
        return businessPartner;
    }
}
