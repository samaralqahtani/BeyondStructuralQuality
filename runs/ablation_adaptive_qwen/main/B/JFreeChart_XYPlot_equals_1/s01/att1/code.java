public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;
    return equalsImpl(that);
}

private boolean equalsImpl(XYPlot that) {
    // Simple field comparisons
    if (this.weight != that.weight) {
        return false;
    }
    if (this.orientation != that.orientation) {
        return false;
    }
    if (this.rangeCrosshairLockedOnData != that.rangeCrosshairLockedOnData) {
        return false;
    }
    if (this.domainGridlinesVisible != that.domainGridlinesVisible) {
        return false;
    }
    if (this.rangeGridlinesVisible != that.rangeGridlinesVisible) {
        return false;
    }
    if (this.domainMinorGridlinesVisible != that.domainMinorGridlinesVisible) {
        return false;
    }
    if (this.rangeMinorGridlinesVisible != that.rangeMinorGridlinesVisible) {
        return false;
    }
    if (this.domainZeroBaselineVisible != that.domainZeroBaselineVisible) {
        return false;
    }
    if (this.rangeZeroBaselineVisible != that.rangeZeroBaselineVisible) {
        return false;
    }
    if (this.domainCrosshairVisible != that.domainCrosshairVisible) {
        return false;
    }
    if (this.domainCrosshairValue != that.domainCrosshairValue) {
        return false;
    }
    if (this.domainCrosshairLockedOnData != that.domainCrosshairLockedOnData) {
        return false;
    }
    if (this.rangeCrosshairVisible != that.rangeCrosshairVisible) {
        return false;
    }
    if (this.rangeCrosshairValue != that.rangeCrosshairValue) {
        return false;
    }

    // Object utilities comparisons
    if (!ObjectUtilities.equal(this.axisOffset, that.axisOffset)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.renderers, that.renderers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.rangeAxes, that.rangeAxes)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.datasetToDomainAxesMap,
            that.datasetToDomainAxesMap)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.datasetToRangeAxesMap,
            that.datasetToRangeAxesMap)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.foregroundDomainMarkers,
            that.foregroundDomainMarkers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.backgroundDomainMarkers,
            that.backgroundDomainMarkers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.foregroundRangeMarkers,
            that.foregroundRangeMarkers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.backgroundRangeMarkers,
            that.backgroundRangeMarkers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.annotations, that.annotations)) {
        return false;
    }

    // Paint utilities comparisons
    if (!compareGridlineProperties(that)) {
        return false;
    }
    if (!compareCrosshairProperties(that)) {
        return false;
    }
    if (!compareBaselineProperties(that)) {
        return false;
    }
    if (!compareMarkerProperties(that)) {
        return false;
    }
    if (!compareTickBandProperties(that)) {
        return false;
    }
    if (!compareQuadrantProperties(that)) {
        return false;
    }

    // Domain and range axis locations must be checked after gridlines
    if (!this.domainAxisLocations.equals(that.domainAxisLocations)) {
        return false;
    }
    if (!this.rangeAxisLocations.equals(that.rangeAxisLocations)) {
        return false;
    }
    if (!this.domainAxes.equals(that.domainAxes)) {
        return false;
    }

    return super.equals(obj);
}

private boolean compareGridlineProperties(XYPlot that) {
    if (!ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.domainMinorGridlineStroke, that.domainMinorGridlineStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainMinorGridlinePaint, that.domainMinorGridlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke)) {
        return false;
    }
    return PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint);
}

private boolean compareCrosshairProperties(XYPlot that) {
    if (!ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke)) {
        return false;
    }
    return PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint);
}

private boolean compareBaselineProperties(XYPlot that) {
    if (!PaintUtilities.equal(this.domainZeroBaselinePaint, that.domainZeroBaselinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.domainZeroBaselineStroke, that.domainZeroBaselineStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint)) {
        return false;
    }
    return ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke);
}

private boolean compareMarkerProperties(XYPlot that) {
    if (!ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers)) {
        return false;
    }
    return ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers);
}

private boolean compareTickBandProperties(XYPlot that) {
    if (!PaintUtilities.equal(this.domainTickBandPaint, that.domainTickBandPaint)) {
        return false;
    }
    return PaintUtilities.equal(this.rangeTickBandPaint, that.rangeTickBandPaint);
}

private boolean compareQuadrantProperties(XYPlot that) {
    if (!this.quadrantOrigin.equals(that.quadrantOrigin)) {
        return false;
    }
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}