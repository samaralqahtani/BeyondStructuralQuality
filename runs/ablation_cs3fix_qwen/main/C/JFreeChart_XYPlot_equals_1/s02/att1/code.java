public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;
    
    // Check primitive fields
    if (!equalsPrimitives(that)) {
        return false;
    }
    
    // Check object fields
    if (!equalsObjects(that)) {
        return false;
    }
    
    // Check array fields
    if (!equalsArrays(that)) {
        return false;
    }
    
    return super.equals(obj);
}

private boolean equalsPrimitives(XYPlot that) {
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
           this.domainCrosshairValue == that.domainCrosshairValue &&
           this.domainCrosshairLockedOnData == that.domainCrosshairLockedOnData &&
           this.rangeCrosshairVisible == that.rangeCrosshairVisible &&
           this.rangeCrosshairValue == that.rangeCrosshairValue;
}

private boolean equalsObjects(XYPlot that) {
    return ObjectUtilities.equal(this.axisOffset, that.axisOffset) &&
           ObjectUtilities.equal(this.renderers, that.renderers) &&
           ObjectUtilities.equal(this.rangeAxes, that.rangeAxes) &&
           ObjectUtilities.equal(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) &&
           ObjectUtilities.equal(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap) &&
           ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke) &&
           ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke) &&
           ObjectUtilities.equal(this.domainMinorGridlineStroke, that.domainMinorGridlineStroke) &&
           ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke) &&
           ObjectUtilities.equal(this.domainZeroBaselineStroke, that.domainZeroBaselineStroke) &&
           ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke) &&
           ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke) &&
           ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke) &&
           ObjectUtilities.equal(this.annotations, that.annotations) &&
           ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers);
}

private boolean equalsArrays(XYPlot that) {
    if (!this.domainAxes.equals(that.domainAxes)) {
        return false;
    }
    if (!this.domainAxisLocations.equals(that.domainAxisLocations)) {
        return false;
    }
    if (!this.rangeAxisLocations.equals(that.rangeAxisLocations)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainMinorGridlinePaint, that.domainMinorGridlinePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainZeroBaselinePaint, that.domainZeroBaselinePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.domainTickBandPaint, that.domainTickBandPaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.rangeTickBandPaint, that.rangeTickBandPaint)) {
        return false;
    }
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