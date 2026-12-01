public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof SpiderWebPlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }
    SpiderWebPlot that = (SpiderWebPlot) obj;
    return isDataExtractOrderEqual(that) && isHeadPercentEqual(that) && isInteriorGapEqual(that)
            && isStartAngleEqual(that) && isDirectionEqual(that) && isMaxValueEqual(that)
            && isWebFilledEqual(that) && isAxisLabelGapEqual(that) && isAxisLinePaintEqual(that)
            && isAxisLineStrokeEqual(that) && isLegendItemShapeEqual(that) && isSeriesPaintEqual(that)
            && isSeriesPaintListEqual(that) && isBaseSeriesPaintEqual(that) && isSeriesOutlinePaintEqual(that)
            && isSeriesOutlinePaintListEqual(that) && isBaseSeriesOutlinePaintEqual(that)
            && isSeriesOutlineStrokeEqual(that) && isSeriesOutlineStrokeListEqual(that)
            && isBaseSeriesOutlineStrokeEqual(that) && isLabelFontEqual(that) && isLabelPaintEqual(that)
            && isLabelGeneratorEqual(that) && isToolTipGeneratorEqual(that) && isUrlGeneratorEqual(that);
}

private boolean isDataExtractOrderEqual(SpiderWebPlot that) {
    return this.dataExtractOrder.equals(that.dataExtractOrder);
}

private boolean isHeadPercentEqual(SpiderWebPlot that) {
    return this.headPercent == that.headPercent;
}

private boolean isInteriorGapEqual(SpiderWebPlot that) {
    return this.interiorGap == that.interiorGap;
}

private boolean isStartAngleEqual(SpiderWebPlot that) {
    return this.startAngle == that.startAngle;
}

private boolean isDirectionEqual(SpiderWebPlot that) {
    return this.direction.equals(that.direction);
}

private boolean isMaxValueEqual(SpiderWebPlot that) {
    return this.maxValue == that.maxValue;
}

private boolean isWebFilledEqual(SpiderWebPlot that) {
    return this.webFilled == that.webFilled;
}

private boolean isAxisLabelGapEqual(SpiderWebPlot that) {
    return this.axisLabelGap == that.axisLabelGap;
}

private boolean isAxisLinePaintEqual(SpiderWebPlot that) {
    return PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint);
}

private boolean isAxisLineStrokeEqual(SpiderWebPlot that) {
    return this.axisLineStroke.equals(that.axisLineStroke);
}

private boolean isLegendItemShapeEqual(SpiderWebPlot that) {
    return ShapeUtilities.equal(this.legendItemShape, that.legendItemShape);
}

private boolean isSeriesPaintEqual(SpiderWebPlot that) {
    return PaintUtilities.equal(this.seriesPaint, that.seriesPaint);
}

private boolean isSeriesPaintListEqual(SpiderWebPlot that) {
    return this.seriesPaintList.equals(that.seriesPaintList);
}

private boolean isBaseSeriesPaintEqual(SpiderWebPlot that) {
    return PaintUtilities.equal(this.baseSeriesPaint, that.baseSeriesPaint);
}

private boolean isSeriesOutlinePaintEqual(SpiderWebPlot that) {
    return PaintUtilities.equal(this.seriesOutlinePaint, that.seriesOutlinePaint);
}

private boolean isSeriesOutlinePaintListEqual(SpiderWebPlot that) {
    return this.seriesOutlinePaintList.equals(that.seriesOutlinePaintList);
}

private boolean isBaseSeriesOutlinePaintEqual(SpiderWebPlot that) {
    return PaintUtilities.equal(this.baseSeriesOutlinePaint, that.baseSeriesOutlinePaint);
}

private boolean isSeriesOutlineStrokeEqual(SpiderWebPlot that) {
    return ObjectUtilities.equal(this.seriesOutlineStroke, that.seriesOutlineStroke);
}

private boolean isSeriesOutlineStrokeListEqual(SpiderWebPlot that) {
    return this.seriesOutlineStrokeList.equals(that.seriesOutlineStrokeList);
}

private boolean isBaseSeriesOutlineStrokeEqual(SpiderWebPlot that) {
    return this.baseSeriesOutlineStroke.equals(that.baseSeriesOutlineStroke);
}

private boolean isLabelFontEqual(SpiderWebPlot that) {
    return this.labelFont.equals(that.labelFont);
}

private boolean isLabelPaintEqual(SpiderWebPlot that) {
    return PaintUtilities.equal(this.labelPaint, that.labelPaint);
}

private boolean isLabelGeneratorEqual(SpiderWebPlot that) {
    return this.labelGenerator.equals(that.labelGenerator);
}

private boolean isToolTipGeneratorEqual(SpiderWebPlot that) {
    return ObjectUtilities.equal(this.toolTipGenerator, that.toolTipGenerator);
}

private boolean isUrlGeneratorEqual(SpiderWebPlot that) {
    return ObjectUtilities.equal(this.urlGenerator, that.urlGenerator);
}