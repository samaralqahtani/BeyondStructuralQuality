@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;

    return this.weight == that.weight &&
           this.orientation == that.orientation &&
           this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData &&
           this.domainGridlinesVisible == that.domainGridlinesVisible &&
           this.rangeGridlinesVisible == that.rangeGridlinesVisible &&
           this.domainMinorGridlinesVisible == that.domainMinorGridlinesVisible &&
           this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible &&
           this.domainZeroBaselineVisible == that.domainZeroBaselineVisible &&
           this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible &&
           this.domainCrosshairVisible == that.domainCrosshairVisible &&
           Double.compare(this.domainCrosshairValue, that.domainCrosshairValue) == 0 &&
           this.domainCrosshairLockedOnData == that.domainCrosshairLockedOnData &&
           this.rangeCrosshairVisible == that.rangeCrosshairVisible &&
           Double.compare(this.rangeCrosshairValue, that.rangeCrosshairValue) == 0 &&
           ObjectUtilities.equal(this.axisOffset, that.axisOffset) &&
           ObjectUtilities.equal(this.renderers, that.renderers) &&
           ObjectUtilities.equal(this.rangeAxes, that.rangeAxes) &&
           this.domainAxes.equals(that.domainAxes) &&
           this.domainAxisLocations.equals(that.domainAxisLocations) &&
           this.rangeAxisLocations.equals(that.rangeAxisLocations) &&
           ObjectUtilities.equal(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) &&
           ObjectUtilities.equal(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap) &&
           compareGridlineAttributes(that) &&
           compareCrosshairAttributes(that) &&
           compareMarkers(that) &&
           ObjectUtilities.equal(this.annotations, that.annotations) &&
           PaintUtilities.equal(this.domainTickBandPaint, that.domainTickBandPaint) &&
           PaintUtilities.equal(this.rangeTickBandPaint, that.rangeTickBandPaint) &&
           ObjectUtilities.equal(this.quadrantOrigin, that.quadrantOrigin) &&
           compareQuadrantPaints(that) &&
           super.equals(obj);
}

private boolean compareGridlineAttributes(XYPlot that) {
    return ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke) &&
           PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
           ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke) &&
           PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
           ObjectUtilities.equal(this.domainMinorGridlineStroke, that.domainMinorGridlineStroke) &&
           PaintUtilities.equal(this.domainMinorGridlinePaint, that.domainMinorGridlinePaint) &&
           ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke) &&
           PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint) &&
           PaintUtilities.equal(this.domainZeroBaselinePaint, that.domainZeroBaselinePaint) &&
           ObjectUtilities.equal(this.domainZeroBaselineStroke, that.domainZeroBaselineStroke) &&
           PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint) &&
           ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke);
}

private boolean compareCrosshairAttributes(XYPlot that) {
    return ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke) &&
           PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint) &&
           ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke) &&
           PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint);
}

private boolean compareMarkers(XYPlot that) {
    return ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers);
}

private boolean compareQuadrantPaints(XYPlot that) {
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}