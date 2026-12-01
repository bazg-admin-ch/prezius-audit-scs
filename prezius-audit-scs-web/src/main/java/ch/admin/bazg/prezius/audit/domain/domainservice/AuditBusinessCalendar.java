package ch.admin.bazg.prezius.audit.domain.domainservice;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Business calendar of the audit process. Date-based reminder rules must use this zone instead of the JVM
 * default, so that confirming an audit date and sending its reminder agree on which day it is.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AuditBusinessCalendar {

    public static final String ZONE_ID = "Europe/Zurich";
    public static final ZoneId ZONE = ZoneId.of(ZONE_ID);

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }
}
