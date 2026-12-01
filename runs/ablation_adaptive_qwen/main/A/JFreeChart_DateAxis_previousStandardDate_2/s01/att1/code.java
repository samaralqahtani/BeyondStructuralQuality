    protected Date previousStandardDate(Date date, DateTickUnit unit) {
        Calendar calendar = Calendar.getInstance(this.timeZone, this.locale);
        calendar.setTime(date);
        int count = unit.getCount();
        int current = calendar.get(unit.getCalendarField());
        int value = count * (current / count);

        switch (unit.getUnit()) {
            case DateTickUnit.MILLISECOND:
                return handleMillisecondUnit(calendar, date, value);
            case DateTickUnit.SECOND:
                return handleSecondUnit(calendar, date, value);
            case DateTickUnit.MINUTE:
                return handleMinuteUnit(calendar, date, value);
            case DateTickUnit.HOUR:
                return handleHourUnit(calendar, date, value);
            case DateTickUnit.DAY:
                return handleDayUnit(calendar, date, value);
            case DateTickUnit.MONTH:
                return handleMonthUnit(calendar, date, value);
            case DateTickUnit.YEAR:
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
        int milliseconds = getMillisecondsForPosition();
        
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
        int seconds = getSecondsForPosition();
        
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
        int minutes = getMinutesForPosition();
        int seconds = getSecondsForHourPosition();
        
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
        int hours = getHoursForPosition();
        int minutes = getMinutesForDayPosition();
        int seconds = getSecondsForDayPosition();
        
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
        int months = getMonthsForYearPosition();
        int days = getDaysForYearPosition();
        
        calendar.clear(Calendar.MILLISECOND);
        calendar.set(value, months, days, 0, 0, 0);
        Date d3 = calendar.getTime();
        
        if (d3.getTime() >= date.getTime()) {
            calendar.set(Calendar.YEAR, value - 1);
            d3 = calendar.getTime();
        }
        return d3;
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

    private int getMinutesForPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START) {
            return 0;
        } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 30;
        } else {
            return 59;
        }
    }

    private int getSecondsForHourPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START || 
            this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 0;
        } else {
            return 59;
        }
    }

    private int getHoursForPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START) {
            return 0;
        } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 12;
        } else {
            return 23;
        }
    }

    private int getMinutesForDayPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START || 
            this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 0;
        } else {
            return 59;
        }
    }

    private int getSecondsForDayPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START || 
            this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 0;
        } else {
            return 59;
        }
    }

    private int getMonthsForYearPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START) {
            return 0;
        } else if (this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 6;
        } else {
            return 11;
        }
    }

    private int getDaysForYearPosition() {
        if (this.tickMarkPosition == DateTickMarkPosition.START || 
            this.tickMarkPosition == DateTickMarkPosition.MIDDLE) {
            return 1;
        } else {
            return 31;
        }
    }