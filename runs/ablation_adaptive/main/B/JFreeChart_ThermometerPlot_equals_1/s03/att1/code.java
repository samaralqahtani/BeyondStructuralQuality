public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }
    ThermometerPlot that = (ThermometerPlot) obj;
    return super.equals(obj) 
        && isRangeAxisEqual(that)
        && isAxisLocationEqual(that)
        && isBoundsEqual(that)
        && isPaddingEqual(that)
        && isThermometerStrokeEqual(that)
        && isThermometerPaintEqual(that)
        && isUnitsEqual(that)
        && isValueLocationEqual(that)
        && isValueFontEqual(that)
        && isValuePaintEqual(that)
        && isValueFormatEqual(that)
        && isMercuryPaintEqual(that)
        && isShowValueLinesEqual(that)
        && isSubrangeEqual(that)
        && isFollowDataInSubrangesEqual(that)
        && isSubrangeInfoEqual(that)
        && isUseSubrangePaintEqual(that)
        && isBulbRadiusEqual(that)
        && isColumnRadiusEqual(that)
        && isGapEqual(that)
        && isSubrangePaintEqual(that);
}

private boolean isRangeAxisEqual(ThermometerPlot that) {
    return ObjectUtilities.equal(this.rangeAxis, that.rangeAxis);
}

private boolean isAxisLocationEqual(ThermometerPlot that) {
    return this.axisLocation == that.axisLocation;
}

// Similar methods for other fields...