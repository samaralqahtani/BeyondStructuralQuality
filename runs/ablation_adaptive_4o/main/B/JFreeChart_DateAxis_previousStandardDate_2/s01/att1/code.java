protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);

    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    calendar.clear(Calendar.MILLISECOND);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return adjustDateForMillisecond(calendar, date, value);

        case DateTickUnit.SECOND:
            return adjustDateForSecond(calendar, date, value);

        case DateTickUnit.MINUTE:
            return adjustDateForMinute(calendar, date, value);

        case DateTickUnit.HOUR:
            return adjustDateForHour(calendar, date, value);

        case DateTickUnit.DAY:
            return adjustDateForDay(calendar, date, value);

        case DateTickUnit.MONTH:
            return adjustDateForMonth(calendar, date, value);

        case DateTickUnit.YEAR:
            return adjustDateForYear(calendar, date, value);

        default:
            return null;
    }
}

private Date adjustDateForMillisecond(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.MILLISECOND, value);
    return adjustIfExceeds(calendar, date, Calendar.MILLISECOND, value - 1);
}

private Date adjustDateForSecond(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.SECOND, value);
    calendar.set(Calendar.MILLISECOND, getMillisecondsForPosition());
    return adjustIfExceeds(calendar, date, Calendar.SECOND, value - 1);
}

private Date adjustDateForMinute(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.MINUTE, value);
    calendar.set(Calendar.SECOND, getSecondsForPosition());
    return adjustIfExceeds(calendar, date, Calendar.MINUTE, value - 1);
}

private Date adjustDateForHour(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.HOUR_OF_DAY, value);
    calendar.set(Calendar.MINUTE, getMinutesForPosition());
    calendar.set(Calendar.SECOND, getSecondsForPosition());
    return adjustIfExceeds(calendar, date, Calendar.HOUR_OF_DAY, value - 1);
}

private Date adjustDateForDay(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.DATE, value);
    calendar.set(Calendar.HOUR_OF_DAY, getHoursForPosition());
    calendar.set(Calendar.MINUTE, 0);
    calendar.set(Calendar.SECOND, 0);
    return adjustIfExceeds(calendar, date, Calendar.DATE, value - 1);
}

private Date adjustDateForMonth(Calendar calendar, Date date, int value) {
    calendar.set(Calendar.MONTH, value);
    calendar.set(Calendar.DATE, 1);
    Month month = new Month(calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(month, this.tickMarkPosition);

    if (standardDate.getTime() >= date.getTime()) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    }
    return standardDate;
}

private Date adjustDateForYear(Calendar calendar, Date date, int value) {
    calendar.set(Calendar.YEAR, value);
    calendar.set(Calendar.MONTH, getMonthsForPosition());
    calendar.set(Calendar.DATE, getDaysForPosition());
    return adjustIfExceeds(calendar, date, Calendar.YEAR, value - 1);
}

private void setCalendarFields(Calendar calendar, int field, int value) {
    int year = calendar.get(Calendar.YEAR);
    int month = calendar.get(Calendar.MONTH);
    int day = calendar.get(Calendar.DATE);
    int hour = calendar.get(Calendar.HOUR_OF_DAY);
    int minute = calendar.get(Calendar.MINUTE);
    int second = calendar.get(Calendar.SECOND);

    calendar.set(year, month, day, hour, minute, second);
    calendar.set(field, value);
}

private Date adjustIfExceeds(Calendar calendar, Date date, int field, int adjustedValue) {
    Date adjustedDate = calendar.getTime();
    if (adjustedDate.getTime() >= date.getTime()) {
        calendar.set(field, adjustedValue);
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