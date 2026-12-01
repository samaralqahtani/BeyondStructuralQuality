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
        calendar.get(Calendar.SECOND)
    );
    calendar.set(Calendar.MILLISECOND, value);
    return moveBackIfNecessary(
        date, calendar, Calendar.MILLISECOND, value
    );
}

private Date previousSecond(Date date, Calendar calendar, int value) {
    calendar.set(Calendar.MILLISECOND, positionValue(0, 500, 999));
    calendar.set(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DATE),
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        value
    );
    return moveBackIfNecessary(date, calendar, Calendar.SECOND, value);
}

private Date previousMinute(Date date, Calendar calendar, int value) {
    int seconds = positionValue(0, 30, 59);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DATE),
        calendar.get(Calendar.HOUR_OF_DAY),
        value,
        seconds
    );
    return moveBackIfNecessary(date, calendar, Calendar.MINUTE, value);
}

private Date previousHour(Date date, Calendar calendar, int value) {
    int minutes = positionValue(0, 30, 59);
    int seconds = this.tickMarkPosition == DateTickMarkPosition.END ? 59 : 0;

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DATE),
        value,
        minutes,
        seconds
    );
    return moveBackIfNecessary(
        date, calendar, Calendar.HOUR_OF_DAY, value
    );
}

private Date previousDay(Date date, Calendar calendar, int value) {
    int hours = positionValue(0, 12, 23);

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        value,
        hours,
        0,
        0
    );
    return moveBackIfNecessary(date, calendar, Calendar.DATE, value);
}

private Date previousMonth(Date date, Calendar calendar, int value) {
    int year = calendar.get(Calendar.YEAR);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(year, value, 1, 0, 0, 0);

    Month month = new Month(
        calendar.getTime(), this.timeZone, this.locale
    );
    Date standardDate = calculateDateForPosition(
        month, this.tickMarkPosition
    );

    if (standardDate.getTime() >= date.getTime()) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(
            month, this.tickMarkPosition
        );
    }
    return standardDate;
}

private Date previousYear(Date date, Calendar calendar, int value) {
    int month;
    int day;

    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        month = Calendar.JANUARY;
        day = 1;
    }
    else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        month = Calendar.JULY;
        day = 1;
    }
    else {
        month = Calendar.DECEMBER;
        day = 31;
    }

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, month, day, 0, 0, 0);
    return moveBackIfNecessary(date, calendar, Calendar.YEAR, value);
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

private Date moveBackIfNecessary(Date date, Calendar calendar,
                                 int field, int value) {
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(field, value - 1);
        result = calendar.getTime();
    }
    return result;
}