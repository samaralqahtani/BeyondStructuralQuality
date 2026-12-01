protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);

    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return previousMillisecond(calendar, date, value);
        case DateTickUnit.SECOND:
            return previousSecond(calendar, date, value);
        case DateTickUnit.MINUTE:
            return previousMinute(calendar, date, value);
        case DateTickUnit.HOUR:
            return previousHour(calendar, date, value);
        case DateTickUnit.DAY:
            return previousDay(calendar, date, value);
        case DateTickUnit.MONTH:
            return previousMonth(calendar, date, value);
        case DateTickUnit.YEAR:
            return previousYear(calendar, date, value);
        default:
            return null;
    }
}

private Date previousMillisecond(Calendar calendar, Date date, int value) {
    calendar.set(Calendar.MILLISECOND, value);
    return moveBackIfNecessary(
            calendar, date, Calendar.MILLISECOND, value);
}

private Date previousSecond(Calendar calendar, Date date, int value) {
    int milliseconds = positionValue(0, 500, 999);

    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            value);
    calendar.set(Calendar.MILLISECOND, milliseconds);

    return moveBackIfNecessary(calendar, date, Calendar.SECOND, value);
}

private Date previousMinute(Calendar calendar, Date date, int value) {
    int seconds = positionValue(0, 30, 59);

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            calendar.get(Calendar.HOUR_OF_DAY),
            value,
            seconds);

    return moveBackIfNecessary(calendar, date, Calendar.MINUTE, value);
}

private Date previousHour(Calendar calendar, Date date, int value) {
    int minutes = positionValue(0, 30, 59);
    int seconds = positionValue(0, 0, 59);

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            value,
            minutes,
            seconds);

    return moveBackIfNecessary(
            calendar, date, Calendar.HOUR_OF_DAY, value);
}

private Date previousDay(Calendar calendar, Date date, int value) {
    int hours = positionValue(0, 12, 23);

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            value,
            hours,
            0,
            0);

    return moveBackIfNecessary(calendar, date, Calendar.DATE, value);
}

private Date previousMonth(Calendar calendar, Date date, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), value, 1, 0, 0, 0);

    Month month = new Month(
            calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(
            month, this.tickMarkPosition);

    if (!standardDate.before(date)) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(
                month, this.tickMarkPosition);
    }

    return standardDate;
}

private Date previousYear(Calendar calendar, Date date, int value) {
    int month = positionValue(0, 6, 11);
    int day = positionValue(1, 1, 31);

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, month, day, 0, 0, 0);

    return moveBackIfNecessary(calendar, date, Calendar.YEAR, value);
}

private Date moveBackIfNecessary(Calendar calendar, Date date,
                                 int calendarField, int value) {
    Date candidate = calendar.getTime();
    if (!candidate.before(date)) {
        calendar.set(calendarField, value - 1);
        candidate = calendar.getTime();
    }
    return candidate;
}

private int positionValue(int start, int middle, int end) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return start;
    }
    if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return middle;
    }
    return end;
}