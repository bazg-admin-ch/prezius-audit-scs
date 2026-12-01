package ch.admin.bazg.prezius.audit.domain.domainservice;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BusinessIdGenerator {

    private static final SecureRandom random = new SecureRandom();
    private static final String AUDIT_CASE_BUSINESS_SIGN = "PMAC-00";

    public static String generateBusinessId() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd")) +
                "-" +
                AUDIT_CASE_BUSINESS_SIGN +
                "-" +
                "%06d".formatted(random.nextInt(0, 999999));
    }
}
