@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }

    StandardChartTheme that = (StandardChartTheme) obj;
    return hasSameProperties(that)
            && this.shadowVisible == that.shadowVisible
            && hasSamePaints(that);
}

private boolean hasSameProperties(StandardChartTheme that) {
    return equalPairs(
            this.name, that.name,
            this.extraLargeFont, that.extraLargeFont,
            this.largeFont, that.largeFont,
            this.regularFont, that.regularFont,
            this.smallFont, that.smallFont,
            this.drawingSupplier, that.drawingSupplier,
            this.labelLinkStyle, that.labelLinkStyle,
            this.axisOffset, that.axisOffset,
            this.barPainter, that.barPainter,
            this.xyBarPainter, that.xyBarPainter);
}

private boolean hasSamePaints(StandardChartTheme that) {
    return equalPaintPairs(
            this.titlePaint, that.titlePaint,
            this.subtitlePaint, that.subtitlePaint,
            this.chartBackgroundPaint, that.chartBackgroundPaint,
            this.legendBackgroundPaint, that.legendBackgroundPaint,
            this.legendItemPaint, that.legendItemPaint,
            this.plotBackgroundPaint, that.plotBackgroundPaint,
            this.plotOutlinePaint, that.plotOutlinePaint,
            this.labelLinkPaint, that.labelLinkPaint,
            this.domainGridlinePaint, that.domainGridlinePaint,
            this.rangeGridlinePaint, that.rangeGridlinePaint,
            this.crosshairPaint, that.crosshairPaint,
            this.axisLabelPaint, that.axisLabelPaint,
            this.tickLabelPaint, that.tickLabelPaint,
            this.itemLabelPaint, that.itemLabelPaint,
            this.shadowPaint, that.shadowPaint,
            this.thermometerPaint, that.thermometerPaint,
            this.wallPaint, that.wallPaint,
            this.errorIndicatorPaint, that.errorIndicatorPaint,
            this.gridBandPaint, that.gridBandPaint,
            this.gridBandAlternatePaint, that.gridBandAlternatePaint);
}

private static boolean equalPairs(Object... pairs) {
    for (int i = 0; i < pairs.length; i += 2) {
        if (!pairs[i].equals(pairs[i + 1])) {
            return false;
        }
    }
    return true;
}

private static boolean equalPaintPairs(Paint... pairs) {
    for (int i = 0; i < pairs.length; i += 2) {
        if (!PaintUtilities.equal(pairs[i], pairs[i + 1])) {
            return false;
        }
    }
    return true;
}