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

private boolean isEqual(Object a, Object b) {
    return a == null ? b == null : a.equals(b);
}

private boolean isEqual(double a, double b) {
    return Double.compare(a, b) == 0;
}

private boolean isEqual(boolean a, boolean b) {
    return a == b;
}