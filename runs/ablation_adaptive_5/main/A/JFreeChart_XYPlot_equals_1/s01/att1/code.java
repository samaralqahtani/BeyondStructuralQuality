@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }

    XYPlot that = (XYPlot) obj;
    return hasSameCoreProperties(that)
            && hasSameVisibilityProperties(that)
            && hasSameCrosshairProperties(that)
            && hasSameAxesAndMappings(that)
            && hasSameGridlineStyles(that)
            && hasSameBaselineStyles(that)
            && hasSameCrosshairStyles(that)
            && hasSameMarkersAndAnnotations(that)
            && hasSameTickBandAndQuadrantStyles(that)
            && super.equals(obj);
}

private boolean hasSameCoreProperties(XYPlot that) {
    return this.weight == that.weight
            && this.orientation == that.orientation
            && this.domainAxes.equals(that.domainAxes)
            && this.domainAxisLocations.equals(that.domainAxisLocations);
}

private boolean hasSameVisibilityProperties(XYPlot that) {
    return this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && this.domainMinorGridlinesVisible
                    == that.domainMinorGridlinesVisible
            && this.rangeMinorGridlinesVisible
                    == that.rangeMinorGridlinesVisible
            && this.domainZeroBaselineVisible
                    == that.domainZeroBaselineVisible
            && this.rangeZeroBaselineVisible
                    == that.rangeZeroBaselineVisible;
}

private boolean hasSameCrosshairProperties(XYPlot that) {
    return this.rangeCrosshairLockedOnData
                    == that.rangeCrosshairLockedOnData
            && this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.domainCrosshairValue == that.domainCrosshairValue
            && this.domainCrosshairLockedOnData
                    == that.domainCrosshairLockedOnData
            && this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue;
}

private boolean hasSameAxesAndMappings(XYPlot that) {
    return ObjectUtilities.equal(this.axisOffset, that.axisOffset)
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

private boolean hasSameGridlineStyles(XYPlot that) {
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
                    that.rangeGridlinePaint)
            && ObjectUtilities.equal(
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

private boolean hasSameBaselineStyles(XYPlot that) {
    return PaintUtilities.equal(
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

private boolean hasSameCrosshairStyles(XYPlot that) {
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

private boolean hasSameMarkersAndAnnotations(XYPlot that) {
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
                    that.backgroundRangeMarkers)
            && ObjectUtilities.equal(this.annotations, that.annotations);
}

private boolean hasSameTickBandAndQuadrantStyles(XYPlot that) {
    return PaintUtilities.equal(
                    this.domainTickBandPaint,
                    that.domainTickBandPaint)
            && PaintUtilities.equal(
                    this.rangeTickBandPaint,
                    that.rangeTickBandPaint)
            && this.quadrantOrigin.equals(that.quadrantOrigin)
            && hasSameQuadrantPaints(that);
}

private boolean hasSameQuadrantPaints(XYPlot that) {
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(
                this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}