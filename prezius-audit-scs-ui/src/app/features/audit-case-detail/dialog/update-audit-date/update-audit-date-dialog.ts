import { Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DialogRef } from '@angular/cdk/dialog';
import { ReactiveFormsModule } from '@angular/forms';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormDatepickerConfiguration,
  QdFormDropdownConfiguration,
  QdFormGroup,
  QdFormModule,
  QdFormOption,
  QdPageInfoBannerConfig,
  QdPageModule,
  QdValidators
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { merge } from 'rxjs';
import { UpdateAuditDateRequest } from '../../../../modules/openapi';
import { DateUtils } from '../../../../shared/utils/date-utils';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';

const DURATION_VALUES: readonly number[] = [0.5, 1, 1.5, 2, 2.5, 3, 3.5, 4, 4.5, 5];

@Component({
  selector: 'app-update-audit-date-dialog',
  templateUrl: './update-audit-date-dialog.html',
  styleUrls: ['./update-audit-date-dialog.scss'],
  standalone: true,
  imports: [QdButtonModule, QdDialogModule, QdFormModule, QdPageModule, ReactiveFormsModule, TranslateModule]
})
export class UpdateAuditDateDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly detailStore = inject(AuditCaseDetailStore);
  private readonly today = DateUtils.startOfDay(new Date());

  protected readonly durationOptions: QdFormOption[] = DURATION_VALUES.map((duration: number): QdFormOption => ({
    i18n: duration.toFixed(1),
    value: duration.toFixed(1)
  }));
  protected readonly durationConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.detail.updateAuditDate.duration' },
    options: this.durationOptions
  };
  protected readonly startDateConfig: QdFormDatepickerConfiguration = {
    label: { i18n: 'i18n.detail.updateAuditDate.startDate' },
    disabledDates: [{ to: this.today }],
    disabledDatesValidation: true
  };
  protected readonly endDateConfig: QdFormDatepickerConfiguration = {
    label: { i18n: 'i18n.detail.updateAuditDate.endDate' },
    readonly: true
  };
  protected readonly infoBannerConfig: QdPageInfoBannerConfig = {
    state: 'info',
    i18n: 'i18n.detail.updateAuditDate.notice'
  };

  protected readonly durationControl = new QdFormControl<string>(
    (this.detailStore.detail()?.auditDuration ?? 1).toFixed(1),
    QdValidators.required()
  );
  protected readonly startDateControl = new QdFormControl<Date>(
    DateUtils.parseLocalDate(this.detailStore.detail()?.auditOn) ?? this.today,
    [
      QdValidators.required(),
      QdValidators.date(),
      QdValidators.disabledDates([{ to: this.today }], 'i18n.detail.updateAuditDate.minimumDate')
    ]
  );
  protected readonly endDateControl = new QdFormControl<Date>(this.calculateEndDate());
  protected readonly form = new QdFormGroup({
    auditDurationInDays: this.durationControl,
    auditOn: this.startDateControl,
    auditUntil: this.endDateControl
  });

  constructor() {
    merge(this.durationControl.valueChanges, this.startDateControl.valueChanges)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.endDateControl.setValue(this.calculateEndDate()));
  }

  protected cancel(): void {
    this.dialogRef.close(false);
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      return;
    }

    const auditOn: unknown = this.startDateControl.value;
    const durationValue: unknown = this.durationControl.value;
    if (!(auditOn instanceof Date) || typeof durationValue !== 'string') {
      return;
    }

    const request: UpdateAuditDateRequest = {
      auditOn: DateUtils.formatLocalDate(auditOn),
      auditDurationInDays: Number(durationValue)
    };
    this.detailStore
      .updateAuditDate(request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.dialogRef.close(true));
  }

  private calculateEndDate(): Date {
    const auditOn: unknown = this.startDateControl?.value;
    const durationValue: unknown = this.durationControl?.value;
    const startDate: Date =
      auditOn instanceof Date ? auditOn : (DateUtils.parseLocalDate(this.detailStore.detail()?.auditOn) ?? this.today);
    const duration: number =
      typeof durationValue === 'string' ? Number(durationValue) : (this.detailStore.detail()?.auditDuration ?? 1);
    const endDate: Date = new Date(startDate);
    endDate.setDate(endDate.getDate() + Math.ceil(duration) - 1);
    return endDate;
  }
}
