public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }
    StandardChartTheme that = (StandardChartTheme) obj;

    return equalsField(this.name, that.name)
            && equalsField(this.extraLargeFont, that.extraLargeFont)
            && equalsField(this.largeFont, that.largeFont)
            && equalsField(this.regularFont, that.regularFont)
            && equalsField(this.smallFont, that.smallFont)
            && PaintUtilities.equal(this.titlePaint, that.titlePaint)
            && PaintUtilities.equal(this.subtitlePaint, that.subtitlePaint)
            && PaintUtilities.equal(this.chartBackgroundPaint, that.chartBackgroundPaint)
            && PaintUtilities.equal(this.legendBackgroundPaint, that.legendBackgroundPaint)
            && PaintUtilities.equal(this.legendItemPaint, that.legendItemPaint)
            && equalsField(this.drawingSupplier, that.drawingSupplier)
            && PaintUtilities.equal(this.plotBackgroundPaint, that.plotBackgroundPaint)
            && PaintUtilities.equal(this.plotOutlinePaint, that.plotOutlinePaint)
            && equalsField(this.labelLinkStyle, that.labelLinkStyle)
            && PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint)
            && PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint)
            && PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint)
            && PaintUtilities.equal(this.crosshairPaint, that.crosshairPaint)
            && equalsField(this.axisOffset, that.axisOffset)
            && PaintUtilities.equal(this.axisLabelPaint, that.axisLabelPaint)
            && PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)
            && PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint)
            && this.shadowVisible == that.shadowVisible
            && PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && equalsField(this.barPainter, that.barPainter)
            && equalsField(this.xyBarPainter, that.xyBarPainter)
            && PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint)
            && PaintUtilities.equal(this.wallPaint, that.wallPaint)
            && PaintUtilities.equal(this.errorIndicatorPaint, that.errorIndicatorPaint)
            && PaintUtilities.equal(this.gridBandPaint, that.gridBandPaint)
            && PaintUtilities.equal(this.gridBandAlternatePaint, that.gridBandAlternatePaint);
}

private boolean equalsField(Object obj1, Object obj2) {
    return (obj1 == null && obj2 == null) || (obj1 != null && obj1.equals(obj2));
}