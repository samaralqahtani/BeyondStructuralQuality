@Override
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

    return isEqual(this.dataExtractOrder, that.dataExtractOrder)
            && isEqual(this.headPercent, that.headPercent)
            && isEqual(this.interiorGap, that.interiorGap)
            && isEqual(this.startAngle, that.startAngle)
            && isEqual(this.direction, that.direction)
            && isEqual(this.maxValue, that.maxValue)
            && isEqual(this.webFilled, that.webFilled)
            && isEqual(this.axisLabelGap, that.axisLabelGap)
            && PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint)
            && isEqual(this.axisLineStroke, that.axisLineStroke)
            && ShapeUtilities.equal(this.legendItemShape, that.legendItemShape)
            && PaintUtilities.equal(this.seriesPaint, that.seriesPaint)
            && isEqual(this.seriesPaintList, that.seriesPaintList)
            && PaintUtilities.equal(this.baseSeriesPaint, that.baseSeriesPaint)
            && PaintUtilities.equal(this.seriesOutlinePaint, that.seriesOutlinePaint)
            && isEqual(this.seriesOutlinePaintList, that.seriesOutlinePaintList)
            && PaintUtilities.equal(this.baseSeriesOutlinePaint, that.baseSeriesOutlinePaint)
            && ObjectUtilities.equal(this.seriesOutlineStroke, that.seriesOutlineStroke)
            && isEqual(this.seriesOutlineStrokeList, that.seriesOutlineStrokeList)
            && isEqual(this.baseSeriesOutlineStroke, that.baseSeriesOutlineStroke)
            && isEqual(this.labelFont, that.labelFont)
            && PaintUtilities.equal(this.labelPaint, that.labelPaint)
            && isEqual(this.labelGenerator, that.labelGenerator)
            && ObjectUtilities.equal(this.toolTipGenerator, that.toolTipGenerator)
            && ObjectUtilities.equal(this.urlGenerator, that.urlGenerator);
}

private boolean isEqual(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}

private boolean isEqual(double value1, double value2) {
    return Double.compare(value1, value2) == 0;
}

private boolean isEqual(boolean value1, boolean value2) {
    return value1 == value2;
}