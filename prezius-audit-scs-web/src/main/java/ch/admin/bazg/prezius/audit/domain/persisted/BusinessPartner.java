package ch.admin.bazg.prezius.audit.domain.persisted;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "business_partner")
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Builder(toBuilder = true)
public class BusinessPartner {

    @Id
    private String id;
    private String name;
    private String addressStreet;
    private String addressNumber;
    private String addressZipCode;
    private String addressCity;
    private String addressCountry;
    private String phoneNumber;
    private String email;
    private String correspondenceLanguage;

    public static BusinessPartner createNew(
            final String id,
            final String name,
            final String addressStreet,
            final String addressNumber,
            final String addressZipCode,
            final String addressCity,
            final String addressCountry,
            final String phoneNumber,
            final String email,
            final String correspondenceLanguage) {
        return new BusinessPartner(
                id,
                name,
                addressStreet,
                addressNumber,
                addressZipCode,
                addressCity,
                addressCountry,
                phoneNumber,
                email,
                correspondenceLanguage
        );
    }
}
