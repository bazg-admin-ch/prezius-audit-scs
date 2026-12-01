import { DatePipe, formatDate } from '@angular/common';
import { DialogRef } from '@angular/cdk/dialog';
import { Component, DestroyRef, inject, LOCALE_ID, Signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, ReactiveFormsModule, ValidationErrors, ValidatorFn } from '@angular/forms';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormDatepickerConfiguration,
  QdFormGroup,
  QdFormModule,
  QdPageInfoBannerConfig,
  QdPageModule,
  QdSpinnerModule,
  QdValidators
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { map, of } from 'rxjs';
import {
  AuditCaseDetailDto,
  ProposeAuditDatesRequestDto,
  SchedulingMode,
  SchedulingStatus
} from '../../../../modules/openapi';
import { DateUtils } from '../../../../shared/utils/date-utils';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { ProposeAuditDatesStore } from './propose-audit-dates.store';

@Component({
  selector: 'app-propose-audit-dates-dialog',
  templateUrl: './propose-audit-dates-dialog.html',
  styleUrls: ['./propose-audit-dates-dialog.scss'],
  standalone: true,
  providers: [ProposeAuditDatesStore],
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
export class ProposeAuditDatesDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  private readonly destroyRef = inject(DestroyRef);
  private readonly detailStore = inject(AuditCaseDetailStore);
  private readonly translate = inject(TranslateService);
  private readonly locale: string = inject(LOCALE_ID);
  protected readonly proposalsStore = inject(ProposeAuditDatesStore);
  private readonly detail: AuditCaseDetailDto | null = this.detailStore.detail();
  private readonly today: Date = DateUtils.startOfDay(new Date());
  protected readonly rangeStart: Date | null = DateUtils.parseLocalDate(this.detail?.scheduling?.requestedRangeStartOn);
  protected readonly rangeEnd: Date | null = DateUtils.parseLocalDate(this.detail?.scheduling?.requestedRangeEndOn);
  protected readonly duration: number | null = this.detail?.auditDuration ?? null;
  protected readonly infoBannerConfig: Signal<QdPageInfoBannerConfig | null> = toSignal(
    this.rangeStart && this.rangeEnd
      ? this.translate
          .stream('i18n.detail.proposeDates.notice', {
            rangeStart: formatDate(this.rangeStart, 'dd.MM.yyyy', this.locale),
            rangeEnd: formatDate(this.rangeEnd, 'dd.MM.yyyy', this.locale)
          })
          .pipe(map((message: string): QdPageInfoBannerConfig => ({ state: 'warning', i18n: message })))
      : of(null),
    { initialValue: null }
  );
  private readonly latestStart: Date | null =
    this.rangeEnd && this.duration && Number.isFinite(this.duration) && this.duration > 0
      ? DateUtils.addCalendarDays(this.rangeEnd, 1 - Math.ceil(this.duration))
      : null;
  private readonly earliestStart: Date | null = this.rangeStart
    ? DateUtils.laterDate(this.rangeStart, this.today)
    : null;
  private readonly validDateValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value: unknown = control.value;
    if (!(value instanceof Date) || Number.isNaN(value.getTime())) {
      return null;
    }
    if (!this.earliestStart || !this.latestStart) {
      return { outsideRange: true };
    }
    const start: Date = DateUtils.startOfDay(value);
    return start < this.earliestStart || start > this.latestStart ? { outsideRange: true } : null;
  };
  private readonly distinctDatesValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const values: unknown[] = [control.get('first')?.value, control.get('second')?.value, control.get('third')?.value];
    const dates: string[] = values
      .filter((value: unknown): value is Date => value instanceof Date && !Number.isNaN(value.getTime()))
      .map((value: Date): string => DateUtils.formatLocalDate(value));
    return new Set(dates).size === dates.length ? null : { duplicateDates: true };
  };

  protected readonly dateConfigs: readonly QdFormDatepickerConfiguration[] = [1, 2, 3].map(
    (option: number): QdFormDatepickerConfiguration => ({
      label: { i18n: `i18n.detail.proposeDates.option${option}` },
      disabledDates:
        this.earliestStart && this.latestStart ? [{ to: this.earliestStart }, { from: this.latestStart }] : [],
      disabledDatesValidation: { errorKey: 'i18n.detail.proposeDates.outsideRange' }
    })
  );
  protected readonly firstControl = new QdFormControl<Date | null>(null, [
    QdValidators.required(),
    QdValidators.date(),
    this.validDateValidator
  ]);
  protected readonly secondControl = new QdFormControl<Date | null>(null, [
    QdValidators.required(),
    QdValidators.date(),
    this.validDateValidator
  ]);
  protected readonly thirdControl = new QdFormControl<Date | null>(null, [
    QdValidators.required(),
    QdValidators.date(),
    this.validDateValidator
  ]);
  protected readonly form = new QdFormGroup(
    { first: this.firstControl, second: this.secondControl, third: this.thirdControl },
    this.distinctDatesValidator
  );
  protected readonly canPropose: boolean =
    this.detail?.scheduling?.mode === SchedulingMode.DateRange &&
    this.detail.scheduling.status === SchedulingStatus.AwaitingBpResponse &&
    this.earliestStart !== null &&
    this.latestStart !== null &&
    this.earliestStart <= this.latestStart;

  protected endDateFor(start: Date | null): Date | null {
    return start instanceof Date && !Number.isNaN(start.getTime()) && this.duration && this.duration > 1
      ? DateUtils.addCalendarDays(start, Math.ceil(this.duration) - 1)
      : null;
  }

  protected cancel(): void {
    this.dialogRef.close(false);
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (!this.canPropose || this.form.invalid || this.proposalsStore.pending()) {
      return;
    }
    const first: Date | null = this.firstControl.value;
    const second: Date | null = this.secondControl.value;
    const third: Date | null = this.thirdControl.value;
    if (!(first instanceof Date) || !(second instanceof Date) || !(third instanceof Date)) {
      return;
    }
    const request: ProposeAuditDatesRequestDto = {
      proposedAuditDates: [first, second, third].map((date: Date): string => DateUtils.formatLocalDate(date))
    };
    this.proposalsStore
      .proposeAuditDates(request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.dialogRef.close(true));
  }
}
