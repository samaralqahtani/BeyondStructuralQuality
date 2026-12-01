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
    setCalendarFields(calendar, value, Calendar.MILLISECOND);
    Date mm = calendar.getTime();
    if (mm.getTime() >= date.getTime()) {
        calendar.set(Calendar.MILLISECOND, value - 1);
        mm = calendar.getTime();
    }
    return mm;
}

private Date calculatePreviousSecond(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, value, Calendar.SECOND);
    Date dd = calendar.getTime();
    if (dd.getTime() >= date.getTime()) {
        calendar.set(Calendar.SECOND, value - 1);
        dd = calendar.getTime();
    }
    return dd;
}

private Date calculatePreviousMinute(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, value, Calendar.MINUTE);
    Date d0 = calendar.getTime();
    if (d0.getTime() >= date.getTime()) {
        calendar.set(Calendar.MINUTE, value - 1);
        d0 = calendar.getTime();
    }
    return d0;
}

private Date calculatePreviousHour(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, value, Calendar.HOUR_OF_DAY);
    Date d1 = calendar.getTime();
    if (d1.getTime() >= date.getTime()) {
        calendar.set(Calendar.HOUR_OF_DAY, value - 1);
        d1 = calendar.getTime();
    }
    return d1;
}

private Date calculatePreviousDay(Calendar calendar, int value, Date date) {
    setCalendarFields(calendar, value, Calendar.DATE);
    Date d2 = calendar.getTime();
    if (d2.getTime() >= date.getTime()) {
        calendar.set(Calendar.DATE, value - 1);
        d2 = calendar.getTime();
    }
    return d2;
}

private Date calculatePreviousMonth(Calendar calendar, int value, Date date) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(calendar.get(Calendar.YEAR), value, 1, 0, 0, 0);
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
    setCalendarFields(calendar, value, Calendar.YEAR);
    Date d3 = calendar.getTime();
    if (d3.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        d3 = calendar.getTime();
    }
    return d3;
}

private void setCalendarFields(Calendar calendar, int value, int calendarField) {
    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int hours = calendar.get(Calendar.HOUR_OF_DAY);
    int minutes = calendar.get(Calendar.MINUTE);
    int seconds = getSecondsForPosition();
    int milliseconds = getMillisecondsForPosition();

    calendar.set(Calendar.MILLISECOND, milliseconds);
    calendar.set(years, months, days, hours, minutes, seconds);
    calendar.set(calendarField, value);
}

private int getMillisecondsForPosition() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 500;
    } else {
        return 999;
    }
}

private int getSecondsForPosition() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 30;
    } else {
        return 59;
    }
}