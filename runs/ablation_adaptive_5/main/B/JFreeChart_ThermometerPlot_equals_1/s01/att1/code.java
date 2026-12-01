public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }

    ThermometerPlot that = (ThermometerPlot) obj;
    return super.equals(obj)
            && hasEqualScaleAndLayout(that)
            && hasEqualValueDisplay(that)
            && hasEqualSubrangeConfiguration(that)
            && hasEqualDimensions(that);
}

private boolean hasEqualScaleAndLayout(ThermometerPlot that) {
    return ObjectUtilities.equal(this.rangeAxis, that.rangeAxis)
            && this.axisLocation == that.axisLocation
            && this.lowerBound == that.lowerBound
            && this.upperBound == that.upperBound
            && ObjectUtilities.equal(this.padding, that.padding)
            && ObjectUtilities.equal(
                    this.thermometerStroke, that.thermometerStroke)
            && PaintUtilities.equal(
                    this.thermometerPaint, that.thermometerPaint)
            && this.units == that.units;
}

private boolean hasEqualValueDisplay(ThermometerPlot that) {
    return this.valueLocation == that.valueLocation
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
            && this.useSubrangePaint == that.useSubrangePaint
            && equalPaintArrays(this.subrangePaint, that.subrangePaint);
}

private boolean hasEqualDimensions(ThermometerPlot that) {
    return this.bulbRadius == that.bulbRadius
            && this.columnRadius == that.columnRadius
            && this.gap == that.gap;
}

private static boolean equalPaintArrays(Paint[] first, Paint[] second) {
    if (first == second) {
        return true;
    }
    if (first == null || second == null || first.length != second.length) {
        return false;
    }
    for (int i = 0; i < first.length; i++) {
        if (!PaintUtilities.equal(first[i], second[i])) {
            return false;
        }
    }
    return true;
}