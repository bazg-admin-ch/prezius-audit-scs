import { DateUtils } from './date-utils';

describe(DateUtils.name, () => {
  it('givenDateWithTime_whenStartingDay_thenReturnsLocalMidnightWithoutChangingInput', () => {
    const date: Date = new Date(2026, 8, 28, 15, 30);

    expect(DateUtils.startOfDay(date)).toEqual(new Date(2026, 8, 28));
    expect(date).toEqual(new Date(2026, 8, 28, 15, 30));
  });

  it('givenDateNearMonthEnd_whenAddingCalendarDays_thenCrossesMonthAndKeepsInputUnchanged', () => {
    const date: Date = new Date(2026, 0, 29, 15);

    expect(DateUtils.addCalendarDays(date, 13)).toEqual(new Date(2026, 1, 11));
    expect(date).toEqual(new Date(2026, 0, 29, 15));
  });

  it('givenDateBeforeDaylightSavingChange_whenAddingCalendarDays_thenUsesLocalCalendarDays', () => {
    const date: Date = new Date(2026, 2, 28, 12);

    expect(DateUtils.addCalendarDays(date, 2)).toEqual(new Date(2026, 2, 30));
  });

  it('givenTwoDates_whenChoosingLaterDate_thenReturnsLaterInput', () => {
    const earlier: Date = new Date(2026, 8, 28);
    const later: Date = new Date(2026, 9, 1);

    expect(DateUtils.laterDate(earlier, later)).toBe(later);
    expect(DateUtils.laterDate(later, earlier)).toBe(later);
  });

  it('givenValidLocalDate_whenParsingAndFormatting_thenPreservesCalendarDate', () => {
    const date: Date = new Date(2028, 1, 29);

    expect(DateUtils.parseLocalDate('2028-02-29')).toEqual(date);
    expect(DateUtils.formatLocalDate(date)).toBe('2028-02-29');
  });

  it.each([undefined, '', '2026-02-29', '2026-13-01', '2026-00-01', 'not-a-date'])(
    'givenInvalidLocalDate_%s_whenParsing_thenReturnsNull',
    (value: string | undefined) => {
      expect(DateUtils.parseLocalDate(value)).toBeNull();
    }
  );
});
