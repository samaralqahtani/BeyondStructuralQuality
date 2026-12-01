protected Date previousStandardDate(Date date, DateTickUnit unit) {
    Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
    calendar.setTime(date);
    int count = unit.getCount();
    int current = calendar.get(unit.getCalendarField());
    int value = count * (current / count);

    switch (unit.getUnit()) {
        case (DateTickUnit.MILLISECOND):
            return handleMillisecondUnit(calendar, date, value);
            
        case (DateTickUnit.SECOND):
            return handleSecondUnit(calendar, date, value);
            
        case (DateTickUnit.MINUTE):
            return handleMinuteUnit(calendar, date, value);
            
        case (DateTickUnit.HOUR):
            return handleHourUnit(calendar, date, value);
            
        case (DateTickUnit.DAY):
            return handleDayUnit(calendar, date, value);
            
        case (DateTickUnit.MONTH):
            return handleMonthUnit(calendar, date, value);
            
        case (DateTickUnit.YEAR):
            return handleYearUnit(calendar, date, value);
            
        default:
            return null;
    }
}

private Date handleMillisecondUnit(Calendar calendar, Date date, int value) {
    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int hours = calendar.get(Calendar.HOUR_OF_DAY);
    int minutes = calendar.get(Calendar.MINUTE);
    int seconds = calendar.get(Calendar.SECOND);
    
    calendar.set(years, months, days, hours, minutes, seconds);
    calendar.set(Calendar.MILLISECOND, value);
    Date mm = calendar.getTime();
    
    if (mm.getTime() >= date.getTime()) {
        calendar.set(Calendar.MILLISECOND, value - 1);
        mm = calendar.getTime();
    }
    return mm;
}

private Date handleSecondUnit(Calendar calendar, Date date, int value) {
    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int hours = calendar.get(Calendar.HOUR_OF_DAY);
    int minutes = calendar.get(Calendar.MINUTE);
    int milliseconds;
    
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        milliseconds = 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        milliseconds = 500;
    } else {
        milliseconds = 999;
    }
    
    calendar.set(Calendar.MILLISECOND, milliseconds);
    calendar.set(years, months, days, hours, minutes, value);
    Date dd = calendar.getTime();
    
    if (dd.getTime() >= date.getTime()) {
        calendar.set(Calendar.SECOND, value - 1);
        dd = calendar.getTime();
    }
    return dd;
}

private Date handleMinuteUnit(Calendar calendar, Date date, int value) {
    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int hours = calendar.get(Calendar.HOUR_OF_DAY);
    int seconds;
    
    if (this.tickMarkPosition == DateTickMarkPosition.START) {
        seconds = 0;
    } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
        seconds = 30;
    } else {
        seconds = 59;
    }
    
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, days, hours, value, seconds);
    Date d0 = calendar.getTime();
    
    if (d0.getTime() >= date.getTime()) {
        calendar.set(Calendar.MINUTE, value - 1);
        d0 = calendar.getTime();
    }
    return d0;
}

private Date handleHourUnit(Calendar calendar, Date date, int value) {
    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int days = calendar.get(Calendar.DATE);
    int minutes;
    int seconds;
    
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
    
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, days, value, minutes, seconds);
    Date d1 = calendar.getTime();
    
    if (d1.getTime() >= date.getTime()) {
        calendar.set(Calendar.HOUR_OF_DAY, value - 1);
        d1 = calendar.getTime();
    }
    return d1;
}

private Date handleDayUnit(Calendar calendar, Date date, int value) {
    int years = calendar.get(Calendar.YEAR);
    int months = calendar.get(Calendar.MONTH);
    int hours;
    int minutes;
    int seconds;
    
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
    
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(years, months, value, hours, 0, 0);
    Date d2 = calendar.getTime();
    
    if (d2.getTime() >= date.getTime()) {
        calendar.set(Calendar.DATE, value - 1);
        d2 = calendar.getTime();
    }
    return d2;
}

private Date handleMonthUnit(Calendar calendar, Date date, int value) {
    int years = calendar.get(Calendar.YEAR);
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

private Date handleYearUnit(Calendar calendar, Date date, int value) {
    int months;
    int days;
    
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
    
    calendar.clear(Calendar.MILLISECOND);
    calendar.set(value, months, days, 0, 0, 0);
    Date d3 = calendar.getTime();
    
    if (d3.getTime() >= date.getTime()) {
        calendar.set(Calendar.YEAR, value - 1);
        d3 = calendar.getTime();
    }
    return d3;
}