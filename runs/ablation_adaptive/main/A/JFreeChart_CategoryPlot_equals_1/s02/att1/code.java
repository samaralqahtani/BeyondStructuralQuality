public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }
    CategoryPlot that = (CategoryPlot) obj;
    return isSameOrientation(that) &&
            isSameAxisOffset(that) &&
            isSameDomainAxes(that) &&
            isSameDomainAxisLocations(that) &&
            isSameDrawSharedDomainAxis(that) &&
            isSameRangeAxes(that) &&
            isSameRangeAxisLocations(that) &&
            isSameDatasetToDomainAxesMap(that) &&
            isSameDatasetToRangeAxesMap(that) &&
            isSameRenderers(that) &&
            isSameRenderingOrder(that) &&
            isSameColumnRenderingOrder(that) &&
            isSameRowRenderingOrder(that) &&
            isSameDomainGridlinesVisible(that) &&
            isSameDomainGridlinePosition(that) &&
            isSameDomainGridlineStroke(that) &&
            isSameDomainGridlinePaint(that) &&
            isSameRangeGridlinesVisible(that) &&
            isSameRangeGridlineStroke(that) &&
            isSameRangeGridlinePaint(that) &&
            isSameAnchorValue(that) &&
            isSameRangeCrosshairVisible(that) &&
            isSameRangeCrosshairValue(that) &&
            isSameRangeCrosshairStroke(that) &&
            isSameRangeCrosshairPaint(that) &&
            isSameRangeCrosshairLockedOnData(that) &&
            isSameForegroundDomainMarkers(that) &&
            isSameBackgroundDomainMarkers(that) &&
            isSameForegroundRangeMarkers(that) &&
            isSameBackgroundRangeMarkers(that) &&
            isSameAnnotations(that) &&
            isSameWeight(that) &&
            isSameFixedDomainAxisSpace(that) &&
            isSameFixedRangeAxisSpace(that) &&
            isSameFixedLegendItems(that) &&
            isSameDomainCrosshairVisible(that) &&
            isSameCrosshairDatasetIndex(that) &&
            isSameDomainCrosshairColumnKey(that) &&
            isSameDomainCrosshairRowKey(that) &&
            isSameDomainCrosshairPaint(that) &&
            isSameDomainCrosshairStroke(that) &&
            isSameRangeMinorGridlinesVisible(that) &&
            isSameRangeMinorGridlinePaint(that) &&
            isSameRangeMinorGridlineStroke(that) &&
            isSameRangeZeroBaselineVisible(that) &&
            isSameRangeZeroBaselinePaint(that) &&
            isSameRangeZeroBaselineStroke(that) &&
            super.equals(obj);
}

private boolean isSameOrientation(CategoryPlot that) {
    return this.orientation == that.orientation;
}

// Add similar methods for all other properties