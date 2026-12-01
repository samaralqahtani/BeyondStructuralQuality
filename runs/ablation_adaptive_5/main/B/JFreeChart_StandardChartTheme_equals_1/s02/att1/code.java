public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }

    StandardChartTheme that = (StandardChartTheme) obj;
    return hasSameFonts(that)
            && hasSameChartProperties(that)
            && hasSamePlotProperties(that)
            && hasSameAxisProperties(that)
            && hasSameRendererProperties(that)
            && hasSameSpecializedPlotProperties(that);
}

private boolean hasSameFonts(StandardChartTheme that) {
    return this.name.equals(that.name)
            && this.extraLargeFont.equals(that.extraLargeFont)
            && this.largeFont.equals(that.largeFont)
            && this.regularFont.equals(that.regularFont)
            && this.smallFont.equals(that.smallFont);
}

private boolean hasSameChartProperties(StandardChartTheme that) {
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

private boolean hasSamePlotProperties(StandardChartTheme that) {
    return PaintUtilities.equal(this.plotBackgroundPaint,
                    that.plotBackgroundPaint)
            && PaintUtilities.equal(this.plotOutlinePaint,
                    that.plotOutlinePaint)
            && this.labelLinkStyle.equals(that.labelLinkStyle)
            && PaintUtilities.equal(this.labelLinkPaint,
                    that.labelLinkPaint)
            && PaintUtilities.equal(this.domainGridlinePaint,
                    that.domainGridlinePaint)
            && PaintUtilities.equal(this.rangeGridlinePaint,
                    that.rangeGridlinePaint)
            && PaintUtilities.equal(this.crosshairPaint,
                    that.crosshairPaint);
}

private boolean hasSameAxisProperties(StandardChartTheme that) {
    return this.axisOffset.equals(that.axisOffset)
            && PaintUtilities.equal(this.axisLabelPaint,
                    that.axisLabelPaint)
            && PaintUtilities.equal(this.tickLabelPaint,
                    that.tickLabelPaint)
            && PaintUtilities.equal(this.itemLabelPaint,
                    that.itemLabelPaint);
}

private boolean hasSameRendererProperties(StandardChartTheme that) {
    return this.shadowVisible == that.shadowVisible
            && PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && this.barPainter.equals(that.barPainter)
            && this.xyBarPainter.equals(that.xyBarPainter);
}

private boolean hasSameSpecializedPlotProperties(StandardChartTheme that) {
    return PaintUtilities.equal(this.thermometerPaint,
                    that.thermometerPaint)
            && PaintUtilities.equal(this.wallPaint, that.wallPaint)
            && PaintUtilities.equal(this.errorIndicatorPaint,
                    that.errorIndicatorPaint)
            && PaintUtilities.equal(this.gridBandPaint,
                    that.gridBandPaint)
            && PaintUtilities.equal(this.gridBandAlternatePaint,
                    that.gridBandAlternatePaint);
}