import { FormControl } from '@angular/forms';
import { richtextMaxLength, richtextRequired } from './richtext-validators';

describe('richtext-validators', () => {
  describe('richtextRequired', () => {
    it.each([null, '', '<p></p>', '<p> </p>', '<p>&nbsp;</p>', '<p><br></p>'])(
      'should report required for empty content %p',
      (value: string | null) => {
        expect(richtextRequired(new FormControl(value))).toEqual({ required: 'i18n.qd.form.error.required' });
      }
    );

    it('should accept content with text', () => {
      expect(richtextRequired(new FormControl('<p>Please <b>resend</b></p>'))).toBeNull();
    });
  });

  describe('richtextMaxLength', () => {
    it('should ignore html tags when counting', () => {
      expect(richtextMaxLength(5)(new FormControl('<p><b>abcde</b></p>'))).toBeNull();
    });

    it('should report maxLength when the plain text is too long', () => {
      expect(richtextMaxLength(5)(new FormControl('<p>abcdef</p>'))).toEqual({
        maxLength: 'i18n.qd.form.error.maxLength'
      });
    });

    it('should expose the max length for the character counter', () => {
      expect((richtextMaxLength(5) as unknown as { maxLength: number }).maxLength).toBe(5);
    });
  });
});
