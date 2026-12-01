protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case (DateTickUnit.MILLISECOND):
            return calculatePreviousMillisecond(calendar, value, date);
        case (DateTickUnit.SECOND):
            return calculatePreviousSecond(calendar, value, date);
        case (DateTickUnit.MINUTE):
            return calculatePreviousMinute(calendar, value, date);
        case (DateTickUnit.HOUR):
            return calculatePreviousHour(calendar, value, date);
        case (DateTickUnit.DAY):
            return calculatePreviousDay(calendar, value, date);
        case (DateTickUnit.MONTH):
            return calculatePreviousMonth(calendar, value, date);
        case (DateTickUnit.YEAR):
            return calculatePreviousYear(calendar, value, date);
        default:
            return null;
    }
}

private Date calculatePreviousMillisecond(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE, Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.SECOND);
    calendar.set(Calendar.MILLISECOND, value);
    Date mm = calendar.getTime();
    if (mm.getTime() >= date.getTime()) {
        calendar.set(Calendar.MILLISECOND, value - 1);
        mm = calendar.getTime();
    }
    return mm;
}

private Date calculatePreviousSecond(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE, Calendar.HOUR_OF_DAY, Calendar.MINUTE);
    setMilliseconds(calendar);
    calendar.set(Calendar.SECOND, value);
    Date dd = calendar.getTime();
    if (dd.getTime() >= date.getTime()) {
        calendar.set(Calendar.SECOND, value - 1);
        dd = calendar.getTime();
    }
    return dd;
}

private Date calculatePreviousMinute(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE, Calendar.HOUR_OF_DAY);
    setSeconds(calendar);
    calendar.set(Calendar.MINUTE, value);
    Date d0 = calendar.getTime();
    if (d0.getTime() >= date.getTime()) {
        calendar.set(Calendar.MINUTE, value - 1);
        d0 = calendar.getTime();
    }
    return d0;
}

private Date calculatePreviousHour(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE);
    setMinutesAndSeconds(calendar);
    calendar.set(Calendar.HOUR_OF_DAY, value);
    Date d1 = calendar.getTime();
    if (d1.getTime() >= date.getTime()) {
        calendar.set(Calendar.HOUR_OF_DAY, value - 1);
        d1 = calendar.getTime();
    }
    return d1;
}

private Date calculatePreviousDay(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH);
    setHoursMinutesAndSeconds(calendar);
    calendar.set(Calendar.DATE, value);
    Date d2 = calendar.getTime();
    if (d2.getTime() >= date.getTime()) {
        calendar.set(Calendar.DATE, value - 1);
        d2 = calendar.getTime();
    }
    return d2;
}

private Date calculatePreviousMonth(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR);
    calendar.set(Calendar.MONTH, value);
    Month month = new Month(calendar.getTime(), this.timeZone, this.locale);
    Date standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    long millis = standardDate.getTime();
    if (millis >= date.getTime()) {
        month = (Month) month.previous();
        month.peg(Calendar.getInstance(this.timeZone));
        standardDate = calculateDateForPosition(month, this.tickMarkPosition);
    }
    return standardDate;
}

private Date calculatePreviousYear(Calendar calendar, int value, Date date) {
    setMonthsAndDays(calendar);
    calendar.set(Calendar.YEAR, value);
    Date d3 = calendar.getTime();
    if (d3.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        d3 = calendar.getTime();
    }
    return d3;
}

private void setCalendarFields(Calendar calendar, int... fields) {
    for (int field : fields) {
        calendar.set(field, calendar.get(field));
    }
}

private void setMilliseconds(Calendar calendar) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        calendar.set(Calendar.MILLISECOND, 0);
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        calendar.set(Calendar.MILLISECOND, 500);
    } else {
        calendar.set(Calendar.MILLISECOND, 999);
    }
}

private void setSeconds(Calendar calendar) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        calendar.set(Calendar.SECOND, 0);
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        calendar.set(Calendar.SECOND, 30);
    } else {
        calendar.set(Calendar.SECOND, 59);
    }
}

private void setMinutesAndSeconds(Calendar calendar) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        calendar.set(Calendar.MINUTE, 30);
        calendar.set(Calendar.SECOND, 0);
    } else {
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
    }
}

private void setHoursMinutesAndSeconds(Calendar calendar) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        calendar.set(Calendar.HOUR_OF_DAY, 12);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
    } else {
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
    }
}

private void setMonthsAndDays(Calendar calendar) {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        calendar.set(Calendar.MONTH, 0);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        calendar.set(Calendar.MONTH, 6);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
    } else {
        calendar.set(Calendar.MONTH, 11);
        calendar.set(Calendar.DAY_OF_MONTH, 31);
    }
}