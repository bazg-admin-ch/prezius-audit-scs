import { DatePipe } from '@angular/common';
import { DialogRef } from '@angular/cdk/dialog';
import { Component, DestroyRef, inject, signal, WritableSignal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { QdButtonModule, QdDialogModule, QdSpinnerModule } from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { DateUtils } from '../../../../shared/utils/date-utils';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { ConfirmAuditDateStore } from './confirm-audit-date.store';

interface ProposedAuditDate {
  value: string;
  date: Date | null;
}

@Component({
  selector: 'app-confirm-audit-date-dialog',
  templateUrl: './confirm-audit-date-dialog.html',
  standalone: true,
  providers: [ConfirmAuditDateStore],
  imports: [DatePipe, QdButtonModule, QdDialogModule, QdSpinnerModule, TranslateModule]
})
export class ConfirmAuditDateDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  private readonly destroyRef = inject(DestroyRef);
  private readonly detailStore = inject(AuditCaseDetailStore);
  protected readonly confirmationStore = inject(ConfirmAuditDateStore);
  protected readonly selectedDate: WritableSignal<string | null> = signal(null);
  protected readonly proposedDates: readonly ProposedAuditDate[] = (
    this.detailStore.detail()?.scheduling?.proposedAuditDates ?? []
  )
    .slice(0, 3)
    .map((value: string): ProposedAuditDate => ({ value, date: DateUtils.parseLocalDate(value) }))
    .sort((first: ProposedAuditDate, second: ProposedAuditDate): number => {
      if (first.date === null) {
        return second.date === null ? 0 : 1;
      }
      if (second.date === null) {
        return -1;
      }
      return first.date.getTime() - second.date.getTime();
    });

  protected isSelectable(option: ProposedAuditDate): boolean {
    return (
      option.date !== null &&
      DateUtils.formatLocalDate(option.date) === option.value &&
      DateUtils.startOfDay(option.date).getTime() >= DateUtils.startOfDay(new Date()).getTime()
    );
  }

  protected canConfirm(): boolean {
    const selected: ProposedAuditDate | undefined = this.proposedDates.find(
      (option: ProposedAuditDate): boolean => option.value === this.selectedDate()
    );
    return !this.confirmationStore.pending() && selected !== undefined && this.isSelectable(selected);
  }

  protected selectDate(value: string): void {
    const option: ProposedAuditDate | undefined = this.proposedDates.find(
      (candidate: ProposedAuditDate): boolean => candidate.value === value
    );
    if (!this.confirmationStore.pending() && option && this.isSelectable(option)) {
      this.selectedDate.set(value);
    }
  }

  protected cancel(): void {
    if (!this.confirmationStore.pending()) {
      this.dialogRef.close(false);
    }
  }

  protected confirm(): void {
    const auditOn: string | null = this.selectedDate();
    if (!auditOn || !this.canConfirm()) {
      return;
    }
    this.confirmationStore
      .confirmAuditDate({ auditOn })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.dialogRef.close(true));
  }
}
