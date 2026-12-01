protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int hours = calendar.get(Calendar.HOUR_OF_DAY);
    int minutes = calendar.get(Calendar.MINUTE);
    int seconds = calendar.get(Calendar.SECOND);
    int milliseconds = calendar.get(Calendar.MILLISECOND);

    switch (unit.getUnit()) {
        case (DateTickUnit.MILLISECOND):
            return calculatePreviousDate(calendar, date, years, months, days, hours, minutes, seconds, value, Calendar.MILLISECOND);
        case (DateTickUnit.SECOND):
            return calculatePreviousDate(calendar, date, years, months, days, hours, minutes, value, Calendar.SECOND);
        case (DateTickUnit.MINUTE):
            return calculatePreviousDate(calendar, date, years, months, days, hours, value, Calendar.MINUTE);
        case (DateTickUnit.HOUR):
            return calculatePreviousDate(calendar, date, years, months, days, value, Calendar.HOUR_OF_DAY);
        case (DateTickUnit.DAY):
            return calculatePreviousDate(calendar, date, years, months, value, Calendar.DATE);
        case (DateTickUnit.MONTH):
            return calculatePreviousMonth(calendar, date, years, value);
        case(DateTickUnit.YEAR):
            return calculatePreviousYear(calendar, date, value);
        default: return null;
    }
}

private Date calculatePreviousDate(Calendar calendar, Date date, int years, int months, int days, int hours, int minutes, int value, int field) {
    calendar.set(years, months, days, hours, minutes, value);
    Date d = calendar.getTime();
    if (d.getTime() >= date.getTime()) {
        calendar.set(field, value - 1);
        d = calendar.getTime();
    }
    return d;
}

private Date calculatePreviousMonth(Calendar calendar, Date date, int years, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, value, 1, 0, 0, 0);
    Month month = new Month(calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    long millis = standardDate.getTime();
    if (millis >= date.getTime()) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    }
    return standardDate;
}

private Date calculatePreviousYear(Calendar calendar, Date date, int value) {
    int months, days;
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        months = 0;
        days = 1;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        months = 6;
        days = 1;
    } else {
        months = 11;
        days = 31;
    }
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, months, days, 0, 0, 0);
    Date d = calendar.getTime();
    if (d.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        d = calendar.getTime();
    }
    return d;
}