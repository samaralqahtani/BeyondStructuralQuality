public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot) || !super.equals(obj)) {
        return false;
    }

    ThermometerPlot that = (ThermometerPlot) obj;

    return isRangeAxisEqual(that) &&
           isAxisLocationEqual(that) &&
           isBoundsEqual(that) &&
           isPaddingEqual(that) &&
           isThermometerStrokeEqual(that) &&
           isThermometerPaintEqual(that) &&
           isUnitsEqual(that) &&
           isValueLocationEqual(that) &&
           isValueFontEqual(that) &&
           isValuePaintEqual(that) &&
           isValueFormatEqual(that) &&
           isMercuryPaintEqual(that) &&
           isShowValueLinesEqual(that) &&
           isSubrangeEqual(that) &&
           isFollowDataInSubrangesEqual(that) &&
           isSubrangeInfoEqual(that) &&
           isUseSubrangePaintEqual(that) &&
           isBulbRadiusEqual(that) &&
           isColumnRadiusEqual(that) &&
           isGapEqual(that) &&
           isSubrangePaintEqual(that);
}

private boolean isRangeAxisEqual(ThermometerPlot that) {
    return ObjectUtilities.equal(this.rangeAxis, that.rangeAxis);
}

private boolean isAxisLocationEqual(ThermometerPlot that) {
    return this.axisLocation == that.axisLocation;
}

private boolean isBoundsEqual(ThermometerPlot that) {
    return this.lowerBound == that.lowerBound && this.upperBound == that.upperBound;
}

private boolean isPaddingEqual(ThermometerPlot that) {
    return ObjectUtilities.equal(this.padding, that.padding);
}

private boolean isThermometerStrokeEqual(ThermometerPlot that) {
    return ObjectUtilities.equal(this.thermometerStroke, that.thermometerStroke);
}

private boolean isThermometerPaintEqual(ThermometerPlot that) {
    return PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint);
}

private boolean isUnitsEqual(ThermometerPlot that) {
    return this.units == that.units;
}

private boolean isValueLocationEqual(ThermometerPlot that) {
    return this.valueLocation == that.valueLocation;
}

private boolean isValueFontEqual(ThermometerPlot that) {
    return ObjectUtilities.equal(this.valueFont, that.valueFont);
}

private boolean isValuePaintEqual(ThermometerPlot that) {
    return PaintUtilities.equal(this.valuePaint, that.valuePaint);
}

private boolean isValueFormatEqual(ThermometerPlot that) {
    return ObjectUtilities.equal(this.valueFormat, that.valueFormat);
}

private boolean isMercuryPaintEqual(ThermometerPlot that) {
    return PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint);
}

private boolean isShowValueLinesEqual(ThermometerPlot that) {
    return this.showValueLines == that.showValueLines;
}

private boolean isSubrangeEqual(ThermometerPlot that) {
    return this.subrange == that.subrange;
}

private boolean isFollowDataInSubrangesEqual(ThermometerPlot that) {
    return this.followDataInSubranges == that.followDataInSubranges;
}

private boolean isSubrangeInfoEqual(ThermometerPlot that) {
    return equal(this.subrangeInfo, that.subrangeInfo);
}

private boolean isUseSubrangePaintEqual(ThermometerPlot that) {
    return this.useSubrangePaint == that.useSubrangePaint;
}

private boolean isBulbRadiusEqual(ThermometerPlot that) {
    return this.bulbRadius == that.bulbRadius;
}

private boolean isColumnRadiusEqual(ThermometerPlot that) {
    return this.columnRadius == that.columnRadius;
}

private boolean isGapEqual(ThermometerPlot that) {
    return this.gap == that.gap;
}

private boolean isSubrangePaintEqual(ThermometerPlot that) {
    for (int i = 0; i < this.subrangePaint.length; i++) {
        if (!PaintUtilities.equal(this.subrangePaint[i], that.subrangePaint[i])) {
            return false;
        }
    }
    return true;
}