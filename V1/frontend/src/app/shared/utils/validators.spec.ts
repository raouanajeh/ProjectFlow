import { FormControl, FormGroup } from '@angular/forms';
import { dateRangeValidator, fromIsoDate, matchFieldsValidator, PASSWORD_PATTERN, toIsoDate } from './validators';

describe('validators', () => {
  it('matchFieldsValidator signale une confirmation différente', () => {
    const group = new FormGroup(
      { password: new FormControl('Secret123'), confirm: new FormControl('Autre123') },
      { validators: matchFieldsValidator('password', 'confirm') },
    );
    expect(group.hasError('mismatch')).toBe(true);
    expect(group.controls.confirm.hasError('mismatch')).toBe(true);

    group.controls.confirm.setValue('Secret123');
    expect(group.hasError('mismatch')).toBe(false);
    expect(group.controls.confirm.errors).toBeNull();
  });

  it('dateRangeValidator refuse une fin avant le début', () => {
    const group = new FormGroup(
      { start: new FormControl(new Date(2027, 0, 10)), end: new FormControl(new Date(2027, 0, 5)) },
      { validators: dateRangeValidator('start', 'end') },
    );
    expect(group.hasError('dateRange')).toBe(true);
    group.controls.end.setValue(new Date(2027, 0, 10));
    expect(group.hasError('dateRange')).toBe(false);
  });

  it('convertit les dates ISO sans décalage de fuseau', () => {
    expect(toIsoDate(new Date(2027, 2, 9))).toBe('2027-03-09');
    expect(toIsoDate(null)).toBeNull();
    expect(fromIsoDate('2027-03-09')?.getDate()).toBe(9);
    expect(fromIsoDate(null)).toBeNull();
  });

  it('PASSWORD_PATTERN impose une lettre et un chiffre', () => {
    expect(PASSWORD_PATTERN.test('Password1')).toBe(true);
    expect(PASSWORD_PATTERN.test('password')).toBe(false);
    expect(PASSWORD_PATTERN.test('12345678')).toBe(false);
  });
});
