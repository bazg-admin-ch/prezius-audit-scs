import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslateModule } from '@ngx-translate/core';
import { QdButtonModule, QdDialogModule, QdSpinnerModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { AuditCaseLifecycleService } from '../../../../modules/openapi';

export interface DeleteAuditCaseDialogData {
  readonly auditCaseId: string;
}

@Component({
  selector: 'app-delete-audit-case-dialog',
  templateUrl: './delete-audit-case-dialog.html',
  standalone: true,
  imports: [QdButtonModule, QdDialogModule, QdSpinnerModule, QdTextSectionModule, TranslateModule]
})
export class DeleteAuditCaseDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  private readonly data = inject<DeleteAuditCaseDialogData>(DIALOG_DATA);
  private readonly lifecycleService = inject(AuditCaseLifecycleService);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly pending = signal(false);
  protected readonly error = signal<HttpErrorResponse | null>(null);
  protected readonly errorKey = computed((): string => {
    switch (this.error()?.status) {
      case 403:
        return 'i18n.deleteAudit.forbidden';
      case 404:
        return 'i18n.deleteAudit.notFound';
      case 409:
        return 'i18n.deleteAudit.conflict';
      default:
        return 'i18n.deleteAudit.error';
    }
  });

  protected cancel(): void {
    if (!this.pending()) {
      this.dialogRef.close(false);
    }
  }

  protected confirm(): void {
    if (this.pending()) {
      return;
    }
    this.pending.set(true);
    this.error.set(null);
    this.lifecycleService
      .deleteManualAuditCase(this.data.auditCaseId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (): void => this.dialogRef.close(true),
        error: (error: unknown): void => {
          this.pending.set(false);
          this.error.set(error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error }));
        }
      });
  }
}
