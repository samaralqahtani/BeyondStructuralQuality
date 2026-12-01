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
    // similar logic as calculateMillisecond
}

private Date calculateMinute(Calendar calendar, int value, Date date) {
    // similar logic as calculateMillisecond
}

private Date calculateHour(Calendar calendar, int value, Date date) {
    // similar logic as calculateMillisecond
}

private Date calculateDay(Calendar calendar, int value, Date date) {
    // similar logic as calculateMillisecond
}

private Date calculateMonth(Calendar calendar, int value, Date date) {
    // similar logic as calculateMillisecond
}

private Date calculateYear(Calendar calendar, int value, Date date) {
    // similar logic as calculateMillisecond
}

private void setCalendarFields(Calendar calendar, int... fields) {
    for (int field : fields) {
        calendar.set(field, calendar.get(field));
    }
}