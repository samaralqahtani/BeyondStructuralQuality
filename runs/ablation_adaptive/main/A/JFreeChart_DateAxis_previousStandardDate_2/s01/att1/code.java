protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int hours = calendar.get(Calendar.HOUR_OF_DAY);
    int minutes = calendar.get(Calendar.MINUTE);
    int seconds = calendar.get(Calendar.SECOND);
    int milliseconds = calendar.get(Calendar.MILLISECOND);

    switch (unit.getUnit()) {
        case (DateTickUnit.MILLISECOND):
            return calculateMillisecond(calendar, years, months, days, hours, minutes, seconds, value, date);
        case (DateTickUnit.SECOND):
            return calculateSecond(calendar, years, months, days, hours, minutes, value, date);
        case (DateTickUnit.MINUTE):
            return calculateMinute(calendar, years, months, days, hours, value, date);
        case (DateTickUnit.HOUR):
            return calculateHour(calendar, years, months, days, value, date);
        case (DateTickUnit.DAY):
            return calculateDay(calendar, years, months, value, date);
        case (DateTickUnit.MONTH):
            return calculateMonth(calendar, years, value, date);
        case (DateTickUnit.YEAR):
            return calculateYear(calendar, value, date);
        default:
            return null;
    }
}

private Date calculateMillisecond(Calendar calendar, int years, int months, int days, int hours, int minutes, int seconds, int value, Date date) {
    calendar.set(years, months, days, hours, minutes, seconds);
    calendar.set(Calendar.MILLISECOND, value);
    Date mm = calendar.getTime();
    if (mm.getTime() >= date.getTime()) {
        calendar.set(Calendar.MILLISECOND, value - 1);
        mm = calendar.getTime();
    }
    return mm;
}

private Date calculateSecond(Calendar calendar, int years, int months, int days, int hours, int minutes, int value, Date date) {
    int milliseconds = getMilliseconds();
    calendar.set(Calendar.MILLISECOND, milliseconds);
    calendar.set(years, months, days, hours, minutes, value);
    Date dd = calendar.getTime();
    if (dd.getTime() >= date.getTime()) {
        calendar.set(Calendar.SECOND, value - 1);
        dd = calendar.getTime();
    }
    return dd;
}

private Date calculateMinute(Calendar calendar, int years, int months, int days, int hours, int value, Date date) {
    int seconds = getSeconds();
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, days, hours, value, seconds);
    Date d0 = calendar.getTime();
    if (d0.getTime() >= date.getTime()) {
        calendar.set(Calendar.MINUTE, value - 1);
        d0 = calendar.getTime();
    }
    return d0;
}

private Date calculateHour(Calendar calendar, int years, int months, int days, int value, Date date) {
    int[] time = getMinutesAndSeconds();
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, days, value, time[0], time[1]);
    Date d1 = calendar.getTime();
    if (d1.getTime() >= date.getTime()) {
        calendar.set(Calendar.HOUR_OF_DAY, value - 1);
        d1 = calendar.getTime();
    }
    return d1;
}

private Date calculateDay(Calendar calendar, int years, int months, int value, Date date) {
    int[] time = getHoursMinutesAndSeconds();
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, value, time[0], time[1], time[2]);
    Date d2 = calendar.getTime();
    if (d2.getTime() >= date.getTime()) {
        calendar.set(Calendar.DATE, value - 1);
        d2 = calendar.getTime();
    }
    return d2;
}

private Date calculateMonth(Calendar calendar, int years, int value, Date date) {
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, value, 1, 0, 0, 0);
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
    int[] time = getMonthsAndDays();
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, time[0], time[1], 0, 0, 0);
    Date d3 = calendar.getTime();
    if (d3.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        d3 = calendar.getTime();
    }
    return d3;
}

private int getMilliseconds() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 500;
    } else {
        return 999;
    }
}

private int getSeconds() {
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        return 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        return 30;
    } else {
        return 59;
    }
}

private int[] getMinutesAndSeconds() {
    int minutes, seconds;
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        minutes = 0;
        seconds = 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        minutes = 30;
        seconds = 0;
    } else {
        minutes = 59;
        seconds = 59;
    }
    return new int[]{minutes, seconds};
}

private int[] getHoursMinutesAndSeconds() {
    int hours, minutes, seconds;
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        hours = 0;
        minutes = 0;
        seconds = 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        hours = 12;
        minutes = 0;
        seconds = 0;
    } else {
        hours = 23;
        minutes = 59;
        seconds = 59;
    }
    return new int[]{hours, minutes, seconds};
}

private int[] getMonthsAndDays() {
    int months, days;
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        months = 0;
        days = 1;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        months = 6;
        days = 1;
    } else {
        months = 11;
        days = 31;
    }
    return new int[]{months, days};
}