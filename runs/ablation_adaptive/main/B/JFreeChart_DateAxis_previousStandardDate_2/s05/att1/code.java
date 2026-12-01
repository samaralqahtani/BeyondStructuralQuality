protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case (DateTickUnit.MILLISECOND):
            return calculateMillisecond(calendar, value, date);
        case (DateTickUnit.SECOND):
            return calculateSecond(calendar, value, date);
        case (DateTickUnit.MINUTE):
            return calculateMinute(calendar, value, date);
        case (DateTickUnit.HOUR):
            return calculateHour(calendar, value, date);
        case (DateTickUnit.DAY):
            return calculateDay(calendar, value, date);
        case (DateTickUnit.MONTH):
            return calculateMonth(calendar, value, date);
        case (DateTickUnit.YEAR):
            return calculateYear(calendar, value, date);
        default:
            return null;
    }
}

private Date calculateMillisecond(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE, Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.SECOND);
    calendar.set(Calendar.MILLISECOND, value);
    Date mm = calendar.getTime();
    if (mm.getTime() >= date.getTime()) {
        calendar.set(Calendar.MILLISECOND, value - 1);
        mm = calendar.getTime();
    }
    return mm;
}

private Date calculateSecond(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE, Calendar.HOUR_OF_DAY, Calendar.MINUTE);
    calendar.set(Calendar.MILLISECOND, getMillisecond());
    calendar.set(Calendar.SECOND, value);
    Date dd = calendar.getTime();
    if (dd.getTime() >= date.getTime()) {
        calendar.set(Calendar.SECOND, value - 1);
        dd = calendar.getTime();
    }
    return dd;
}

private Date calculateMinute(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE, Calendar.HOUR_OF_DAY);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(Calendar.SECOND, getSecond());
    calendar.set(Calendar.MINUTE, value);
    Date d0 = calendar.getTime();
    if (d0.getTime() >= date.getTime()) {
        calendar.set(Calendar.MINUTE, value - 1);
        d0 = calendar.getTime();
    }
    return d0;
}

private Date calculateHour(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH, Calendar.DATE);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(Calendar.MINUTE, getMinute());
    calendar.set(Calendar.SECOND, getSecond());
    calendar.set(Calendar.HOUR_OF_DAY, value);
    Date d1 = calendar.getTime();
    if (d1.getTime() >= date.getTime()) {
        calendar.set(Calendar.HOUR_OF_DAY, value - 1);
        d1 = calendar.getTime();
    }
    return d1;
}

private Date calculateDay(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR, Calendar.MONTH);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(Calendar.HOUR_OF_DAY, getHour());
    calendar.set(Calendar.MINUTE, getMinute());
    calendar.set(Calendar.SECOND, getSecond());
    calendar.set(Calendar.DATE, value);
    Date d2 = calendar.getTime();
    if (d2.getTime() >= date.getTime()) {
        calendar.set(Calendar.DATE, value - 1);
        d2 = calendar.getTime();
    }
    return d2;
}

private Date calculateMonth(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, Calendar.YEAR);
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(Calendar.MONTH, value);
    calendar.set(Calendar.DATE, 1);
    calendar.set(Calendar.HOUR_OF_DAY, 0);
    calendar.set(Calendar.MINUTE, 0);
    calendar.set(Calendar.SECOND, 0);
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

private Date calculateYear(Calendar calendar, int value, Date date) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(Calendar.YEAR, value);
    calendar.set(Calendar.MONTH, getMonth());
    calendar.set(Calendar.DATE, getDay());
    calendar.set(Calendar.HOUR_OF_DAY, 0);
    calendar.set(Calendar.MINUTE, 0);
    calendar.set(Calendar.SECOND, 0);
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

private int getMillisecond() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 500;
    } else {
        return 999;
    }
}

private int getSecond() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 30;
    } else {
        return 59;
    }
}

private int getMinute() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 30;
    } else {
        return 59;
    }
}

private int getHour() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 12;
    } else {
        return 23;
    }
}

private int getDay() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 1;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 1;
    } else {
        return 31;
    }
}

private int getMonth() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 6;
    } else {
        return 11;
    }
}