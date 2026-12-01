import java.util.Objects;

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
    return Objects.equals(this.dataExtractOrder, that.dataExtractOrder)
            && this.headPercent == that.headPercent
            && this.interiorGap == that.interiorGap
            && this.startAngle == that.startAngle
            && Objects.equals(this.direction, that.direction)
            && this.maxValue == that.maxValue
            && this.webFilled == that.webFilled
            && this.axisLabelGap == that.axisLabelGap
            && Objects.deepEquals(this.axisLinePaint, that.axisLinePaint)
            && Objects.equals(this.axisLineStroke, that.axisLineStroke)
            && Objects.deepEquals(this.legendItemShape, that.legendItemShape)
            && Objects.deepEquals(this.seriesPaint, that.seriesPaint)
            && Objects.equals(this.seriesPaintList, that.seriesPaintList)
            && Objects.deepEquals(this.baseSeriesPaint, that.baseSeriesPaint)
            && Objects.deepEquals(this.seriesOutlinePaint, that.seriesOutlinePaint)
            && Objects.equals(this.seriesOutlinePaintList, that.seriesOutlinePaintList)
            && Objects.deepEquals(this.baseSeriesOutlinePaint, that.baseSeriesOutlinePaint)
            && Objects.equals(this.seriesOutlineStroke, that.seriesOutlineStroke)
            && Objects.equals(this.seriesOutlineStrokeList, that.seriesOutlineStrokeList)
            && Objects.equals(this.baseSeriesOutlineStroke, that.baseSeriesOutlineStroke)
            && Objects.equals(this.labelFont, that.labelFont)
            && Objects.deepEquals(this.labelPaint, that.labelPaint)
            && Objects.equals(this.labelGenerator, that.labelGenerator)
            && Objects.equals(this.toolTipGenerator, that.toolTipGenerator)
            && Objects.equals(this.urlGenerator, that.urlGenerator);
}