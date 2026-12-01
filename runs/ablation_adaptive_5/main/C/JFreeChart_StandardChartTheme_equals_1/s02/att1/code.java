public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }

    StandardChartTheme that = (StandardChartTheme) obj;
    return hasSameFonts(that)
            && hasSameChartAppearance(that)
            && hasSamePlotAppearance(that)
            && hasSameAxisAppearance(that)
            && hasSameRendererAppearance(that)
            && hasSameSpecialPlotAppearance(that);
}

private boolean hasSameFonts(StandardChartTheme that) {
    return this.name.equals(that.name)
            && this.extraLargeFont.equals(that.extraLargeFont)
            && this.largeFont.equals(that.largeFont)
            && this.regularFont.equals(that.regularFont)
            && this.smallFont.equals(that.smallFont);
}

private boolean hasSameChartAppearance(StandardChartTheme that) {
    return PaintUtilities.equal(this.titlePaint, that.titlePaint)
            && PaintUtilities.equal(this.subtitlePaint, that.subtitlePaint)
            && PaintUtilities.equal(this.chartBackgroundPaint,
                    that.chartBackgroundPaint)
            && PaintUtilities.equal(this.legendBackgroundPaint,
                    that.legendBackgroundPaint)
            && PaintUtilities.equal(this.legendItemPaint,
                    that.legendItemPaint)
            && this.drawingSupplier.equals(that.drawingSupplier);
}

private boolean hasSamePlotAppearance(StandardChartTheme that) {
    return PaintUtilities.equal(this.plotBackgroundPaint,
                    that.plotBackgroundPaint)
            && PaintUtilities.equal(this.plotOutlinePaint,
                    that.plotOutlinePaint)
            && this.labelLinkStyle.equals(that.labelLinkStyle)
            && PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint)
            && PaintUtilities.equal(this.domainGridlinePaint,
                    that.domainGridlinePaint)
            && PaintUtilities.equal(this.rangeGridlinePaint,
                    that.rangeGridlinePaint)
            && PaintUtilities.equal(this.crosshairPaint, that.crosshairPaint);
}

private boolean hasSameAxisAppearance(StandardChartTheme that) {
    return this.axisOffset.equals(that.axisOffset)
            && PaintUtilities.equal(this.axisLabelPaint, that.axisLabelPaint)
            && PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)
            && PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint);
}

private boolean hasSameRendererAppearance(StandardChartTheme that) {
    return this.shadowVisible == that.shadowVisible
            && PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && this.barPainter.equals(that.barPainter)
            && this.xyBarPainter.equals(that.xyBarPainter)
            && PaintUtilities.equal(this.errorIndicatorPaint,
                    that.errorIndicatorPaint);
}

private boolean hasSameSpecialPlotAppearance(StandardChartTheme that) {
    return PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint)
            && PaintUtilities.equal(this.wallPaint, that.wallPaint)
            && PaintUtilities.equal(this.gridBandPaint, that.gridBandPaint)
            && PaintUtilities.equal(this.gridBandAlternatePaint,
                    that.gridBandAlternatePaint);
}