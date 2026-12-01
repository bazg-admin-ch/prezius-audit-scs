import { DatePipe } from '@angular/common';
import { DialogRef } from '@angular/cdk/dialog';
import { Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  QdButtonModule,
  QdDialogModule,
  QdPageInfoBannerConfig,
  QdPageModule,
  QdSpinnerModule
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { AcceptAuditDateStore } from './accept-audit-date.store';

@Component({
  selector: 'app-accept-audit-date-dialog',
  templateUrl: './accept-audit-date-dialog.html',
  standalone: true,
  providers: [AcceptAuditDateStore],
  imports: [DatePipe, QdButtonModule, QdDialogModule, QdPageModule, QdSpinnerModule, TranslateModule]
})
export class AcceptAuditDateDialog {
  private readonly dialogRef = inject(DialogRef<'alternatives' | 'accepted'>);
  private readonly destroyRef = inject(DestroyRef);
  private readonly detailStore = inject(AuditCaseDetailStore);
  protected readonly acceptanceStore = inject(AcceptAuditDateStore);
  protected readonly requestedAuditOn: string | undefined = this.detailStore.detail()?.scheduling?.requestedAuditOn;
  protected readonly infoBannerConfig: QdPageInfoBannerConfig = {
    state: 'info',
    i18n: 'i18n.detail.acceptDate.notice'
  };

  protected cancel(): void {
    this.dialogRef.close();
  }

  protected alternatives(): void {
    this.dialogRef.close('alternatives');
  }

  protected accept(): void {
    if (this.acceptanceStore.pending()) {
      return;
    }
    this.acceptanceStore
      .acceptAuditDate()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.dialogRef.close('accepted'));
  }
}
