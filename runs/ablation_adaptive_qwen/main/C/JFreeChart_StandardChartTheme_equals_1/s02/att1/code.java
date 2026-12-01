public boolean equals(Object obj)
{
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }
    StandardChartTheme that = (StandardChartTheme) obj;
    
    // Compare string and object fields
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
    if (!this.labelLinkStyle.equals(that.labelLinkStyle)) {
        return false;
    }
    if (!this.drawingSupplier.equals(that.drawingSupplier)) {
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
    if (this.shadowVisible != that.shadowVisible) {
        return false;
    }
    
    // Compare paint fields using PaintUtilities
    if (!equalsPaint(this.titlePaint, that.titlePaint)) {
        return false;
    }
    if (!equalsPaint(this.subtitlePaint, that.subtitlePaint)) {
        return false;
    }
    if (!equalsPaint(this.chartBackgroundPaint, that.chartBackgroundPaint)) {
        return false;
    }
    if (!equalsPaint(this.legendBackgroundPaint, that.legendBackgroundPaint)) {
        return false;
    }
    if (!equalsPaint(this.legendItemPaint, that.legendItemPaint)) {
        return false;
    }
    if (!equalsPaint(this.plotBackgroundPaint, that.plotBackgroundPaint)) {
        return false;
    }
    if (!equalsPaint(this.plotOutlinePaint, that.plotOutlinePaint)) {
        return false;
    }
    if (!equalsPaint(this.labelLinkPaint, that.labelLinkPaint)) {
        return false;
    }
    if (!equalsPaint(this.domainGridlinePaint, that.domainGridlinePaint)) {
        return false;
    }
    if (!equalsPaint(this.rangeGridlinePaint, that.rangeGridlinePaint)) {
        return false;
    }
    if (!equalsPaint(this.crosshairPaint, that.crosshairPaint)) {
        return false;
    }
    if (!equalsPaint(this.axisLabelPaint, that.axisLabelPaint)) {
        return false;
    }
    if (!equalsPaint(this.tickLabelPaint, that.tickLabelPaint)) {
        return false;
    }
    if (!equalsPaint(this.itemLabelPaint, that.itemLabelPaint)) {
        return false;
    }
    if (!equalsPaint(this.shadowPaint, that.shadowPaint)) {
        return false;
    }
    if (!equalsPaint(this.thermometerPaint, that.thermometerPaint)) {
        return false;
    }
    if (!equalsPaint(this.wallPaint, that.wallPaint)) {
        return false;
    }
    if (!equalsPaint(this.errorIndicatorPaint, that.errorIndicatorPaint)) {
        return false;
    }
    if (!equalsPaint(this.gridBandPaint, that.gridBandPaint)) {
        return false;
    }
    if (!equalsPaint(this.gridBandAlternatePaint, that.gridBandAlternatePaint)) {
        return false;
    }
    
    return true;
}

private boolean equalsPaint(Paint p1, Paint p2) {
    return PaintUtilities.equal(p1, p2);
}