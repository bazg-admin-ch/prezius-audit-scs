export class DateUtils {
  static startOfDay(date: Date): Date {
    return new Date(date.getFullYear(), date.getMonth(), date.getDate());
  }

  static addCalendarDays(date: Date, days: number): Date {
    const result: Date = DateUtils.startOfDay(date);
    result.setDate(result.getDate() + days);
    return result;
  }

  static laterDate(first: Date, second: Date): Date {
    return first.getTime() >= second.getTime() ? first : second;
  }

  static parseLocalDate(value: string | undefined): Date | null {
    if (!value) {
      return null;
    }
    const dateParts: number[] = value.split('-').map(Number);
    const year: number | undefined = dateParts[0];
    const month: number | undefined = dateParts[1];
    const day: number | undefined = dateParts[2];
    if (!year || !month || !day) {
      return null;
    }
    const date: Date = new Date(year, month - 1, day);
    return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day ? date : null;
  }

  static formatLocalDate(date: Date): string {
    const year: number = date.getFullYear();
    const month: string = String(date.getMonth() + 1).padStart(2, '0');
    const day: string = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
