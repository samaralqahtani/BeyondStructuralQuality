@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof MeterPlot) || !super.equals(obj)) {
        return false;
    }
    MeterPlot that = (MeterPlot) obj;
    return this.meterAngle == that.meterAngle
            && this.drawBorder == that.drawBorder
            && this.tickLabelsVisible == that.tickLabelsVisible
            && this.tickSize == that.tickSize
            && this.shape == that.shape
            && ObjectUtilities.equal(this.units, that.units)
            && ObjectUtilities.equal(this.range, that.range)
            && ObjectUtilities.equal(this.intervals, that.intervals)
            && ObjectUtilities.equal(this.valueFont, that.valueFont)
            && ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont)
            && ObjectUtilities.equal(this.tickLabelFormat, that.tickLabelFormat)
            && PaintUtilities.equal(this.dialOutlinePaint, that.dialOutlinePaint)
            && PaintUtilities.equal(this.dialBackgroundPaint, that.dialBackgroundPaint)
            && PaintUtilities.equal(this.needlePaint, that.needlePaint)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint)
            && PaintUtilities.equal(this.tickPaint, that.tickPaint)
            && PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint);
}