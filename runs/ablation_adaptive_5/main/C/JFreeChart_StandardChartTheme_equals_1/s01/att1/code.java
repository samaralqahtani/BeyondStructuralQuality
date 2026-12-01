public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof StandardChartTheme)) {
        return false;
    }

    StandardChartTheme that = (StandardChartTheme) obj;
    return this.shadowVisible == that.shadowVisible
            && equalObjects(that)
            && equalPaints(that);
}

private boolean equalObjects(StandardChartTheme that) {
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

    for (int i = 0; i < values.length; i++) {
        if (!values[i].equals(otherValues[i])) {
            return false;
        }
    }
    return true;
}

private boolean equalPaints(StandardChartTheme that) {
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

    for (int i = 0; i < values.length; i++) {
        if (!PaintUtilities.equal(values[i], otherValues[i])) {
            return false;
        }
    }
    return true;
}