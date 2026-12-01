import { HttpErrorResponse } from '@angular/common/http';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { Component, inject, signal } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import { QdButtonModule, QdDialogModule, QdSpinnerModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';

interface CloseAuditDialogData {
  auditCaseId: string;
}

@Component({
  selector: 'app-close-audit-dialog',
  templateUrl: './close-audit-dialog.html',
  standalone: true,
  imports: [QdButtonModule, QdDialogModule, QdSpinnerModule, QdTextSectionModule, TranslateModule]
})
export class CloseAuditDialog {
  private readonly dialogRef = inject(DialogRef);
  private readonly data = inject(DIALOG_DATA) as CloseAuditDialogData;
  private readonly auditCaseDetailStore = inject(AuditCaseDetailStore);

  protected readonly loading = signal(false);
  protected readonly error = signal<HttpErrorResponse | null>(null);

  protected cancel(): void {
    if (!this.loading()) {
      this.dialogRef.close(false);
    }
  }

  protected confirm(): void {
    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auditCaseDetailStore.closeAudit(this.data.auditCaseId).subscribe({
      next: (): void => {
        this.dialogRef.close(true);
      },
      error: (error: unknown): void => {
        this.loading.set(false);
        this.error.set(error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error }));
      }
    });
  }
}
