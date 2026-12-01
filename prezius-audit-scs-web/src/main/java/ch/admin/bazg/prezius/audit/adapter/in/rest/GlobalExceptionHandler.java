package ch.admin.bazg.prezius.audit.adapter.in.rest;

import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotEligibleForAuditException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;
import ch.admin.bit.jeap.starter.application.web.FrontendRouteRedirectExceptionHandler;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Set;

@ControllerAdvice
@Slf4j
class GlobalExceptionHandler extends FrontendRouteRedirectExceptionHandler {

    private static final String REST_CALL_EXCEPTION_MESSAGE = "REST call error: ";
    private static final Set<String> DEFINITELY_NOT_FRONTEND_PATH_PREFIXES = Set.of(
            "api",
            "actuator",
            "swagger-ui",
            "ui-api",
            "devops-api",
            "test-api",
            ".well-known");

    GlobalExceptionHandler() {
        super(DEFINITELY_NOT_FRONTEND_PATH_PREFIXES);
    }

    @ExceptionHandler(PreziusNotFoundException.class)
    ResponseEntity<Void> handleNotFound(final PreziusNotFoundException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<String> handleBadRequest(final ConstraintViolationException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.badRequest().body(exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<String> handleIllegalArgument(final IllegalArgumentException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.badRequest().body(exception.getMessage());
    }

    @ExceptionHandler({AccessDeniedException.class, PreziusAccessDeniedException.class})
    ResponseEntity<String> handleAccessDenied(final RuntimeException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(403).body(exception.getMessage());
    }

    @ExceptionHandler(AuditCaseNotOwnedByBusinessPartnerException.class)
    ResponseEntity<String> handleAuditCaseNotOwned(final AuditCaseNotOwnedByBusinessPartnerException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(403).body("Access to audit case denied");
    }

    @ExceptionHandler(PreziusBusinessLogicException.class)
    ResponseEntity<String> handleBusinessLogic(final PreziusBusinessLogicException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(409).body(exception.getMessage());
    }

    @ExceptionHandler(BusinessPartnerNotEligibleForAuditException.class)
    ResponseEntity<String> handleIneligibleBusinessPartner(final BusinessPartnerNotEligibleForAuditException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(422).body(exception.getMessage());
    }
}
