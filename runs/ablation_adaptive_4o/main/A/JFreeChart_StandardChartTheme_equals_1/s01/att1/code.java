@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }
    StandardChartTheme that = (StandardChartTheme) obj;

    return Objects.equals(this.name, that.name)
            && Objects.equals(this.extraLargeFont, that.extraLargeFont)
            && Objects.equals(this.largeFont, that.largeFont)
            && Objects.equals(this.regularFont, that.regularFont)
            && Objects.equals(this.smallFont, that.smallFont)
            && PaintUtilities.equal(this.titlePaint, that.titlePaint)
            && PaintUtilities.equal(this.subtitlePaint, that.subtitlePaint)
            && PaintUtilities.equal(this.chartBackgroundPaint, that.chartBackgroundPaint)
            && PaintUtilities.equal(this.legendBackgroundPaint, that.legendBackgroundPaint)
            && PaintUtilities.equal(this.legendItemPaint, that.legendItemPaint)
            && Objects.equals(this.drawingSupplier, that.drawingSupplier)
            && PaintUtilities.equal(this.plotBackgroundPaint, that.plotBackgroundPaint)
            && PaintUtilities.equal(this.plotOutlinePaint, that.plotOutlinePaint)
            && Objects.equals(this.labelLinkStyle, that.labelLinkStyle)
            && PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint)
            && PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint)
            && PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint)
            && PaintUtilities.equal(this.crosshairPaint, that.crosshairPaint)
            && Objects.equals(this.axisOffset, that.axisOffset)
            && PaintUtilities.equal(this.axisLabelPaint, that.axisLabelPaint)
            && PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)
            && PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint)
            && this.shadowVisible == that.shadowVisible
            && PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && Objects.equals(this.barPainter, that.barPainter)
            && Objects.equals(this.xyBarPainter, that.xyBarPainter)
            && PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint)
            && PaintUtilities.equal(this.wallPaint, that.wallPaint)
            && PaintUtilities.equal(this.errorIndicatorPaint, that.errorIndicatorPaint)
            && PaintUtilities.equal(this.gridBandPaint, that.gridBandPaint)
            && PaintUtilities.equal(this.gridBandAlternatePaint, that.gridBandAlternatePaint);
}