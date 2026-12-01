public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;
    return isWeightEqual(that) &&
           isOrientationEqual(that) &&
           isDomainAxesEqual(that) &&
           isDomainAxisLocationsEqual(that) &&
           isRangeCrosshairLockedOnDataEqual(that) &&
           isDomainGridlinesVisibleEqual(that) &&
           isRangeGridlinesVisibleEqual(that) &&
           isDomainMinorGridlinesVisibleEqual(that) &&
           isRangeMinorGridlinesVisibleEqual(that) &&
           isDomainZeroBaselineVisibleEqual(that) &&
           isRangeZeroBaselineVisibleEqual(that) &&
           isDomainCrosshairVisibleEqual(that) &&
           isDomainCrosshairValueEqual(that) &&
           isDomainCrosshairLockedOnDataEqual(that) &&
           isRangeCrosshairVisibleEqual(that) &&
           isRangeCrosshairValueEqual(that) &&
           isAxisOffsetEqual(that) &&
           isRenderersEqual(that) &&
           isRangeAxesEqual(that) &&
           isRangeAxisLocationsEqual(that) &&
           isDatasetToDomainAxesMapEqual(that) &&
           isDatasetToRangeAxesMapEqual(that) &&
           isDomainGridlineStrokeEqual(that) &&
           isDomainGridlinePaintEqual(that) &&
           isRangeGridlineStrokeEqual(that) &&
           isRangeGridlinePaintEqual(that) &&
           isDomainMinorGridlineStrokeEqual(that) &&
           isDomainMinorGridlinePaintEqual(that) &&
           isRangeMinorGridlineStrokeEqual(that) &&
           isRangeMinorGridlinePaintEqual(that) &&
           isDomainZeroBaselinePaintEqual(that) &&
           isDomainZeroBaselineStrokeEqual(that) &&
           isRangeZeroBaselinePaintEqual(that) &&
           isRangeZeroBaselineStrokeEqual(that) &&
           isDomainCrosshairStrokeEqual(that) &&
           isDomainCrosshairPaintEqual(that) &&
           isRangeCrosshairStrokeEqual(that) &&
           isRangeCrosshairPaintEqual(that) &&
           isForegroundDomainMarkersEqual(that) &&
           isBackgroundDomainMarkersEqual(that) &&
           isForegroundRangeMarkersEqual(that) &&
           isBackgroundRangeMarkersEqual(that) &&
           isAnnotationsEqual(that) &&
           isDomainTickBandPaintEqual(that) &&
           isRangeTickBandPaintEqual(that) &&
           isQuadrantOriginEqual(that) &&
           isQuadrantPaintEqual(that) &&
           super.equals(obj);
}