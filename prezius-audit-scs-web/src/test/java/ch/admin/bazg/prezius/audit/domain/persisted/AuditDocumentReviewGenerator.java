package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AuditDocumentReviewGenerator {

    public static AuditDocumentReview generate(final DocumentReviewStatus status) {
        return generate(status, null);
    }

    public static AuditDocumentReview generate(
            final DocumentReviewStatus status,
            final UnaryOperator<AuditDocumentReview.AuditDocumentReviewBuilder> decorator) {
        final AuditDocumentReview.AuditDocumentReviewBuilder builder = AuditDocumentReview.builder().status(status);
        return decorator == null ? builder.build() : decorator.apply(builder).build();
    }
}
