protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case (DateTickUnit.MILLISECOND):
            return calculatePreviousStandardDate(calendar, date, Calendar.MILLISECOND, value);
        case (DateTickUnit.SECOND):
            return calculatePreviousStandardDate(calendar, date, Calendar.SECOND, value);
        case (DateTickUnit.MINUTE):
            return calculatePreviousStandardDate(calendar, date, Calendar.MINUTE, value);
        case (DateTickUnit.HOUR):
            return calculatePreviousStandardDate(calendar, date, Calendar.HOUR_OF_DAY, value);
        case (DateTickUnit.DAY):
            return calculatePreviousStandardDate(calendar, date, Calendar.DATE, value);
        case (DateTickUnit.MONTH):
            return calculatePreviousStandardMonth(calendar, date, value);
        case(DateTickUnit.YEAR):
            return calculatePreviousStandardYear(calendar, date, value);
        default: return null;
    }
}

private Date calculatePreviousStandardDate(Calendar calendar, Date date, int calendarField, int value) {
    calendar.set(calendarField, value);
    Date standardDate = calendar.getTime();
    if (standardDate.getTime() >= date.getTime()) {
        calendar.set(calendarField, value - 1);
        standardDate = calendar.getTime();
    }
    return standardDate;
}

private Date calculatePreviousStandardMonth(Calendar calendar, Date date, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), value, 1, 0, 0, 0);
    Month month = new Month(calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    if (standardDate.getTime() >= date.getTime()) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    }
    return standardDate;
}

private Date calculatePreviousStandardYear(Calendar calendar, Date date, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, getMonthForPosition(), getDayForPosition(), 0, 0, 0);
    Date standardDate = calendar.getTime();
    if (standardDate.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        standardDate = calendar.getTime();
    }
    return standardDate;
}

private int getMonthForPosition() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 6;
    } else {
        return 11;
    }
}

private int getDayForPosition() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 1;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 1;
    } else {
        return 31;
    }
}