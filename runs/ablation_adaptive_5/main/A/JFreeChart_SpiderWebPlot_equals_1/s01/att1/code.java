@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof SpiderWebPlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }

    SpiderWebPlot that = (SpiderWebPlot) obj;
    return hasSameGeometry(that)
            && hasSameAxisProperties(that)
            && hasSameSeriesPaints(that)
            && hasSameSeriesOutlinePaints(that)
            && hasSameSeriesOutlineStrokes(that)
            && hasSameLabelProperties(that);
}

private boolean hasSameGeometry(SpiderWebPlot that) {
    return this.dataExtractOrder.equals(that.dataExtractOrder)
            && this.headPercent == that.headPercent
            && this.interiorGap == that.interiorGap
            && this.startAngle == that.startAngle
            && this.direction.equals(that.direction)
            && this.maxValue == that.maxValue;
}

private boolean hasSameAxisProperties(SpiderWebPlot that) {
    return this.webFilled == that.webFilled
            && this.axisLabelGap == that.axisLabelGap
            && PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint)
            && this.axisLineStroke.equals(that.axisLineStroke)
            && ShapeUtilities.equal(this.legendItemShape, that.legendItemShape);
}

private boolean hasSameSeriesPaints(SpiderWebPlot that) {
    return PaintUtilities.equal(this.seriesPaint, that.seriesPaint)
            && this.seriesPaintList.equals(that.seriesPaintList)
            && PaintUtilities.equal(
                    this.baseSeriesPaint, that.baseSeriesPaint);
}

private boolean hasSameSeriesOutlinePaints(SpiderWebPlot that) {
    return PaintUtilities.equal(
                    this.seriesOutlinePaint, that.seriesOutlinePaint)
            && this.seriesOutlinePaintList.equals(
                    that.seriesOutlinePaintList)
            && PaintUtilities.equal(
                    this.baseSeriesOutlinePaint,
                    that.baseSeriesOutlinePaint);
}

private boolean hasSameSeriesOutlineStrokes(SpiderWebPlot that) {
    return ObjectUtilities.equal(
                    this.seriesOutlineStroke, that.seriesOutlineStroke)
            && this.seriesOutlineStrokeList.equals(
                    that.seriesOutlineStrokeList)
            && this.baseSeriesOutlineStroke.equals(
                    that.baseSeriesOutlineStroke);
}

private boolean hasSameLabelProperties(SpiderWebPlot that) {
    return this.labelFont.equals(that.labelFont)
            && PaintUtilities.equal(this.labelPaint, that.labelPaint)
            && this.labelGenerator.equals(that.labelGenerator)
            && ObjectUtilities.equal(
                    this.toolTipGenerator, that.toolTipGenerator)
            && ObjectUtilities.equal(this.urlGenerator, that.urlGenerator);
}