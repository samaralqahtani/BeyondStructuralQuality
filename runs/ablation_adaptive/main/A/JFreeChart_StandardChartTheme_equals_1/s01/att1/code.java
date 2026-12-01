public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }
    StandardChartTheme that = (StandardChartTheme) obj;
    return isSameName(that) &&
           isSameFonts(that) &&
           isSamePaints(that) &&
           isSameSuppliers(that) &&
           isSameStyles(that) &&
           isSameVisibility(that) &&
           isSamePainters(that) &&
           isSameIndicators(that);
}

private boolean isSameName(StandardChartTheme that) {
    return this.name.equals(that.name);
}

private boolean isSameFonts(StandardChartTheme that) {
    return this.extraLargeFont.equals(that.extraLargeFont) &&
           this.largeFont.equals(that.largeFont) &&
           this.regularFont.equals(that.regularFont) &&
           this.smallFont.equals(that.smallFont);
}

private boolean isSamePaints(StandardChartTheme that) {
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

private boolean isSameSuppliers(StandardChartTheme that) {
    return this.drawingSupplier.equals(that.drawingSupplier);
}

private boolean isSameStyles(StandardChartTheme that) {
    return this.labelLinkStyle.equals(that.labelLinkStyle) &&
           this.axisOffset.equals(that.axisOffset);
}

private boolean isSameVisibility(StandardChartTheme that) {
    return this.shadowVisible == that.shadowVisible;
}

private boolean isSamePainters(StandardChartTheme that) {
    return this.barPainter.equals(that.barPainter) &&
           this.xyBarPainter.equals(that.xyBarPainter);
}

private boolean isSameIndicators(StandardChartTheme that) {
    return PaintUtilities.equal(this.errorIndicatorPaint, that.errorIndicatorPaint);
}