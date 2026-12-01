protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);

    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return previousDate(calendar, date, Calendar.MILLISECOND, value);

        case DateTickUnit.SECOND:
            calendar.set(Calendar.MILLISECOND,
                    positionValue(0, 500, 999));
            return previousDate(calendar, date, Calendar.SECOND, value);

        case DateTickUnit.MINUTE:
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.set(Calendar.SECOND,
                    positionValue(0, 30, 59));
            return previousDate(calendar, date, Calendar.MINUTE, value);

        case DateTickUnit.HOUR:
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.set(Calendar.MINUTE,
                    positionValue(0, 30, 59));
            calendar.set(Calendar.SECOND,
                    positionValue(0, 0, 59));
            return previousDate(calendar, date, Calendar.HOUR_OF_DAY, value);

        case DateTickUnit.DAY:
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.set(Calendar.HOUR_OF_DAY,
                    positionValue(0, 12, 23));
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            return previousDate(calendar, date, Calendar.DATE, value);

        case DateTickUnit.MONTH:
            return previousMonthStandardDate(calendar, date, value);

        case DateTickUnit.YEAR:
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.set(Calendar.MONTH,
                    positionValue(Calendar.JANUARY, Calendar.JULY,
                            Calendar.DECEMBER));
            calendar.set(Calendar.DATE,
                    positionValue(1, 1, 31));
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            return previousDate(calendar, date, Calendar.YEAR, value);

        default:
            return null;
    }
}

private Date previousDate(Calendar calendar, Date referenceDate,
        int field, int value) {
    calendar.set(field, value);
    Date candidate = calendar.getTime();

    if (!candidate.before(referenceDate)) {
        calendar.set(field, value - 1);
        candidate = calendar.getTime();
    }
    return candidate;
}

private Date previousMonthStandardDate(Calendar calendar, Date referenceDate,
        int monthValue) {
    int year = calendar.get(Calendar.YEAR);

    calendar.set(Calendar.MILLISECOND, 0);
    calendar.set(year, monthValue, 1, 0, 0, 0);

    Month month = new Month(calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(
            month, this.tickMarkPosition);

    if (!standardDate.before(referenceDate)) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(
                month, this.tickMarkPosition);
    }
    return standardDate;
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