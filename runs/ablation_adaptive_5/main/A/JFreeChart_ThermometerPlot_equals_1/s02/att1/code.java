@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }

    ThermometerPlot that = (ThermometerPlot) obj;
    return super.equals(obj)
            && hasEqualAxisConfiguration(that)
            && hasEqualValueConfiguration(that)
            && hasEqualSubrangeConfiguration(that)
            && hasEqualDimensions(that)
            && hasEqualSubrangePaints(that);
}

private boolean hasEqualAxisConfiguration(ThermometerPlot that) {
    return ObjectUtilities.equal(this.rangeAxis, that.rangeAxis)
            && this.axisLocation == that.axisLocation
            && this.lowerBound == that.lowerBound
            && this.upperBound == that.upperBound
            && ObjectUtilities.equal(this.padding, that.padding);
}

private boolean hasEqualValueConfiguration(ThermometerPlot that) {
    return ObjectUtilities.equal(
                    this.thermometerStroke, that.thermometerStroke)
            && PaintUtilities.equal(
                    this.thermometerPaint, that.thermometerPaint)
            && this.units == that.units
            && this.valueLocation == that.valueLocation
            && ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint)
            && ObjectUtilities.equal(this.valueFormat, that.valueFormat)
            && PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint)
            && this.showValueLines == that.showValueLines;
}

private boolean hasEqualSubrangeConfiguration(ThermometerPlot that) {
    return this.subrange == that.subrange
            && this.followDataInSubranges == that.followDataInSubranges
            && equal(this.subrangeInfo, that.subrangeInfo)
            && this.useSubrangePaint == that.useSubrangePaint;
}

private boolean hasEqualDimensions(ThermometerPlot that) {
    return this.bulbRadius == that.bulbRadius
            && this.columnRadius == that.columnRadius
            && this.gap == that.gap;
}

private boolean hasEqualSubrangePaints(ThermometerPlot that) {
    for (int i = 0; i < this.subrangePaint.length; i++) {
        if (!PaintUtilities.equal(
                this.subrangePaint[i], that.subrangePaint[i])) {
            return false;
        }
    }
    return true;
}