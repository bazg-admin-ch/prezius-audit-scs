import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DialogRef } from '@angular/cdk/dialog';
import { AbstractControl, ReactiveFormsModule, ValidationErrors, ValidatorFn } from '@angular/forms';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormDatepickerConfiguration,
  QdFormDropdownConfiguration,
  QdFormGroup,
  QdFormInputConfiguration,
  QdFormModule,
  QdFormOption,
  QdFormRadioButtonsConfiguration,
  QdFormTextAreaConfiguration,
  QdPageInfoBannerConfig,
  QdPageModule,
  QdSpinnerModule,
  QdValidators
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { AuditCaseDetailDto, SchedulingMode, StartAuditSchedulingRequestDto } from '../../../../modules/openapi';
import { DateUtils } from '../../../../shared/utils/date-utils';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { StartAuditSchedulingStore } from './start-audit-scheduling.store';

const DURATION_VALUES: readonly number[] = [0.5, 1, 1.5, 2, 2.5, 3, 3.5, 4, 4.5, 5];
const DATE_RANGE_MINIMUM_DAYS = 14;
const MINIMUM_DATE_ERROR = 'i18n.detail.startScheduling.minimumDate';
const MINIMUM_RANGE_ERROR = 'i18n.detail.startScheduling.minimumRange';

const nonBlankValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value: unknown = control.value;
  return typeof value === 'string' && value.trim().length > 0 ? null : { nonBlank: true };
};

const durationValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value: unknown = control.value;
  const duration: number =
    typeof value === 'number'
      ? value
      : typeof value === 'string' && value.trim().length > 0
        ? Number(value)
        : Number.NaN;
  return Number.isFinite(duration) && DURATION_VALUES.includes(duration) ? null : { durationInvalid: true };
};

@Component({
  selector: 'app-start-audit-scheduling-dialog',
  templateUrl: './start-audit-scheduling-dialog.html',
  styleUrls: ['./start-audit-scheduling-dialog.scss'],
  standalone: true,
  providers: [StartAuditSchedulingStore],
  imports: [
    DatePipe,
    QdButtonModule,
    QdDialogModule,
    QdFormModule,
    QdPageModule,
    QdSpinnerModule,
    ReactiveFormsModule,
    TranslateModule
  ]
})
export class StartAuditSchedulingDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  private readonly destroyRef = inject(DestroyRef);
  private readonly detailStore = inject(AuditCaseDetailStore);
  protected readonly schedulingStore = inject(StartAuditSchedulingStore);
  private readonly initialDetail: AuditCaseDetailDto | null = this.detailStore.detail();
  private readonly initialScheduling = this.initialDetail?.scheduling;
  private readonly today: Date = DateUtils.startOfDay(new Date());
  private readonly minimumTodayValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value: unknown = control.value;
    if (!(value instanceof Date) || Number.isNaN(value.getTime())) {
      return null;
    }
    return DateUtils.startOfDay(value).getTime() < this.today.getTime() ? { minimumDate: true } : null;
  };
  private readonly minimumRangeValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const startDate: unknown = this.rangeStartControl?.value;
    const endDate: unknown = control.value;
    if (
      this.modeControl?.value !== SchedulingMode.DateRange ||
      !(startDate instanceof Date) ||
      !(endDate instanceof Date)
    ) {
      return null;
    }
    const minimumEndDate: Date = DateUtils.addCalendarDays(startDate, DATE_RANGE_MINIMUM_DAYS - 1);
    return DateUtils.startOfDay(endDate).getTime() < minimumEndDate.getTime() ? { minimumRange: true } : null;
  };

  protected readonly SchedulingMode = SchedulingMode;
  protected readonly isRescheduling: boolean = Boolean(this.initialScheduling);
  protected readonly previousConfirmedAuditOn: Date | null = DateUtils.parseLocalDate(this.initialDetail?.auditOn);
  protected readonly previousConfirmedAuditUntil: Date | null = this.calculatePreviousConfirmedAuditUntil();

  protected readonly modeOptions: QdFormOption[] = [
    { i18n: 'i18n.detail.startScheduling.mode.dateRange', value: SchedulingMode.DateRange },
    { i18n: 'i18n.detail.startScheduling.mode.bindingRequest', value: SchedulingMode.BindingRequest }
  ];
  protected readonly modeConfig: QdFormRadioButtonsConfiguration = {
    label: { i18n: 'i18n.detail.startScheduling.mode.label' },
    options: this.modeOptions,
    align: 'vertical'
  };
  protected readonly durationOptions: QdFormOption[] = DURATION_VALUES.map((duration: number): QdFormOption => ({
    i18n: duration.toFixed(1),
    value: duration.toFixed(1)
  }));
  protected readonly durationConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.detail.startScheduling.durationDateRange' },
    options: this.durationOptions
  };
  protected readonly durationInputConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.detail.startScheduling.durationBindingRequest' },
    inputType: 'number',
    step: 0.5
  };
  protected readonly rangeStartDateConfig: QdFormDatepickerConfiguration = {
    label: { i18n: 'i18n.detail.startScheduling.rangeStart' },
    disabledDates: [{ to: this.today }],
    disabledDatesValidation: { errorKey: MINIMUM_DATE_ERROR }
  };
  protected readonly bindingDateConfig: QdFormDatepickerConfiguration = {
    label: { i18n: 'i18n.detail.startScheduling.bindingDate' },
    disabledDates: [{ to: this.today }],
    disabledDatesValidation: { errorKey: MINIMUM_DATE_ERROR }
  };
  protected readonly messageConfig: QdFormTextAreaConfiguration = {
    label: { i18n: 'i18n.detail.startScheduling.message' },
    hint: { i18n: 'i18n.detail.startScheduling.messageHint' },
    rows: 5
  };
  protected readonly infoBannerConfig: QdPageInfoBannerConfig = {
    state: 'info',
    i18n: 'i18n.detail.startScheduling.dateRangeNotice'
  };

  protected readonly modeControl = new QdFormControl<SchedulingMode>(
    this.initialScheduling?.mode ?? SchedulingMode.DateRange,
    QdValidators.required()
  );
  protected readonly durationControl = new QdFormControl<number | string | null>(
    (this.initialDetail?.auditDuration ?? 1).toFixed(1),
    [QdValidators.required(), durationValidator]
  );
  protected readonly rangeStartControl = new QdFormControl<Date | null>(
    DateUtils.parseLocalDate(this.initialScheduling?.requestedRangeStartOn),
    [QdValidators.date()]
  );
  protected readonly rangeEndControl = new QdFormControl<Date | null>(
    DateUtils.parseLocalDate(this.initialScheduling?.requestedRangeEndOn),
    [this.minimumRangeValidator, QdValidators.date()]
  );
  protected readonly bindingDateControl = new QdFormControl<Date | null>(
    DateUtils.parseLocalDate(this.initialScheduling?.requestedAuditOn),
    []
  );
  protected readonly messageControl = new QdFormControl<string>(this.initialScheduling?.messageToBp ?? '', [
    QdValidators.required(),
    nonBlankValidator,
    QdValidators.maxLength(1000)
  ]);
  protected readonly form = new QdFormGroup({
    mode: this.modeControl,
    auditDurationInDays: this.durationControl,
    requestedRangeStartOn: this.rangeStartControl,
    requestedRangeEndOn: this.rangeEndControl,
    requestedDate: this.bindingDateControl,
    messageToBp: this.messageControl
  });

  constructor() {
    this.updateModeValidators();
    this.modeControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((): void => {
      this.updateModeValidators();
      this.normalizeDurationForMode();
    });
    this.rangeStartControl.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((): void => {
      this.rangeEndControl.updateValueAndValidity({ emitEvent: false });
    });
  }

  protected get rangeEndDateConfig(): QdFormDatepickerConfiguration {
    const startDate: unknown = this.rangeStartControl.value;
    const minimumEndDate: Date =
      startDate instanceof Date
        ? DateUtils.laterDate(this.today, DateUtils.addCalendarDays(startDate, DATE_RANGE_MINIMUM_DAYS - 1))
        : this.today;
    return {
      label: { i18n: 'i18n.detail.startScheduling.rangeEnd' },
      disabledDates: [{ to: minimumEndDate }],
      disabledDatesValidation: { errorKey: MINIMUM_RANGE_ERROR }
    };
  }

  protected cancel(): void {
    this.dialogRef.close(false);
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.schedulingStore.pending()) {
      return;
    }

    const mode: SchedulingMode = this.modeControl.value;
    const messageToBp: string = this.messageControl.value;
    const auditDurationInDays: number = Number(this.durationControl.value);
    let request: StartAuditSchedulingRequestDto;

    if (mode === SchedulingMode.DateRange) {
      request = {
        mode,
        requestedRangeStartOn: DateUtils.formatLocalDate(this.rangeStartControl.value),
        requestedRangeEndOn: DateUtils.formatLocalDate(this.rangeEndControl.value),
        messageToBp,
        auditDurationInDays
      };
    } else {
      if (!(this.bindingDateControl.value instanceof Date)) {
        return;
      }
      request = {
        mode,
        requestedDate: DateUtils.formatLocalDate(this.bindingDateControl.value),
        messageToBp,
        auditDurationInDays
      };
    }

    this.schedulingStore
      .startAuditScheduling(request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.dialogRef.close(true));
  }

  private updateModeValidators(): void {
    const isDateRange: boolean = this.modeControl.value === SchedulingMode.DateRange;
    const dateValidators: ValidatorFn[] = [
      QdValidators.required(),
      QdValidators.date(),
      this.minimumTodayValidator,
      QdValidators.disabledDates([{ to: this.today }], MINIMUM_DATE_ERROR)
    ];
    this.rangeStartControl.setValidators(isDateRange ? dateValidators : null);
    this.rangeEndControl.setValidators(isDateRange ? [...dateValidators, this.minimumRangeValidator] : null);
    this.bindingDateControl.setValidators(isDateRange ? null : dateValidators);
    this.rangeStartControl.updateValueAndValidity({ emitEvent: false });
    this.rangeEndControl.updateValueAndValidity({ emitEvent: false });
    this.bindingDateControl.updateValueAndValidity({ emitEvent: false });
  }

  private calculatePreviousConfirmedAuditUntil(): Date | null {
    if (!this.previousConfirmedAuditOn) {
      return null;
    }
    const duration: number | null | undefined = this.initialDetail?.auditDuration;
    return duration === null || duration === undefined
      ? null
      : DateUtils.addCalendarDays(this.previousConfirmedAuditOn, Math.ceil(duration) - 1);
  }

  private normalizeDurationForMode(): void {
    const durationValue: number | string | null = this.durationControl.value;
    if (
      this.modeControl.value === SchedulingMode.DateRange &&
      typeof durationValue === 'number' &&
      DURATION_VALUES.includes(durationValue)
    ) {
      this.durationControl.setValue(durationValue.toFixed(1), { emitEvent: false });
    } else if (this.modeControl.value === SchedulingMode.BindingRequest && typeof durationValue === 'string') {
      const duration: number = Number(durationValue);
      if (DURATION_VALUES.includes(duration)) {
        this.durationControl.setValue(duration, { emitEvent: false });
      }
    }
  }
}
