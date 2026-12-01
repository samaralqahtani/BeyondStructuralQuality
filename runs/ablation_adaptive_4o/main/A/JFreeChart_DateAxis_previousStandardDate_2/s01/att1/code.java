protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return adjustDate(calendar, date, value, Calendar.MILLISECOND, 0, 0, 0, 0, 0, 0);

        case DateTickUnit.SECOND:
            return adjustDate(calendar, date, value, Calendar.SECOND, 0, 0, 0, 0, 0, getMillisecondsForTickMark());

        case DateTickUnit.MINUTE:
            return adjustDate(calendar, date, value, Calendar.MINUTE, 0, 0, 0, 0, getSecondsForTickMark(), 0);

        case DateTickUnit.HOUR:
            return adjustDate(calendar, date, value, Calendar.HOUR_OF_DAY, 0, 0, 0, getMinutesForTickMark(), getSecondsForTickMark(), 0);

        case DateTickUnit.DAY:
            return adjustDate(calendar, date, value, Calendar.DATE, 0, 0, getHoursForTickMark(), 0, 0, 0);

        case DateTickUnit.MONTH:
            return adjustMonth(calendar, date, value);

        case DateTickUnit.YEAR:
            return adjustYear(calendar, date, value);

        default:
            return null;
    }
}

private Date adjustDate(Calendar calendar, Date date, int value, int field, int year, int month, int hour, int minute, int second, int millisecond) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DATE), hour, minute, second);
    calendar.set(field, value);
    calendar.set(Calendar.MILLISECOND, millisecond);

    Date adjustedDate = calendar.getTime();
    if (adjustedDate.getTime() >= date.getTime()) {
        calendar.set(field, value - 1);
        adjustedDate = calendar.getTime();
    }
    return adjustedDate;
}

private Date adjustMonth(Calendar calendar, Date date, int value) {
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

private Date adjustYear(Calendar calendar, Date date, int value) {
    int month = getMonthForTickMark();
    int day = getDayForTickMark(month);

    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, month, day, 0, 0, 0);

    Date adjustedDate = calendar.getTime();
    if (adjustedDate.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        adjustedDate = calendar.getTime();
    }
    return adjustedDate;
}

private int getMillisecondsForTickMark() {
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

private int getSecondsForTickMark() {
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

private int getMinutesForTickMark() {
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

private int getHoursForTickMark() {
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

private int getMonthForTickMark() {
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

private int getDayForTickMark(int month) {
    if (this.tickMarkPosition == DateTickMarkPosition.END && month == 11) {
        return 31;
    }
    return 1;
}