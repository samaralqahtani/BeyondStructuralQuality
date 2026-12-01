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
            return calculatePreviousDate(calendar, years, months, days, hours, minutes, seconds, value, Calendar.MILLISECOND);
        case (DateTickUnit.SECOND):
            return calculatePreviousDate(calendar, years, months, days, hours, minutes, value, Calendar.SECOND);
        case (DateTickUnit.MINUTE):
            return calculatePreviousDate(calendar, years, months, days, hours, value, Calendar.MINUTE);
        case (DateTickUnit.HOUR):
            return calculatePreviousDate(calendar, years, months, days, value, Calendar.HOUR_OF_DAY);
        case (DateTickUnit.DAY):
            return calculatePreviousDate(calendar, years, months, value, Calendar.DATE);
        case (DateTickUnit.MONTH):
            return calculatePreviousMonth(calendar, years, value);
        case (DateTickUnit.YEAR):
            return calculatePreviousYear(calendar, value);
        default:
            return null;
    }
}

private Date calculatePreviousDate(Calendar calendar, int years, int months, int days, int hours, int minutes, int value, int field) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, days, hours, minutes, value);
    Date previousDate = calendar.getTime();
    if (previousDate.getTime() >= date.getTime()) {
        calendar.set(field, value - 1);
        previousDate = calendar.getTime();
    }
    return previousDate;
}

private Date calculatePreviousMonth(Calendar calendar, int years, int value) {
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

private Date calculatePreviousYear(Calendar calendar, int value) {
    int months = this.tickMarkPosition == DateTickMarkPosition.START ? 0 : this.tickMarkPosition == DateTickMarkPosition.MIDDLE ? 6 : 11;
    int days = this.tickMarkPosition == DateTickMarkPosition.START ? 1 : this.tickMarkPosition == DateTickMarkPosition.MIDDLE ? 1 : 31;
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, months, days, 0, 0, 0);
    Date previousDate = calendar.getTime();
    if (previousDate.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        previousDate = calendar.getTime();
    }
    return previousDate;
}