public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof MeterPlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }
    MeterPlot that = (MeterPlot) obj;

    return areObjectsEqual(this.units, that.units)
            && areObjectsEqual(this.range, that.range)
            && areObjectsEqual(this.intervals, that.intervals)
            && arePaintsEqual(this.dialOutlinePaint, that.dialOutlinePaint)
            && this.shape == that.shape
            && arePaintsEqual(this.dialBackgroundPaint, that.dialBackgroundPaint)
            && arePaintsEqual(this.needlePaint, that.needlePaint)
            && areObjectsEqual(this.valueFont, that.valueFont)
            && arePaintsEqual(this.valuePaint, that.valuePaint)
            && arePaintsEqual(this.tickPaint, that.tickPaint)
            && this.tickSize == that.tickSize
            && this.tickLabelsVisible == that.tickLabelsVisible
            && areObjectsEqual(this.tickLabelFont, that.tickLabelFont)
            && arePaintsEqual(this.tickLabelPaint, that.tickLabelPaint)
            && areObjectsEqual(this.tickLabelFormat, that.tickLabelFormat)
            && this.drawBorder == that.drawBorder
            && this.meterAngle == that.meterAngle;
}

private boolean areObjectsEqual(Object obj1, Object obj2) {
    return ObjectUtilities.equal(obj1, obj2);
}

private boolean arePaintsEqual(Paint paint1, Paint paint2) {
    return PaintUtilities.equal(paint1, paint2);
}