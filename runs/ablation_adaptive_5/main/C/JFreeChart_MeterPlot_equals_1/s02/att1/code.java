public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof MeterPlot)) {
        return false;
    }

    MeterPlot that = (MeterPlot) obj;
    return super.equals(obj)
            && hasEqualDialSettings(that)
            && hasEqualValueSettings(that)
            && hasEqualTickSettings(that)
            && hasEqualDisplaySettings(that);
}

private boolean hasEqualDialSettings(MeterPlot that) {
    return ObjectUtilities.equal(this.range, that.range)
            && ObjectUtilities.equal(this.intervals, that.intervals)
            && PaintUtilities.equal(
                    this.dialOutlinePaint, that.dialOutlinePaint)
            && this.shape == that.shape
            && PaintUtilities.equal(
                    this.dialBackgroundPaint, that.dialBackgroundPaint)
            && PaintUtilities.equal(this.needlePaint, that.needlePaint);
}

private boolean hasEqualValueSettings(MeterPlot that) {
    return ObjectUtilities.equal(this.units, that.units)
            && ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint);
}

private boolean hasEqualTickSettings(MeterPlot that) {
    return PaintUtilities.equal(this.tickPaint, that.tickPaint)
            && this.tickSize == that.tickSize
            && this.tickLabelsVisible == that.tickLabelsVisible
            && ObjectUtilities.equal(
                    this.tickLabelFont, that.tickLabelFont)
            && PaintUtilities.equal(
                    this.tickLabelPaint, that.tickLabelPaint)
            && ObjectUtilities.equal(
                    this.tickLabelFormat, that.tickLabelFormat);
}

private boolean hasEqualDisplaySettings(MeterPlot that) {
    return this.drawBorder == that.drawBorder
            && this.meterAngle == that.meterAngle;
}