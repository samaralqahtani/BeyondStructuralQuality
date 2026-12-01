protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);

    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return previousMillisecond(date, calendar, value);
        case DateTickUnit.SECOND:
            return previousSecond(date, calendar, value);
        case DateTickUnit.MINUTE:
            return previousMinute(date, calendar, value);
        case DateTickUnit.HOUR:
            return previousHour(date, calendar, value);
        case DateTickUnit.DAY:
            return previousDay(date, calendar, value);
        case DateTickUnit.MONTH:
            return previousMonth(date, calendar, value);
        case DateTickUnit.YEAR:
            return previousYear(date, calendar, value);
        default:
            return null;
    }
}

private Date previousMillisecond(Date date, Calendar calendar, int value) {
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            calendar.get(Calendar.SECOND));
    calendar.set(Calendar.MILLISECOND, value);

    return ensurePrevious(
            date, calendar, Calendar.MILLISECOND, value - 1);
}

private Date previousSecond(Date date, Calendar calendar, int value) {
    calendar.set(Calendar.MILLISECOND, positionValue(0, 500, 999));
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            value);

    return ensurePrevious(date, calendar, Calendar.SECOND, value - 1);
}

private Date previousMinute(Date date, Calendar calendar, int value) {
    int second = positionValue(0, 30, 59);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            calendar.get(Calendar.HOUR_OF_DAY),
            value,
            second);

    return ensurePrevious(date, calendar, Calendar.MINUTE, value - 1);
}

private Date previousHour(Date date, Calendar calendar, int value) {
    int minute = positionValue(0, 30, 59);
    int second = positionValue(0, 0, 59);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DATE),
            value,
            minute,
            second);

    return ensurePrevious(
            date, calendar, Calendar.HOUR_OF_DAY, value - 1);
}

private Date previousDay(Date date, Calendar calendar, int value) {
    int hour = positionValue(0, 12, 23);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            value,
            hour,
            0,
            0);

    return ensurePrevious(date, calendar, Calendar.DATE, value - 1);
}

private Date previousMonth(Date date, Calendar calendar, int value) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), value, 1, 0, 0, 0);

    Month month = new Month(
            calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(
            month, this.tickMarkPosition);

    if (standardDate.getTime() >= date.getTime()) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(
                month, this.tickMarkPosition);
    }
    return standardDate;
}

private Date previousYear(Date date, Calendar calendar, int value) {
    int month = positionValue(0, 6, 11);
    int day = positionValue(1, 1, 31);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, month, day, 0, 0, 0);

    return ensurePrevious(date, calendar, Calendar.YEAR, value - 1);
}

private Date ensurePrevious(Date date, Calendar calendar,
                            int field, int previousValue) {
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(field, previousValue);
        result = calendar.getTime();
    }
    return result;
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