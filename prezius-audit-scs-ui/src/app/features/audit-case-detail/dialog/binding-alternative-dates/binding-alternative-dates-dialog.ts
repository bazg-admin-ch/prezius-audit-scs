import { DatePipe } from '@angular/common';
import { DialogRef } from '@angular/cdk/dialog';
import { Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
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
import { TranslateModule } from '@ngx-translate/core';
import {
  AuditCaseDetailDto,
  ProposeAuditDatesRequestDto,
  SchedulingMode,
  SchedulingStatus
} from '../../../../modules/openapi';
import { DateUtils } from '../../../../shared/utils/date-utils';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { ProposeAuditDatesStore } from '../propose-audit-dates/propose-audit-dates.store';

@Component({
  selector: 'app-binding-alternative-dates-dialog',
  templateUrl: './binding-alternative-dates-dialog.html',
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
export class BindingAlternativeDatesDialog {
  private readonly dialogRef = inject(DialogRef<'back' | 'submitted'>);
  private readonly destroyRef = inject(DestroyRef);
  private readonly detail: AuditCaseDetailDto | null = inject(AuditCaseDetailStore).detail();
  protected readonly proposalsStore = inject(ProposeAuditDatesStore);
  protected readonly requestedOn: Date | null = DateUtils.parseLocalDate(this.detail?.scheduling?.requestedAuditOn);
  protected readonly allowedEnd: Date | null = DateUtils.parseLocalDate(this.detail?.scheduling?.allowedProposalEndOn);
  protected readonly infoBannerConfig: QdPageInfoBannerConfig = {
    state: 'info',
    i18n: 'i18n.detail.bindingAlternatives.notice'
  };
  private readonly earliestStart: Date | null = this.requestedOn
    ? DateUtils.laterDate(this.requestedOn, DateUtils.startOfDay(new Date()))
    : null;
  protected readonly canPropose: boolean =
    this.detail?.scheduling?.mode === SchedulingMode.BindingRequest &&
    this.detail.scheduling.status === SchedulingStatus.AwaitingBpResponse &&
    this.earliestStart !== null &&
    this.allowedEnd !== null &&
    this.earliestStart <= this.allowedEnd;
  private readonly dateValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const value: unknown = control.value;
    if (!(value instanceof Date) || Number.isNaN(value.getTime())) {
      return null;
    }
    const start: Date = DateUtils.startOfDay(value);
    return !this.earliestStart || !this.allowedEnd || start < this.earliestStart || start > this.allowedEnd
      ? { outsideRange: true }
      : null;
  };
  private readonly distinctDatesValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
    const values: unknown[] = [control.get('first')?.value, control.get('second')?.value, control.get('third')?.value];
    const dates: string[] = values
      .filter((value: unknown): value is Date => value instanceof Date && !Number.isNaN(value.getTime()))
      .map((value: Date): string => DateUtils.formatLocalDate(value));
    return dates.length === new Set(dates).size ? null : { duplicateDates: true };
  };
  protected readonly dateConfigs: readonly QdFormDatepickerConfiguration[] = [1, 2, 3].map(
    (option: number): QdFormDatepickerConfiguration => ({
      label: { i18n: `i18n.detail.bindingAlternatives.option${option}` },
      disabledDates: this.canPropose
        ? [{ to: this.earliestStart! }, { from: this.allowedEnd! }]
        : [{ to: new Date(9999, 11, 31) }],
      disabledDatesValidation: { errorKey: 'i18n.detail.bindingAlternatives.outsideRange' }
    })
  );
  protected readonly firstControl = new QdFormControl<Date | null>(null, [
    QdValidators.required(),
    QdValidators.date(),
    this.dateValidator
  ]);
  protected readonly secondControl = new QdFormControl<Date | null>(null, [QdValidators.date(), this.dateValidator]);
  protected readonly thirdControl = new QdFormControl<Date | null>(null, [QdValidators.date(), this.dateValidator]);
  protected readonly form = new QdFormGroup(
    { first: this.firstControl, second: this.secondControl, third: this.thirdControl },
    this.distinctDatesValidator
  );

  protected back(): void {
    this.dialogRef.close('back');
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (!this.canPropose || this.form.invalid || this.proposalsStore.pending()) {
      return;
    }
    const dates: Date[] = [this.firstControl.value, this.secondControl.value, this.thirdControl.value].filter(
      (value: Date | null): value is Date => value instanceof Date && !Number.isNaN(value.getTime())
    );
    const request: ProposeAuditDatesRequestDto = {
      proposedAuditDates: dates.map((date: Date): string => DateUtils.formatLocalDate(date))
    };
    this.proposalsStore
      .proposeAuditDates(request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((): void => this.dialogRef.close('submitted'));
  }
}
