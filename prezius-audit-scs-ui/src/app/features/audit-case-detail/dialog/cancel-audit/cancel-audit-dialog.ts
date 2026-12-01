import { Component, inject } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { AbstractControl, ReactiveFormsModule, ValidationErrors, ValidatorFn } from '@angular/forms';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormGroup,
  QdFormModule,
  QdFormTextAreaConfiguration,
  QdPageModule,
  QdSpinnerModule,
  QdTextSectionModule,
  QdValidators
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { CancelAuditCaseRequestDto } from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';

const nonBlankValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value: unknown = control.value;
  return typeof value === 'string' && value.trim().length > 0 ? null : { nonBlank: true };
};

@Component({
  selector: 'app-cancel-audit-dialog',
  templateUrl: './cancel-audit-dialog.html',
  standalone: true,
  imports: [
    QdButtonModule,
    QdDialogModule,
    QdFormModule,
    QdPageModule,
    QdSpinnerModule,
    QdTextSectionModule,
    ReactiveFormsModule,
    TranslateModule
  ]
})
export class CancelAuditDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  protected readonly detailStore = inject(AuditCaseDetailStore);

  protected readonly reasonConfig: QdFormTextAreaConfiguration = {
    label: { i18n: 'i18n.detail.cancelAudit.reason' },
    hint: { i18n: 'i18n.detail.cancelAudit.reasonHint' },
    rows: 5
  };
  protected readonly reasonControl = new QdFormControl<string>('', [
    QdValidators.required(),
    nonBlankValidator,
    QdValidators.maxLength(1000)
  ]);
  protected readonly form = new QdFormGroup({
    cancelReason: this.reasonControl
  });

  protected cancel(): void {
    this.dialogRef.close(false);
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.detailStore.cancelAuditPending()) {
      return;
    }

    const request: CancelAuditCaseRequestDto = {
      cancelReason: this.reasonControl.value
    };
    this.detailStore.cancelAuditCase(request).subscribe((): void => this.dialogRef.close(true));
  }
}
