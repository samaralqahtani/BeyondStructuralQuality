protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return calculateDateForMillisecond(calendar, date, value);

        case DateTickUnit.SECOND:
            return calculateDateForSecond(calendar, date, value);

        case DateTickUnit.MINUTE:
            return calculateDateForMinute(calendar, date, value);

        case DateTickUnit.HOUR:
            return calculateDateForHour(calendar, date, value);

        case DateTickUnit.DAY:
            return calculateDateForDay(calendar, date, value);

        case DateTickUnit.MONTH:
            return calculateDateForMonth(calendar, date, value);

        case DateTickUnit.YEAR:
            return calculateDateForYear(calendar, date, value);

        default:
            return null;
    }
}

private Date calculateDateForMillisecond(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.MILLISECOND, value);
    Date result = adjustIfNecessary(calendar, date, Calendar.MILLISECOND, value);
    return result;
}

private Date calculateDateForSecond(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.SECOND, value);
    calendar.set(Calendar.MILLISECOND, getMillisecondsForPosition());
    Date result = adjustIfNecessary(calendar, date, Calendar.SECOND, value);
    return result;
}

private Date calculateDateForMinute(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.MINUTE, value);
    calendar.set(Calendar.SECOND, getSecondsForPosition());
    Date result = adjustIfNecessary(calendar, date, Calendar.MINUTE, value);
    return result;
}

private Date calculateDateForHour(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.HOUR_OF_DAY, value);
    calendar.set(Calendar.MINUTE, getMinutesForPosition());
    calendar.set(Calendar.SECOND, getSecondsForPosition());
    Date result = adjustIfNecessary(calendar, date, Calendar.HOUR_OF_DAY, value);
    return result;
}

private Date calculateDateForDay(Calendar calendar, Date date, int value) {
    setCalendarFields(calendar, Calendar.DATE, value);
    calendar.set(Calendar.HOUR_OF_DAY, getHoursForPosition());
    calendar.set(Calendar.MINUTE, 0);
    calendar.set(Calendar.SECOND, 0);
    Date result = adjustIfNecessary(calendar, date, Calendar.DATE, value);
    return result;
}

private Date calculateDateForMonth(Calendar calendar, Date date, int value) {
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

private Date calculateDateForYear(Calendar calendar, Date date, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, getMonthsForPosition(), getDaysForPosition(), 0, 0, 0);
    Date result = adjustIfNecessary(calendar, date, Calendar.YEAR, value);
    return result;
}

private void setCalendarFields(Calendar calendar, int field, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(field, value);
}

private Date adjustIfNecessary(Calendar calendar, Date date, int field, int value) {
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(field, value - 1);
        result = calendar.getTime();
    }
    return result;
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
            throw new IllegalArgumentException("Invalid tick mark position");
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
            throw new IllegalArgumentException("Invalid tick mark position");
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
            throw new IllegalArgumentException("Invalid tick mark position");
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
            throw new IllegalArgumentException("Invalid tick mark position");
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
            throw new IllegalArgumentException("Invalid tick mark position");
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
            throw new IllegalArgumentException("Invalid tick mark position");
    }
}