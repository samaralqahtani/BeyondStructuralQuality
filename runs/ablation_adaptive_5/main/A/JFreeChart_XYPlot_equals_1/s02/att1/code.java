@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }

    XYPlot that = (XYPlot) obj;
    return hasEqualConfiguration(that)
            && hasEqualAxes(that)
            && hasEqualGridlines(that)
            && hasEqualBaselines(that)
            && hasEqualCrosshairs(that)
            && hasEqualMarkers(that)
            && hasEqualAnnotationsAndBands(that)
            && hasEqualQuadrants(that)
            && super.equals(obj);
}

private boolean hasEqualConfiguration(XYPlot that) {
    return this.weight == that.weight
            && this.orientation == that.orientation
            && this.rangeCrosshairLockedOnData
                    == that.rangeCrosshairLockedOnData;
}

private boolean hasEqualAxes(XYPlot that) {
    return this.domainAxes.equals(that.domainAxes)
            && this.domainAxisLocations.equals(that.domainAxisLocations)
            && ObjectUtilities.equal(this.axisOffset, that.axisOffset)
            && ObjectUtilities.equal(this.renderers, that.renderers)
            && ObjectUtilities.equal(this.rangeAxes, that.rangeAxes)
            && this.rangeAxisLocations.equals(that.rangeAxisLocations)
            && ObjectUtilities.equal(
                    this.datasetToDomainAxesMap,
                    that.datasetToDomainAxesMap)
            && ObjectUtilities.equal(
                    this.datasetToRangeAxesMap,
                    that.datasetToRangeAxesMap);
}

private boolean hasEqualGridlines(XYPlot that) {
    return hasEqualGridlineVisibility(that)
            && hasEqualMajorGridlineStyles(that)
            && hasEqualMinorGridlineStyles(that);
}

private boolean hasEqualGridlineVisibility(XYPlot that) {
    return this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && this.domainMinorGridlinesVisible
                    == that.domainMinorGridlinesVisible
            && this.rangeMinorGridlinesVisible
                    == that.rangeMinorGridlinesVisible;
}

private boolean hasEqualMajorGridlineStyles(XYPlot that) {
    return ObjectUtilities.equal(
                    this.domainGridlineStroke,
                    that.domainGridlineStroke)
            && PaintUtilities.equal(
                    this.domainGridlinePaint,
                    that.domainGridlinePaint)
            && ObjectUtilities.equal(
                    this.rangeGridlineStroke,
                    that.rangeGridlineStroke)
            && PaintUtilities.equal(
                    this.rangeGridlinePaint,
                    that.rangeGridlinePaint);
}

private boolean hasEqualMinorGridlineStyles(XYPlot that) {
    return ObjectUtilities.equal(
                    this.domainMinorGridlineStroke,
                    that.domainMinorGridlineStroke)
            && PaintUtilities.equal(
                    this.domainMinorGridlinePaint,
                    that.domainMinorGridlinePaint)
            && ObjectUtilities.equal(
                    this.rangeMinorGridlineStroke,
                    that.rangeMinorGridlineStroke)
            && PaintUtilities.equal(
                    this.rangeMinorGridlinePaint,
                    that.rangeMinorGridlinePaint);
}

private boolean hasEqualBaselines(XYPlot that) {
    return this.domainZeroBaselineVisible == that.domainZeroBaselineVisible
            && this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible
            && PaintUtilities.equal(
                    this.domainZeroBaselinePaint,
                    that.domainZeroBaselinePaint)
            && ObjectUtilities.equal(
                    this.domainZeroBaselineStroke,
                    that.domainZeroBaselineStroke)
            && PaintUtilities.equal(
                    this.rangeZeroBaselinePaint,
                    that.rangeZeroBaselinePaint)
            && ObjectUtilities.equal(
                    this.rangeZeroBaselineStroke,
                    that.rangeZeroBaselineStroke);
}

private boolean hasEqualCrosshairs(XYPlot that) {
    return hasEqualCrosshairState(that)
            && hasEqualCrosshairStyles(that);
}

private boolean hasEqualCrosshairState(XYPlot that) {
    return this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.domainCrosshairValue == that.domainCrosshairValue
            && this.domainCrosshairLockedOnData
                    == that.domainCrosshairLockedOnData
            && this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue;
}

private boolean hasEqualCrosshairStyles(XYPlot that) {
    return ObjectUtilities.equal(
                    this.domainCrosshairStroke,
                    that.domainCrosshairStroke)
            && PaintUtilities.equal(
                    this.domainCrosshairPaint,
                    that.domainCrosshairPaint)
            && ObjectUtilities.equal(
                    this.rangeCrosshairStroke,
                    that.rangeCrosshairStroke)
            && PaintUtilities.equal(
                    this.rangeCrosshairPaint,
                    that.rangeCrosshairPaint);
}

private boolean hasEqualMarkers(XYPlot that) {
    return ObjectUtilities.equal(
                    this.foregroundDomainMarkers,
                    that.foregroundDomainMarkers)
            && ObjectUtilities.equal(
                    this.backgroundDomainMarkers,
                    that.backgroundDomainMarkers)
            && ObjectUtilities.equal(
                    this.foregroundRangeMarkers,
                    that.foregroundRangeMarkers)
            && ObjectUtilities.equal(
                    this.backgroundRangeMarkers,
                    that.backgroundRangeMarkers);
}

private boolean hasEqualAnnotationsAndBands(XYPlot that) {
    return ObjectUtilities.equal(this.annotations, that.annotations)
            && PaintUtilities.equal(
                    this.domainTickBandPaint,
                    that.domainTickBandPaint)
            && PaintUtilities.equal(
                    this.rangeTickBandPaint,
                    that.rangeTickBandPaint);
}

private boolean hasEqualQuadrants(XYPlot that) {
    if (!this.quadrantOrigin.equals(that.quadrantOrigin)) {
        return false;
    }
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(
                this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}