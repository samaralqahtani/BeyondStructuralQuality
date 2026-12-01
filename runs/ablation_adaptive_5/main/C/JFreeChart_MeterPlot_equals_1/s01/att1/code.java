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

    MeterPlot that = (MeterPlot) obj;
    if (!hasEqualGeneralProperties(that)) {
        return false;
    }
    if (!hasEqualDialProperties(that)) {
        return false;
    }
    if (!hasEqualValueProperties(that)) {
        return false;
    }
    return hasEqualTickProperties(that)
            && this.drawBorder == that.drawBorder
            && this.meterAngle == that.meterAngle;
}

private boolean hasEqualGeneralProperties(MeterPlot that) {
    return ObjectUtilities.equal(this.units, that.units)
            && ObjectUtilities.equal(this.range, that.range)
            && ObjectUtilities.equal(this.intervals, that.intervals);
}

private boolean hasEqualDialProperties(MeterPlot that) {
    return PaintUtilities.equal(this.dialOutlinePaint,
            that.dialOutlinePaint)
            && this.shape == that.shape
            && PaintUtilities.equal(this.dialBackgroundPaint,
                    that.dialBackgroundPaint)
            && PaintUtilities.equal(this.needlePaint, that.needlePaint);
}

private boolean hasEqualValueProperties(MeterPlot that) {
    return ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint);
}

private boolean hasEqualTickProperties(MeterPlot that) {
    return PaintUtilities.equal(this.tickPaint, that.tickPaint)
            && this.tickSize == that.tickSize
            && this.tickLabelsVisible == that.tickLabelsVisible
            && ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont)
            && PaintUtilities.equal(this.tickLabelPaint,
                    that.tickLabelPaint)
            && ObjectUtilities.equal(this.tickLabelFormat,
                    that.tickLabelFormat);
}