protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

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
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(Calendar.MILLISECOND, value - 1);
        result = calendar.getTime();
    }
    return result;
}

private Date adjustDateForSecond(Calendar calendar, Date date, int value) {
    int milliseconds = getMillisecondsForTickMarkPosition();
    calendar.set(Calendar.MILLISECOND, milliseconds);
    setCalendarFields(calendar, Calendar.SECOND, value);
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(Calendar.SECOND, value - 1);
        result = calendar.getTime();
    }
    return result;
}

private Date adjustDateForMinute(Calendar calendar, Date date, int value) {
    int seconds = getSecondsForTickMarkPosition();
    calendar.clear(Calendar.MILLISECOND);
    setCalendarFields(calendar, Calendar.MINUTE, value, seconds);
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(Calendar.MINUTE, value - 1);
        result = calendar.getTime();
    }
    return result;
}

private Date adjustDateForHour(Calendar calendar, Date date, int value) {
    int[] time = getTimeForTickMarkPosition();
    calendar.clear(Calendar.MILLISECOND);
    setCalendarFields(calendar, Calendar.HOUR_OF_DAY, value, time[0], time[1]);
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(Calendar.HOUR_OF_DAY, value - 1);
        result = calendar.getTime();
    }
    return result;
}

private Date adjustDateForDay(Calendar calendar, Date date, int value) {
    int[] time = getTimeForTickMarkPosition();
    calendar.clear(Calendar.MILLISECOND);
    setCalendarFields(calendar, Calendar.DATE, value, time[0], time[1], time[2]);
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(Calendar.DATE, value - 1);
        result = calendar.getTime();
    }
    return result;
}

private Date adjustDateForMonth(Calendar calendar, Date date, int value) {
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

private Date adjustDateForYear(Calendar calendar, Date date, int value) {
    int[] yearFields = getYearFieldsForTickMarkPosition();
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, yearFields[0], yearFields[1], 0, 0, 0);
    Date result = calendar.getTime();
    if (result.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        result = calendar.getTime();
    }
    return result;
}

private void setCalendarFields(Calendar calendar, int field, int value) {
    calendar.set(Calendar.YEAR, calendar.get(Calendar.YEAR));
    calendar.set(Calendar.MONTH, calendar.get(Calendar.MONTH));
    calendar.set(Calendar.DATE, calendar.get(Calendar.DATE));
    calendar.set(Calendar.HOUR_OF_DAY, calendar.get(Calendar.HOUR_OF_DAY));
    calendar.set(Calendar.MINUTE, calendar.get(Calendar.MINUTE));
    calendar.set(Calendar.SECOND, calendar.get(Calendar.SECOND));
    calendar.set(field, value);
}

private void setCalendarFields(Calendar calendar, int field, int value, int... additionalFields) {
    setCalendarFields(calendar, field, value);
    if (additionalFields.length > 0) calendar.set(Calendar.MINUTE, additionalFields[0]);
    if (additionalFields.length > 1) calendar.set(Calendar.SECOND, additionalFields[1]);
    if (additionalFields.length > 2) calendar.set(Calendar.MILLISECOND, additionalFields[2]);
}

private int getMillisecondsForTickMarkPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 500;
        default:
            return 999;
    }
}

private int getSecondsForTickMarkPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return 0;
        case MIDDLE:
            return 30;
        default:
            return 59;
    }
}

private int[] getTimeForTickMarkPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return new int[]{0, 0, 0};
        case MIDDLE:
            return new int[]{12, 0, 0};
        default:
            return new int[]{23, 59, 59};
    }
}

private int[] getYearFieldsForTickMarkPosition() {
    switch (this.tickMarkPosition) {
        case START:
            return new int[]{0, 1};
        case MIDDLE:
            return new int[]{6, 1};
        default:
            return new int[]{11, 31};
    }
}