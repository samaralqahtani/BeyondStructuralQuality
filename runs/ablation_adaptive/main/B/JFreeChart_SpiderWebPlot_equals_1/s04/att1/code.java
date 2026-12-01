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
            && Objects.equals(this.axisLinePaint, that.axisLinePaint)
            && Objects.equals(this.axisLineStroke, that.axisLineStroke)
            && Objects.equals(this.legendItemShape, that.legendItemShape)
            && Objects.equals(this.seriesPaint, that.seriesPaint)
            && Objects.equals(this.seriesPaintList, that.seriesPaintList)
            && Objects.equals(this.baseSeriesPaint, that.baseSeriesPaint)
            && Objects.equals(this.seriesOutlinePaint, that.seriesOutlinePaint)
            && Objects.equals(this.seriesOutlinePaintList, that.seriesOutlinePaintList)
            && Objects.equals(this.baseSeriesOutlinePaint, that.baseSeriesOutlinePaint)
            && Objects.equals(this.seriesOutlineStroke, that.seriesOutlineStroke)
            && Objects.equals(this.seriesOutlineStrokeList, that.seriesOutlineStrokeList)
            && Objects.equals(this.baseSeriesOutlineStroke, that.baseSeriesOutlineStroke)
            && Objects.equals(this.labelFont, that.labelFont)
            && Objects.equals(this.labelPaint, that.labelPaint)
            && Objects.equals(this.labelGenerator, that.labelGenerator)
            && Objects.equals(this.toolTipGenerator, that.toolTipGenerator)
            && Objects.equals(this.urlGenerator, that.urlGenerator);
}