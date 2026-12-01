protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case DateTickUnit.MILLISECOND:
            return adjustDate(calendar, value, 0, 0, 0, 0, 0, 0, date, Calendar.MILLISECOND);

        case DateTickUnit.SECOND:
            return adjustDate(calendar, value, 0, 0, 0, 0, getMillisecondsForPosition(this.tickMarkPosition), 0, date, Calendar.SECOND);

        case DateTickUnit.MINUTE:
            return adjustDate(calendar, value, 0, 0, 0, getSecondsForPosition(this.tickMarkPosition), 0, 0, date, Calendar.MINUTE);

        case DateTickUnit.HOUR:
            return adjustDate(calendar, value, 0, 0, getMinutesForPosition(this.tickMarkPosition), getSecondsForPosition(this.tickMarkPosition), 0, 0, date, Calendar.HOUR_OF_DAY);

        case DateTickUnit.DAY:
            return adjustDate(calendar, value, 0, getHoursForPosition(this.tickMarkPosition), 0, 0, 0, 0, date, Calendar.DATE);

        case DateTickUnit.MONTH:
            return adjustMonth(calendar, value, date);

        case DateTickUnit.YEAR:
            return adjustDate(calendar, value, getMonthsForPosition(this.tickMarkPosition), getDaysForPosition(this.tickMarkPosition), 0, 0, 0, 0, date, Calendar.YEAR);

        default:
            return null;
    }
}

private Date adjustDate(Calendar calendar, int value, int months, int days, int hours, int minutes, int seconds, int milliseconds, Date date, int field) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), months, days, hours, minutes, seconds);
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

private int getMillisecondsForPosition(DateTickMarkPosition position) {
    if (position == DateTickMarkPosition.START) {
        return 0;
    } else if (position == DateTickMarkPosition.MIDDLE) {
        return 500;
    } else if (position == DateTickMarkPosition.END) {
        return 999;
    }
    return 0;
}

private int getSecondsForPosition(DateTickMarkPosition position) {
    if (position == DateTickMarkPosition.START) {
        return 0;
    } else if (position == DateTickMarkPosition.MIDDLE) {
        return 30;
    } else if (position == DateTickMarkPosition.END) {
        return 59;
    }
    return 0;
}

private int getMinutesForPosition(DateTickMarkPosition position) {
    if (position == DateTickMarkPosition.START) {
        return 0;
    } else if (position == DateTickMarkPosition.MIDDLE) {
        return 30;
    } else if (position == DateTickMarkPosition.END) {
        return 59;
    }
    return 0;
}

private int getHoursForPosition(DateTickMarkPosition position) {
    if (position == DateTickMarkPosition.START) {
        return 0;
    } else if (position == DateTickMarkPosition.MIDDLE) {
        return 12;
    } else if (position == DateTickMarkPosition.END) {
        return 23;
    }
    return 0;
}

private int getMonthsForPosition(DateTickMarkPosition position) {
    if (position == DateTickMarkPosition.START) {
        return 0;
    } else if (position == DateTickMarkPosition.MIDDLE) {
        return 6;
    } else if (position == DateTickMarkPosition.END) {
        return 11;
    }
    return 0;
}

private int getDaysForPosition(DateTickMarkPosition position) {
    if (position == DateTickMarkPosition.START) {
        return 1;
    } else if (position == DateTickMarkPosition.MIDDLE) {
        return 1;
    } else if (position == DateTickMarkPosition.END) {
        return 31;
    }
    return 1;
}