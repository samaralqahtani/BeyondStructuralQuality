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
    if (!equalGeneralProperties(that)) {
        return false;
    }
    if (!equalDialProperties(that)) {
        return false;
    }
    if (!equalValueProperties(that)) {
        return false;
    }
    if (!equalTickProperties(that)) {
        return false;
    }
    return equalDisplayProperties(that);
}

private boolean equalGeneralProperties(MeterPlot that) {
    if (!ObjectUtilities.equal(this.units, that.units)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.range, that.range)) {
        return false;
    }
    return ObjectUtilities.equal(this.intervals, that.intervals);
}

private boolean equalDialProperties(MeterPlot that) {
    if (!PaintUtilities.equal(this.dialOutlinePaint,
            that.dialOutlinePaint)) {
        return false;
    }
    if (this.shape != that.shape) {
        return false;
    }
    if (!PaintUtilities.equal(this.dialBackgroundPaint,
            that.dialBackgroundPaint)) {
        return false;
    }
    return PaintUtilities.equal(this.needlePaint, that.needlePaint);
}

private boolean equalValueProperties(MeterPlot that) {
    if (!ObjectUtilities.equal(this.valueFont, that.valueFont)) {
        return false;
    }
    return PaintUtilities.equal(this.valuePaint, that.valuePaint);
}

private boolean equalTickProperties(MeterPlot that) {
    if (!PaintUtilities.equal(this.tickPaint, that.tickPaint)) {
        return false;
    }
    if (this.tickSize != that.tickSize) {
        return false;
    }
    if (this.tickLabelsVisible != that.tickLabelsVisible) {
        return false;
    }
    if (!ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont)) {
        return false;
    }
    if (!PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)) {
        return false;
    }
    return ObjectUtilities.equal(this.tickLabelFormat,
            that.tickLabelFormat);
}

private boolean equalDisplayProperties(MeterPlot that) {
    if (this.drawBorder != that.drawBorder) {
        return false;
    }
    return this.meterAngle == that.meterAngle;
}