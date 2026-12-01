protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return adjustDate(calendar, value, date, Calendar.MILLISECOND, 0, 0, 0, 0, 0, 0);

        case DateTickUnit.SECOND:
            return adjustDate(calendar, value, date, Calendar.SECOND, 0, 0, 0, 0, 0, getMillisecondsForPosition());

        case DateTickUnit.MINUTE:
            return adjustDate(calendar, value, date, Calendar.MINUTE, 0, 0, 0, 0, getSecondsForPosition(), 0);

        case DateTickUnit.HOUR:
            return adjustDate(calendar, value, date, Calendar.HOUR_OF_DAY, 0, 0, 0, getMinutesForPosition(), getSecondsForPosition(), 0);

        case DateTickUnit.DAY:
            return adjustDate(calendar, value, date, Calendar.DATE, 0, 0, getHoursForPosition(), 0, 0, 0);

        case DateTickUnit.MONTH:
            return adjustMonth(calendar, value, date);

        case DateTickUnit.YEAR:
            return adjustYear(calendar, value, date);

        default:
            return null;
    }
}

private Date adjustDate(Calendar calendar, int value, Date date, int field, int yearOffset, int monthOffset, int dayOffset, int hourOffset, int minuteOffset, int secondOffset) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR) + yearOffset, calendar.get(Calendar.MONTH) + monthOffset, calendar.get(Calendar.DATE) + dayOffset,
            calendar.get(Calendar.HOUR_OF_DAY) + hourOffset, calendar.get(Calendar.MINUTE) + minuteOffset, calendar.get(Calendar.SECOND) + secondOffset);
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

private Date adjustYear(Calendar calendar, int value, Date date) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, getMonthsForPosition(), getDaysForPosition(), 0, 0, 0);
    Date adjustedDate = calendar.getTime();
    if (adjustedDate.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        adjustedDate = calendar.getTime();
    }
    return adjustedDate;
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