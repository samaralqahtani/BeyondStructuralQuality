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
            && Double.compare(this.headPercent, that.headPercent) == 0
            && Double.compare(this.interiorGap, that.interiorGap) == 0
            && Double.compare(this.startAngle, that.startAngle) == 0
            && isEqual(this.direction, that.direction)
            && Double.compare(this.maxValue, that.maxValue) == 0
            && this.webFilled == that.webFilled
            && Double.compare(this.axisLabelGap, that.axisLabelGap) == 0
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

private boolean isEqual(Stroke a, Stroke b) {
    return a == null ? b == null : a.equals(b);
}

private boolean isEqual(Font a, Font b) {
    return a == null ? b == null : a.equals(b);
}

private boolean isEqual(PaintList a, PaintList b) {
    return a == null ? b == null : a.equals(b);
}

private boolean isEqual(StrokeList a, StrokeList b) {
    return a == null ? b == null : a.equals(b);
}