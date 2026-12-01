public boolean equals(Object obj)
{
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }
    StandardChartTheme that = (StandardChartTheme) obj;
    
    // Check string and object fields
    if (!this.name.equals(that.name)) {
        return false;
    }
    if (!this.extraLargeFont.equals(that.extraLargeFont)) {
        return false;
    }
    if (!this.largeFont.equals(that.largeFont)) {
        return false;
    }
    if (!this.regularFont.equals(that.regularFont)) {
        return false;
    }
    if (!this.smallFont.equals(that.smallFont)) {
        return false;
    }
    if (!this.drawingSupplier.equals(that.drawingSupplier)) {
        return false;
    }
    if (!this.labelLinkStyle.equals(that.labelLinkStyle)) {
        return false;
    }
    if (!this.axisOffset.equals(that.axisOffset)) {
        return false;
    }
    if (!this.barPainter.equals(that.barPainter)) {
        return false;
    }
    if (!this.xyBarPainter.equals(that.xyBarPainter)) {
        return false;
    }
    
    // Check boolean fields
    if (this.shadowVisible != that.shadowVisible) {
        return false;
    }
    
    // Check paint fields using PaintUtilities
    return PaintUtilities.equal(this.titlePaint, that.titlePaint) &&
           PaintUtilities.equal(this.subtitlePaint, that.subtitlePaint) &&
           PaintUtilities.equal(this.chartBackgroundPaint, that.chartBackgroundPaint) &&
           PaintUtilities.equal(this.legendBackgroundPaint, that.legendBackgroundPaint) &&
           PaintUtilities.equal(this.legendItemPaint, that.legendItemPaint) &&
           PaintUtilities.equal(this.plotBackgroundPaint, that.plotBackgroundPaint) &&
           PaintUtilities.equal(this.plotOutlinePaint, that.plotOutlinePaint) &&
           PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint) &&
           PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
           PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
           PaintUtilities.equal(this.crosshairPaint, that.crosshairPaint) &&
           PaintUtilities.equal(this.axisLabelPaint, that.axisLabelPaint) &&
           PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint) &&
           PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint) &&
           PaintUtilities.equal(this.shadowPaint, that.shadowPaint) &&
           PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint) &&
           PaintUtilities.equal(this.wallPaint, that.wallPaint) &&
           PaintUtilities.equal(this.errorIndicatorPaint, that.errorIndicatorPaint) &&
           PaintUtilities.equal(this.gridBandPaint, that.gridBandPaint) &&
           PaintUtilities.equal(this.gridBandAlternatePaint, that.gridBandAlternatePaint);
}