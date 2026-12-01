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

    return areBasicPropertiesEqual(that) 
            && arePaintPropertiesEqual(that) 
            && areTickPropertiesEqual(that);
}

private boolean areBasicPropertiesEqual(MeterPlot that) {
    return ObjectUtilities.equal(this.units, that.units)
            && ObjectUtilities.equal(this.range, that.range)
            && ObjectUtilities.equal(this.intervals, that.intervals)
            && this.shape == that.shape
            && this.drawBorder == that.drawBorder
            && this.meterAngle == that.meterAngle;
}

private boolean arePaintPropertiesEqual(MeterPlot that) {
    return PaintUtilities.equal(this.dialOutlinePaint, that.dialOutlinePaint)
            && PaintUtilities.equal(this.dialBackgroundPaint, that.dialBackgroundPaint)
            && PaintUtilities.equal(this.needlePaint, that.needlePaint)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint)
            && PaintUtilities.equal(this.tickPaint, that.tickPaint);
}

private boolean areTickPropertiesEqual(MeterPlot that) {
    return Double.compare(this.tickSize, that.tickSize) == 0
            && this.tickLabelsVisible == that.tickLabelsVisible
            && ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont)
            && PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)
            && ObjectUtilities.equal(this.tickLabelFormat, that.tickLabelFormat);
}