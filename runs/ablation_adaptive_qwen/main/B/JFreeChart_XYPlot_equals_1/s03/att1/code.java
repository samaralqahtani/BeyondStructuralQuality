public boolean equals(Object obj)
{
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;
    
    // Check primitive fields
    if (!checkPrimitiveFields(that)) {
        return false;
    }
    
    // Check object fields
    if (!checkObjectFields(that)) {
        return false;
    }
    
    // Check array fields
    if (!checkArrayFields(that)) {
        return false;
    }
    
    return super.equals(obj);
}

private boolean checkPrimitiveFields(XYPlot that) {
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

private boolean checkObjectFields(XYPlot that) {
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
           ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers) &&
           ObjectUtilities.equal(this.annotations, that.annotations) &&
           ObjectUtilities.equal(this.domainTickBandPaint, that.domainTickBandPaint) &&
           ObjectUtilities.equal(this.rangeTickBandPaint, that.rangeTickBandPaint) &&
           this.domainAxes.equals(that.domainAxes) &&
           this.domainAxisLocations.equals(that.domainAxisLocations) &&
           this.rangeAxisLocations.equals(that.rangeAxisLocations) &&
           this.quadrantOrigin.equals(that.quadrantOrigin);
}

private boolean checkArrayFields(XYPlot that) {
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(this.quadrantPaint[i], that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}