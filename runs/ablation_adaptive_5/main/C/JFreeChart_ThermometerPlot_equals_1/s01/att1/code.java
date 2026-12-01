public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }

    ThermometerPlot that = (ThermometerPlot) obj;
    return equalAxisSettings(that)
            && equalThermometerAppearance(that)
            && equalValueSettings(that)
            && equalSubrangeSettings(that)
            && equalDimensions(that);
}

private boolean equalAxisSettings(ThermometerPlot that) {
    return ObjectUtilities.equal(this.rangeAxis, that.rangeAxis)
            && this.axisLocation == that.axisLocation
            && this.lowerBound == that.lowerBound
            && this.upperBound == that.upperBound
            && ObjectUtilities.equal(this.padding, that.padding);
}

private boolean equalThermometerAppearance(ThermometerPlot that) {
    return ObjectUtilities.equal(
                    this.thermometerStroke, that.thermometerStroke)
            && PaintUtilities.equal(
                    this.thermometerPaint, that.thermometerPaint)
            && PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint);
}

private boolean equalValueSettings(ThermometerPlot that) {
    return this.units == that.units
            && this.valueLocation == that.valueLocation
            && ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint)
            && ObjectUtilities.equal(this.valueFormat, that.valueFormat)
            && this.showValueLines == that.showValueLines;
}

private boolean equalSubrangeSettings(ThermometerPlot that) {
    return this.subrange == that.subrange
            && this.followDataInSubranges == that.followDataInSubranges
            && equal(this.subrangeInfo, that.subrangeInfo)
            && this.useSubrangePaint == that.useSubrangePaint
            && equalPaintArrays(this.subrangePaint, that.subrangePaint);
}

private boolean equalDimensions(ThermometerPlot that) {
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