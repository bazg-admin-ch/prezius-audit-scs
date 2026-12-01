package ch.admin.bazg.prezius.audit.domain.persisted;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BusinessPartnerTest {

    @Test
    void createNew_createsBusinessPartnerWithStringIdentifier() {
        final BusinessPartner businessPartner = BusinessPartner.createNew(
                "1000131412",
                "Goldschmelze AG",
                "Bundesgasse",
                "3",
                "3003",
                "Bern",
                "CH",
                "+41 58 462 00 00",
                "info@goldschmelze.ch",
                "de"
        );

        assertEquals("1000131412", businessPartner.getId());
        assertEquals("Goldschmelze AG", businessPartner.getName());
    }
}
