package ch.admin.bazg.prezius.audit.domain.domainservice;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BusinessIdGeneratorTest {

    @Test
    void generateBusinessId_whenCalled_thenReturnsEmkOrderIdFormattedWithAuditCasePrefix() {
        final String currentDateString = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd"));

        final String businessId = BusinessIdGenerator.generateBusinessId();

        assertNotNull(businessId);
        assertEquals(currentDateString.length() + "PMAC-00".length() + 8, businessId.length());
        assertTrue(businessId.startsWith(currentDateString + "-PMAC-00-"));
    }

    @Test
    void generateBusinessId_whenCalledTwice_thenReturnsDifferentValues() {
        final String firstBusinessId = BusinessIdGenerator.generateBusinessId();
        final String secondBusinessId = BusinessIdGenerator.generateBusinessId();

        assertNotNull(firstBusinessId);
        assertNotNull(secondBusinessId);
        assertNotEquals(firstBusinessId, secondBusinessId);
    }
}
