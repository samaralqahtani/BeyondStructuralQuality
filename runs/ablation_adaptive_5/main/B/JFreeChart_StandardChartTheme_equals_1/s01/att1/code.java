public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }

    StandardChartTheme that = (StandardChartTheme) obj;
    return equalObjectProperties(that)
            && equalPaintProperties(that)
            && this.shadowVisible == that.shadowVisible;
}

private boolean equalObjectProperties(StandardChartTheme that) {
    Object[] values = {
        this.name,
        this.extraLargeFont,
        this.largeFont,
        this.regularFont,
        this.smallFont,
        this.drawingSupplier,
        this.labelLinkStyle,
        this.axisOffset,
        this.barPainter,
        this.xyBarPainter
    };
    Object[] otherValues = {
        that.name,
        that.extraLargeFont,
        that.largeFont,
        that.regularFont,
        that.smallFont,
        that.drawingSupplier,
        that.labelLinkStyle,
        that.axisOffset,
        that.barPainter,
        that.xyBarPainter
    };
    return equalObjects(values, otherValues);
}

private boolean equalPaintProperties(StandardChartTheme that) {
    Paint[] values = {
        this.titlePaint,
        this.subtitlePaint,
        this.chartBackgroundPaint,
        this.legendBackgroundPaint,
        this.legendItemPaint,
        this.plotBackgroundPaint,
        this.plotOutlinePaint,
        this.labelLinkPaint,
        this.domainGridlinePaint,
        this.rangeGridlinePaint,
        this.crosshairPaint,
        this.axisLabelPaint,
        this.tickLabelPaint,
        this.itemLabelPaint,
        this.shadowPaint,
        this.thermometerPaint,
        this.wallPaint,
        this.errorIndicatorPaint,
        this.gridBandPaint,
        this.gridBandAlternatePaint
    };
    Paint[] otherValues = {
        that.titlePaint,
        that.subtitlePaint,
        that.chartBackgroundPaint,
        that.legendBackgroundPaint,
        that.legendItemPaint,
        that.plotBackgroundPaint,
        that.plotOutlinePaint,
        that.labelLinkPaint,
        that.domainGridlinePaint,
        that.rangeGridlinePaint,
        that.crosshairPaint,
        that.axisLabelPaint,
        that.tickLabelPaint,
        that.itemLabelPaint,
        that.shadowPaint,
        that.thermometerPaint,
        that.wallPaint,
        that.errorIndicatorPaint,
        that.gridBandPaint,
        that.gridBandAlternatePaint
    };
    return equalPaints(values, otherValues);
}

private static boolean equalObjects(Object[] values, Object[] otherValues) {
    for (int i = 0; i < values.length; i++) {
        if (!values[i].equals(otherValues[i])) {
            return false;
        }
    }
    return true;
}

private static boolean equalPaints(Paint[] values, Paint[] otherValues) {
    for (int i = 0; i < values.length; i++) {
        if (!PaintUtilities.equal(values[i], otherValues[i])) {
            return false;
        }
    }
    return true;
}