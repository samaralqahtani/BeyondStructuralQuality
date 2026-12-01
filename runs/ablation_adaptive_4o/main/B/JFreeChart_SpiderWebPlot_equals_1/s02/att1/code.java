@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof SpiderWebPlot) || !super.equals(obj)) {
        return false;
    }

    SpiderWebPlot that = (SpiderWebPlot) obj;

    return Double.compare(this.headPercent, that.headPercent) == 0 &&
           Double.compare(this.interiorGap, that.interiorGap) == 0 &&
           Double.compare(this.startAngle, that.startAngle) == 0 &&
           Double.compare(this.maxValue, that.maxValue) == 0 &&
           this.webFilled == that.webFilled &&
           Double.compare(this.axisLabelGap, that.axisLabelGap) == 0 &&
           ObjectUtilities.equal(this.dataExtractOrder, that.dataExtractOrder) &&
           ObjectUtilities.equal(this.direction, that.direction) &&
           PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint) &&
           ObjectUtilities.equal(this.axisLineStroke, that.axisLineStroke) &&
           ShapeUtilities.equal(this.legendItemShape, that.legendItemShape) &&
           PaintUtilities.equal(this.seriesPaint, that.seriesPaint) &&
           ObjectUtilities.equal(this.seriesPaintList, that.seriesPaintList) &&
           PaintUtilities.equal(this.baseSeriesPaint, that.baseSeriesPaint) &&
           PaintUtilities.equal(this.seriesOutlinePaint, that.seriesOutlinePaint) &&
           ObjectUtilities.equal(this.seriesOutlinePaintList, that.seriesOutlinePaintList) &&
           PaintUtilities.equal(this.baseSeriesOutlinePaint, that.baseSeriesOutlinePaint) &&
           ObjectUtilities.equal(this.seriesOutlineStroke, that.seriesOutlineStroke) &&
           ObjectUtilities.equal(this.seriesOutlineStrokeList, that.seriesOutlineStrokeList) &&
           ObjectUtilities.equal(this.baseSeriesOutlineStroke, that.baseSeriesOutlineStroke) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           PaintUtilities.equal(this.labelPaint, that.labelPaint) &&
           ObjectUtilities.equal(this.labelGenerator, that.labelGenerator) &&
           ObjectUtilities.equal(this.toolTipGenerator, that.toolTipGenerator) &&
           ObjectUtilities.equal(this.urlGenerator, that.urlGenerator);
}