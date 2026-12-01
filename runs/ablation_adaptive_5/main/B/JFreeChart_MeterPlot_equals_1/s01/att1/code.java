public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof MeterPlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }
    return hasEqualConfiguration((MeterPlot) obj);
}

private boolean hasEqualConfiguration(MeterPlot that) {
    return hasEqualDialConfiguration(that)
            && hasEqualValueConfiguration(that)
            && hasEqualTickConfiguration(that)
            && hasEqualDisplayConfiguration(that);
}

private boolean hasEqualDialConfiguration(MeterPlot that) {
    return ObjectUtilities.equal(this.units, that.units)
            && ObjectUtilities.equal(this.range, that.range)
            && ObjectUtilities.equal(this.intervals, that.intervals)
            && PaintUtilities.equal(this.dialOutlinePaint,
                    that.dialOutlinePaint)
            && this.shape == that.shape
            && PaintUtilities.equal(this.dialBackgroundPaint,
                    that.dialBackgroundPaint)
            && PaintUtilities.equal(this.needlePaint, that.needlePaint);
}

private boolean hasEqualValueConfiguration(MeterPlot that) {
    return ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint);
}

private boolean hasEqualTickConfiguration(MeterPlot that) {
    return PaintUtilities.equal(this.tickPaint, that.tickPaint)
            && this.tickSize == that.tickSize
            && this.tickLabelsVisible == that.tickLabelsVisible
            && ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont)
            && PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)
            && ObjectUtilities.equal(this.tickLabelFormat,
                    that.tickLabelFormat);
}

private boolean hasEqualDisplayConfiguration(MeterPlot that) {
    return this.drawBorder == that.drawBorder
            && this.meterAngle == that.meterAngle;
}