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
    
    // Check arrays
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
           this.domainAxes.equals(that.domainAxes) &&
           this.domainAxisLocations.equals(that.domainAxisLocations) &&
           ObjectUtilities.equal(this.renderers, that.renderers) &&
           ObjectUtilities.equal(this.rangeAxes, that.rangeAxes) &&
           this.rangeAxisLocations.equals(that.rangeAxisLocations) &&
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
           ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers) &&
           ObjectUtilities.equal(this.annotations, that.annotations);
}

private boolean equalsArrays(XYPlot that) {
    if (!PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) ||
        !PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) ||
        !PaintUtilities.equal(this.domainMinorGridlinePaint, that.domainMinorGridlinePaint) ||
        !PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint) ||
        !PaintUtilities.equal(this.domainZeroBaselinePaint, that.domainZeroBaselinePaint) ||
        !PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint) ||
        !PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint) ||
        !PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint) ||
        !PaintUtilities.equal(this.domainTickBandPaint, that.domainTickBandPaint) ||
        !PaintUtilities.equal(this.rangeTickBandPaint, that.rangeTickBandPaint) ||
        !this.quadrantOrigin.equals(that.quadrantOrigin)) {
        return false;
    }
    
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}