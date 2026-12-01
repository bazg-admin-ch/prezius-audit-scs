import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

const toPlainText = (html: string | null): string =>
  new DOMParser().parseFromString(html ?? '', 'text/html').body.textContent ?? '';

export const richtextRequired: ValidatorFn = (control: AbstractControl): ValidationErrors | null =>
  toPlainText(control.value).trim().length === 0 ? { required: 'i18n.qd.form.error.required' } : null;

export const richtextMaxLength = (max: number): ValidatorFn => {
  const validator: ValidatorFn = (control: AbstractControl): ValidationErrors | null =>
    toPlainText(control.value).length <= max ? null : { maxLength: 'i18n.qd.form.error.maxLength' };
  return Object.assign(validator, { maxLength: max });
};
