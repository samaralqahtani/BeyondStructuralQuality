protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return adjustDate(calendar, value, 0, 0, 0, 0, 0, 0, date, Calendar.MILLISECOND);

        case DateTickUnit.SECOND:
            return adjustDate(calendar, value, 0, 0, 0, 0, getMillisecondsForPosition(), 0, date, Calendar.SECOND);

        case DateTickUnit.MINUTE:
            return adjustDate(calendar, value, 0, 0, 0, getSecondsForPosition(), 0, 0, date, Calendar.MINUTE);

        case DateTickUnit.HOUR:
            return adjustDate(calendar, value, 0, 0, getMinutesForPosition(), getSecondsForPosition(), 0, 0, date, Calendar.HOUR_OF_DAY);

        case DateTickUnit.DAY:
            return adjustDate(calendar, value, 0, getHoursForPosition(), 0, 0, 0, 0, date, Calendar.DATE);

        case DateTickUnit.MONTH:
            return adjustMonth(calendar, value, date);

        case DateTickUnit.YEAR:
            return adjustDate(calendar, value, getMonthsForPosition(), getDaysForPosition(), 0, 0, 0, 0, date, Calendar.YEAR);

        default:
            return null;
    }
}

private Date adjustDate(Calendar calendar, int value, int months, int days, int hours, int minutes, int seconds, int milliseconds, Date date, int field) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), months, days, hours, minutes, seconds);
    calendar.set(field, value);
    Date adjustedDate = calendar.getTime();
    if (adjustedDate.getTime() >= date.getTime()) {
        calendar.set(field, value - 1);
        adjustedDate = calendar.getTime();
    }
    return adjustedDate;
}

private Date adjustMonth(Calendar calendar, int value, Date date) {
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

private int getMillisecondsForPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 500;
        case END:
            return 999;
        default:
            return 0;
    }
}

private int getSecondsForPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 30;
        case END:
            return 59;
        default:
            return 0;
    }
}

private int getMinutesForPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 30;
        case END:
            return 59;
        default:
            return 0;
    }
}

private int getHoursForPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 12;
        case END:
            return 23;
        default:
            return 0;
    }
}

private int getMonthsForPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 6;
        case END:
            return 11;
        default:
            return 0;
    }
}

private int getDaysForPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 1;
        case MIDDLE:
            return 1;
        case END:
            return 31;
        default:
            return 1;
    }
}