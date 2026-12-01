private boolean areEqual(Object obj1, Object obj2) {
    if (obj1 instanceof Paint) {
        return PaintUtilities.equal((Paint) obj1, (Paint) obj2);
    } else {
        return ObjectUtilities.equal(obj1, obj2);
    }
}

public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;
    if (this.weight != that.weight || this.orientation != that.orientation) {
        return false;
    }
    if (!this.domainAxes.equals(that.domainAxes) || !this.domainAxisLocations.equals(that.domainAxisLocations)) {
        return false;
    }
    if (this.rangeCrosshairLockedOnData != that.rangeCrosshairLockedOnData || this.domainGridlinesVisible != that.domainGridlinesVisible) {
        return false;
    }
    if (this.rangeGridlinesVisible != that.rangeGridlinesVisible || this.domainMinorGridlinesVisible != that.domainMinorGridlinesVisible) {
        return false;
    }
    if (this.rangeMinorGridlinesVisible != that.rangeMinorGridlinesVisible || this.domainZeroBaselineVisible != that.domainZeroBaselineVisible) {
        return false;
    }
    if (this.rangeZeroBaselineVisible != that.rangeZeroBaselineVisible || this.domainCrosshairVisible != that.domainCrosshairVisible) {
        return false;
    }
    if (this.domainCrosshairValue != that.domainCrosshairValue || this.domainCrosshairLockedOnData != that.domainCrosshairLockedOnData) {
        return false;
    }
    if (this.rangeCrosshairVisible != that.rangeCrosshairVisible || this.rangeCrosshairValue != that.rangeCrosshairValue) {
        return false;
    }
    if (!areEqual(this.axisOffset, that.axisOffset) || !areEqual(this.renderers, that.renderers)) {
        return false;
    }
    if (!areEqual(this.rangeAxes, that.rangeAxes) || !this.rangeAxisLocations.equals(that.rangeAxisLocations)) {
        return false;
    }
    if (!areEqual(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) || !areEqual(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap)) {
        return false;
    }
    if (!areEqual(this.domainGridlineStroke, that.domainGridlineStroke) || !areEqual(this.rangeGridlineStroke, that.rangeGridlineStroke)) {
        return false;
    }
    if (!areEqual(this.domainMinorGridlineStroke, that.domainMinorGridlineStroke) || !areEqual(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke)) {
        return false;
    }
    if (!areEqual(this.domainZeroBaselineStroke, that.domainZeroBaselineStroke) || !areEqual(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke)) {
        return false;
    }
    if (!areEqual(this.domainCrosshairStroke, that.domainCrosshairStroke) || !areEqual(this.rangeCrosshairStroke, that.rangeCrosshairStroke)) {
        return false;
    }
    if (!areEqual(this.foregroundDomainMarkers, that.foregroundDomainMarkers) || !areEqual(this.backgroundDomainMarkers, that.backgroundDomainMarkers)) {
        return false;
    }
    if (!areEqual(this.foregroundRangeMarkers, that.foregroundRangeMarkers) || !areEqual(this.backgroundRangeMarkers, that.backgroundRangeMarkers)) {
        return false;
    }
    if (!areEqual(this.annotations, that.annotations) || !areEqual(this.domainTickBandPaint, that.domainTickBandPaint)) {
        return false;
    }
    if (!areEqual(this.rangeTickBandPaint, that.rangeTickBandPaint) || !this.quadrantOrigin.equals(that.quadrantOrigin)) {
        return false;
    }
    for (int i = 0; i < 4; i++) {
        if (!areEqual(this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return super.equals(obj);
}