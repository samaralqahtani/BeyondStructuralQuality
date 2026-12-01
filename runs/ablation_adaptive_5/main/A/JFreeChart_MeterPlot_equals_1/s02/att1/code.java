@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof MeterPlot) || !super.equals(obj)) {
        return false;
    }

    MeterPlot that = (MeterPlot) obj;
    return hasEqualConfiguration(that)
            && hasEqualDialAppearance(that)
            && hasEqualValueAppearance(that)
            && hasEqualTickAppearance(that);
}

private boolean hasEqualConfiguration(MeterPlot that) {
    return ObjectUtilities.equal(this.units, that.units)
            && ObjectUtilities.equal(this.range, that.range)
            && ObjectUtilities.equal(this.intervals, that.intervals)
            && this.shape == that.shape
            && this.drawBorder == that.drawBorder
            && this.meterAngle == that.meterAngle;
}

private boolean hasEqualDialAppearance(MeterPlot that) {
    return PaintUtilities.equal(
                    this.dialOutlinePaint, that.dialOutlinePaint)
            && PaintUtilities.equal(
                    this.dialBackgroundPaint, that.dialBackgroundPaint)
            && PaintUtilities.equal(this.needlePaint, that.needlePaint);
}

private boolean hasEqualValueAppearance(MeterPlot that) {
    return ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint);
}

private boolean hasEqualTickAppearance(MeterPlot that) {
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