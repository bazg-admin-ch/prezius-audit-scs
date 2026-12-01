package ch.admin.bazg.prezius.audit.application.implementation.requestdocuments;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.RequestDocumentsUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeRequestedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class RequestDocumentsHandlerIT extends ITBase {

    private final RequestDocumentsHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final TransactionalOutbox outbox;

    @Test
    void givenSubmittedDocuments_whenRequestingDocuments_thenPersistsRequestNotifiesAndPublishesEvent() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_SUBMITTED, UnaryOperator.identity());

        handler.process(new RequestDocumentsUseCase.Input(
                auditCase.getId(), List.of("a.pdf", "b.pdf"), "Please resend"));

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        final AuditDocumentReview review = reloaded.getDocumentReview();
        assertThat(review.getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
        assertThat(review.getLastRequestRemark()).isEqualTo("Please resend");
        assertThat(review.getFlaggedFileNames()).containsExactlyInAnyOrder("a.pdf", "b.pdf");
        assertThat(review.getLastRequestedAt()).isNotNull();
        assertThat(reloaded.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);

        final ArgumentCaptor<NotificationCreateNotificationCommand> notificationCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(notificationCaptor.capture(),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload notification = notificationCaptor.getValue().getPayload();
        assertThat(notification.getTarget().getBusinessPartnerForeignIDs())
                .containsExactly(auditCase.getBusinessPartner().getId());
        assertThat(notification.getMessages()).hasSize(4)
                .allSatisfy(message -> assertThat(message.getBody()).contains(auditCase.getBusinessId()));

        final ArgumentCaptor<PreziusAuditDocumentsRequestedEvent> eventCaptor =
                ArgumentCaptor.forClass(PreziusAuditDocumentsRequestedEvent.class);
        verify(outbox).sendMessage(eventCaptor.capture(), eq(PreziusAuditDocumentsRequestedEvent.TypeRef.DEFAULT_TOPIC));
        final PreziusAuditDocumentsRequestedEvent event = eventCaptor.getValue();
        assertThat(event.getReferences().getAuditCaseReference().getType()).isEqualTo("MANUAL");
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseId())
                .isEqualTo(auditCase.getId().toString());
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseBusinessId())
                .isEqualTo(auditCase.getBusinessId());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId())
                .isEqualTo(auditCase.getBusinessPartner().getId());
        assertThat(event.getPayload().getRejectedDocuments().getFirst().getFileNames())
                .containsExactly("a.pdf", "b.pdf");
        assertThat(UUID.fromString(event.getIdentity().getIdempotenceId())).isNotNull();
    }

    @Test
    void givenBlankRemark_whenRequestingDocuments_thenThrowsConstraintViolationAndSendsNothing() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_SUBMITTED, UnaryOperator.identity());

        assertThatThrownBy(() -> handler.process(
                new RequestDocumentsUseCase.Input(auditCase.getId(), List.of("a.pdf"), "  ")))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> handler.process(
                new RequestDocumentsUseCase.Input(auditCase.getId(), List.of(), "remark")))
                .isInstanceOf(ConstraintViolationException.class);

        assertNothingSent();
    }

    @Test
    void givenEarlierRequest_whenRequestingDocumentsAgain_thenReplacesFlaggedFileNamesAndRemark() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_SUBMITTED, builder -> builder
                .lastRequestRemark("old")
                .lastRequestedAt(ZonedDateTime.now().minusDays(1))
                .flaggedFileNames(new ArrayList<>(List.of("old.pdf"))));

        handler.process(new RequestDocumentsUseCase.Input(auditCase.getId(), List.of("new.pdf"), "new"));

        final AuditDocumentReview review =
                auditCaseRepository.findById(auditCase.getId()).orElseThrow().getDocumentReview();
        assertThat(review.getFlaggedFileNames()).containsExactly("new.pdf");
        assertThat(review.getLastRequestRemark()).isEqualTo("new");
    }

    @Test
    void givenDocumentsAlreadyRequired_whenRequestingDocuments_thenThrowsAndSendsNothing() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_REQUIRED, UnaryOperator.identity());

        assertThatThrownBy(() -> handler.process(
                new RequestDocumentsUseCase.Input(auditCase.getId(), List.of("a.pdf"), "remark")))
                .isInstanceOf(DocumentsCannotBeRequestedException.class);

        final AuditDocumentReview review =
                auditCaseRepository.findById(auditCase.getId()).orElseThrow().getDocumentReview();
        assertThat(review.getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
        assertThat(review.getFlaggedFileNames()).isEmpty();
        assertThat(review.getLastRequestedAt()).isNull();
        assertNothingSent();
    }

    @Test
    void givenCaseInPlanning_whenRequestingDocuments_thenThrowsAndSendsNothing() {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(partner)));

        assertThatThrownBy(() -> handler.process(
                new RequestDocumentsUseCase.Input(auditCase.getId(), List.of("a.pdf"), "remark")))
                .isInstanceOf(DocumentsCannotBeRequestedException.class);

        assertNothingSent();
    }

    @Test
    void givenUnknownAuditCase_whenRequestingDocuments_thenThrowsNotFoundAndSendsNothing() {
        assertThatThrownBy(() -> handler.process(
                new RequestDocumentsUseCase.Input(UUID.randomUUID(), List.of("a.pdf"), "remark")))
                .isInstanceOf(AuditCaseNotFoundException.class);

        assertNothingSent();
    }

    private ManualAuditCase saveCase(
            final DocumentReviewStatus reviewStatus,
            final UnaryOperator<AuditDocumentReview.AuditDocumentReviewBuilder> reviewDecorator) {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(reviewStatus, reviewDecorator))));
    }

    private void assertNothingSent() {
        verify(outbox, never()).sendMessage(any(), any());
    }
}
