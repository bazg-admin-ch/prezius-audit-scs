import { DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslateModule } from '@ngx-translate/core';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormDropdownConfiguration,
  QdFormGroup,
  QdFormModule,
  QdSpinnerModule,
  QdValidators
} from '@quadrel-enterprise-ui/framework';
import { CreateManualAuditCase201Response, EligibleBusinessPartnerDto, LegalBasis } from '../../../../modules/openapi';
import { OverviewStore } from '../../overview.store';

@Component({
  selector: 'app-create-manual-audit-case-dialog',
  templateUrl: './create-manual-audit-case-dialog.html',
  standalone: true,
  imports: [QdButtonModule, QdDialogModule, QdFormModule, QdSpinnerModule, ReactiveFormsModule, TranslateModule]
})
export class CreateManualAuditCaseDialog {
  private readonly dialogRef = inject(DialogRef<string | false>);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly store = inject(OverviewStore);
  protected readonly pending = signal(false);
  protected readonly error = signal<HttpErrorResponse | null>(null);
  protected readonly legalBasisControl = new QdFormControl<LegalBasis | null>(null, QdValidators.required());
  protected readonly partnerControl = new QdFormControl<string | null>(null, QdValidators.required());
  protected readonly form = new QdFormGroup({
    legalBasis: this.legalBasisControl,
    businessPartnerId: this.partnerControl
  });
  protected readonly legalBasisConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.overview.create.type' },
    options: Object.values(LegalBasis).map((basis: LegalBasis) => ({
      value: basis,
      i18n: `i18n.overview.table.legalBasis.${basis}`
    }))
  };
  protected readonly partnerConfig = computed<QdFormDropdownConfiguration>(() => ({
    label: { i18n: 'i18n.overview.filter.businessPartnerId' },
    filter: true,
    options: this.store.eligiblePartners().map((partner: EligibleBusinessPartnerDto) => ({
      value: partner.businessPartnerId,
      i18n: partner.name
    }))
  }));

  constructor() {
    this.store.loadEligiblePartners();
  }

  protected cancel(): void {
    if (!this.pending()) {
      this.dialogRef.close(false);
    }
  }

  protected confirm(): void {
    this.form.markAllAsTouched();
    const legalBasis: LegalBasis | null = this.legalBasisControl.value;
    const businessPartnerId: string | null = this.partnerControl.value;
    if (!this.canSubmit() || !legalBasis || !businessPartnerId) {
      return;
    }
    this.pending.set(true);
    this.error.set(null);
    this.store
      .createManualAuditCase({ legalBasis, businessPartnerId })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response: CreateManualAuditCase201Response): void => this.dialogRef.close(response.id),
        error: (error: unknown): void => {
          this.pending.set(false);
          this.error.set(error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error }));
        }
      });
  }

  protected canSubmit(): boolean {
    return (
      !this.pending() &&
      !this.store.eligiblePartnersLoading() &&
      !this.store.eligiblePartnersError() &&
      this.form.valid &&
      this.store
        .eligiblePartners()
        .some((partner: EligibleBusinessPartnerDto): boolean => partner.businessPartnerId === this.partnerControl.value)
    );
  }
}
