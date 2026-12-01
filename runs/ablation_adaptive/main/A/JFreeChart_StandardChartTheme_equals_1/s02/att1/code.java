public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }
    StandardChartTheme that = (StandardChartTheme) obj;
    return isSameName(that) &&
            isSameFont(that) &&
            isSamePaint(that) &&
            isSameSupplierAndStyle(that) &&
            isSameVisibilityAndPainter(that) &&
            isSamePaintForOthers(that);
}

private boolean isSameName(StandardChartTheme that) {
    return this.name.equals(that.name);
}

private boolean isSameFont(StandardChartTheme that) {
    return this.extraLargeFont.equals(that.extraLargeFont) &&
            this.largeFont.equals(that.largeFont) &&
            this.regularFont.equals(that.regularFont) &&
            this.smallFont.equals(that.smallFont);
}

private boolean isSamePaint(StandardChartTheme that) {
    return PaintUtilities.equal(this.titlePaint, that.titlePaint) &&
            PaintUtilities.equal(this.subtitlePaint, that.subtitlePaint) &&
            PaintUtilities.equal(this.chartBackgroundPaint, that.chartBackgroundPaint) &&
            PaintUtilities.equal(this.legendBackgroundPaint, that.legendBackgroundPaint) &&
            PaintUtilities.equal(this.legendItemPaint, that.legendItemPaint);
}

private boolean isSameSupplierAndStyle(StandardChartTheme that) {
    return this.drawingSupplier.equals(that.drawingSupplier) &&
            PaintUtilities.equal(this.plotBackgroundPaint, that.plotBackgroundPaint) &&
            PaintUtilities.equal(this.plotOutlinePaint, that.plotOutlinePaint) &&
            this.labelLinkStyle.equals(that.labelLinkStyle) &&
            PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint);
}

private boolean isSameVisibilityAndPainter(StandardChartTheme that) {
    return this.shadowVisible == that.shadowVisible &&
            PaintUtilities.equal(this.shadowPaint, that.shadowPaint) &&
            this.barPainter.equals(that.barPainter) &&
            this.xyBarPainter.equals(that.xyBarPainter);
}

private boolean isSamePaintForOthers(StandardChartTheme that) {
    return PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
            PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
            PaintUtilities.equal(this.crosshairPaint, that.crosshairPaint) &&
            this.axisOffset.equals(that.axisOffset) &&
            PaintUtilities.equal(this.axisLabelPaint, that.axisLabelPaint) &&
            PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint) &&
            PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint) &&
            PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint) &&
            PaintUtilities.equal(this.wallPaint, that.wallPaint) &&
            PaintUtilities.equal(this.errorIndicatorPaint, that.errorIndicatorPaint) &&
            PaintUtilities.equal(this.gridBandPaint, that.gridBandPaint) &&
            PaintUtilities.equal(this.gridBandAlternatePaint, that.gridBandAlternatePaint);
}