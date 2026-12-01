public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;
    return isSameWeight(that)
            && isSameOrientation(that)
            && isSameDomainAxes(that)
            && isSameDomainAxisLocations(that)
            && isSameRangeCrosshairLockedOnData(that)
            && isSameDomainGridlinesVisible(that)
            && isSameRangeGridlinesVisible(that)
            && isSameDomainMinorGridlinesVisible(that)
            && isSameRangeMinorGridlinesVisible(that)
            && isSameDomainZeroBaselineVisible(that)
            && isSameRangeZeroBaselineVisible(that)
            && isSameDomainCrosshairVisible(that)
            && isSameDomainCrosshairValue(that)
            && isSameDomainCrosshairLockedOnData(that)
            && isSameRangeCrosshairVisible(that)
            && isSameRangeCrosshairValue(that)
            && isSameAxisOffset(that)
            && isSameRenderers(that)
            && isSameRangeAxes(that)
            && isSameRangeAxisLocations(that)
            && isSameDatasetToDomainAxesMap(that)
            && isSameDatasetToRangeAxesMap(that)
            && isSameDomainGridlineStroke(that)
            && isSameDomainGridlinePaint(that)
            && isSameRangeGridlineStroke(that)
            && isSameRangeGridlinePaint(that)
            && isSameDomainMinorGridlineStroke(that)
            && isSameDomainMinorGridlinePaint(that)
            && isSameRangeMinorGridlineStroke(that)
            && isSameRangeMinorGridlinePaint(that)
            && isSameDomainZeroBaselinePaint(that)
            && isSameDomainZeroBaselineStroke(that)
            && isSameRangeZeroBaselinePaint(that)
            && isSameRangeZeroBaselineStroke(that)
            && isSameDomainCrosshairStroke(that)
            && isSameDomainCrosshairPaint(that)
            && isSameRangeCrosshairStroke(that)
            && isSameRangeCrosshairPaint(that)
            && isSameForegroundDomainMarkers(that)
            && isSameBackgroundDomainMarkers(that)
            && isSameForegroundRangeMarkers(that)
            && isSameBackgroundRangeMarkers(that)
            && isSameAnnotations(that)
            && isSameDomainTickBandPaint(that)
            && isSameRangeTickBandPaint(that)
            && isSameQuadrantOrigin(that)
            && isSameQuadrantPaint(that)
            && super.equals(obj);
}

// Add methods for each comparison to improve readability
private boolean isSameWeight(XYPlot that) {
    return this.weight == that.weight;
}

// Repeat for each comparison