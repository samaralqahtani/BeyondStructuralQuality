public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof SpiderWebPlot) || !super.equals(obj)) {
        return false;
    }
    SpiderWebPlot that = (SpiderWebPlot) obj;
    return isDataExtractOrderEqual(that)
            && isHeadPercentEqual(that)
            && isInteriorGapEqual(that)
            && isStartAngleEqual(that)
            && isDirectionEqual(that)
            && isMaxValueEqual(that)
            && isWebFilledEqual(that)
            && isAxisLabelGapEqual(that)
            && isAxisLinePaintEqual(that)
            && isAxisLineStrokeEqual(that)
            && isLegendItemShapeEqual(that)
            && isSeriesPaintEqual(that)
            && isSeriesPaintListEqual(that)
            && isBaseSeriesPaintEqual(that)
            && isSeriesOutlinePaintEqual(that)
            && isSeriesOutlinePaintListEqual(that)
            && isBaseSeriesOutlinePaintEqual(that)
            && isSeriesOutlineStrokeEqual(that)
            && isSeriesOutlineStrokeListEqual(that)
            && isBaseSeriesOutlineStrokeEqual(that)
            && isLabelFontEqual(that)
            && isLabelPaintEqual(that)
            && isLabelGeneratorEqual(that)
            && isToolTipGeneratorEqual(that)
            && isUrlGeneratorEqual(that);
}

private boolean isDataExtractOrderEqual(SpiderWebPlot that) {
    return this.dataExtractOrder.equals(that.dataExtractOrder);
}

private boolean isHeadPercentEqual(SpiderWebPlot that) {
    return this.headPercent == that.headPercent;
}

// Similar methods for other fields...