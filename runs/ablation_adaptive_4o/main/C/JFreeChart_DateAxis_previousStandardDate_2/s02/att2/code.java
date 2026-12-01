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
            return adjustDate(calendar, value, date, Calendar.SECOND, 0, 0, 0, 0, 0, getTickMarkOffset(Calendar.MILLISECOND));

        case DateTickUnit.MINUTE:
            return adjustDate(calendar, value, date, Calendar.MINUTE, 0, 0, 0, 0, getTickMarkOffset(Calendar.SECOND), 0);

        case DateTickUnit.HOUR:
            return adjustDate(calendar, value, date, Calendar.HOUR_OF_DAY, 0, 0, 0, getTickMarkOffset(Calendar.MINUTE), getTickMarkOffset(Calendar.SECOND), 0);

        case DateTickUnit.DAY:
            return adjustDate(calendar, value, date, Calendar.DATE, 0, 0, getTickMarkOffset(Calendar.HOUR_OF_DAY), 0, 0, 0);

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
    calendar.set(value, getTickMarkOffset(Calendar.MONTH), getTickMarkOffset(Calendar.DATE), 0, 0, 0);
    Date adjustedDate = calendar.getTime();
    if (adjustedDate.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        adjustedDate = calendar.getTime();
    }
    return adjustedDate;
}

private int getTickMarkOffset(int field) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        switch (field) {
            case Calendar.MILLISECOND:
                return 0;
            case Calendar.SECOND:
                return 0;
            case Calendar.MINUTE:
                return 0;
            case Calendar.HOUR_OF_DAY:
                return 0;
            case Calendar.MONTH:
                return 0;
            case Calendar.DATE:
                return 1;
        }
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        switch (field) {
            case Calendar.MILLISECOND:
                return 500;
            case Calendar.SECOND:
                return 30;
            case Calendar.MINUTE:
                return 30;
            case Calendar.HOUR_OF_DAY:
                return 12;
            case Calendar.MONTH:
                return 6;
            case Calendar.DATE:
                return 1;
        }
    } else if (this.tickMarkPosition == DateTickMarkPosition.END) {
        switch (field) {
            case Calendar.MILLISECOND:
                return 999;
            case Calendar.SECOND:
                return 59;
            case Calendar.MINUTE:
                return 59;
            case Calendar.HOUR_OF_DAY:
                return 23;
            case Calendar.MONTH:
                return 11;
            case Calendar.DATE:
                return 31;
        }
    }
    return 0;
}