@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }
    XYPlot that = (XYPlot) obj;

    return this.weight == that.weight
            && this.orientation == that.orientation
            && this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData
            && this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && this.domainMinorGridlinesVisible == that.domainMinorGridlinesVisible
            && this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible
            && this.domainZeroBaselineVisible == that.domainZeroBaselineVisible
            && this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible
            && this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.domainCrosshairValue == that.domainCrosshairValue
            && this.domainCrosshairLockedOnData == that.domainCrosshairLockedOnData
            && this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue
            && Objects.equals(this.domainAxes, that.domainAxes)
            && Objects.equals(this.domainAxisLocations, that.domainAxisLocations)
            && Objects.equals(this.axisOffset, that.axisOffset)
            && Objects.equals(this.renderers, that.renderers)
            && Objects.equals(this.rangeAxes, that.rangeAxes)
            && Objects.equals(this.rangeAxisLocations, that.rangeAxisLocations)
            && Objects.equals(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap)
            && Objects.equals(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap)
            && Objects.equals(this.domainGridlineStroke, that.domainGridlineStroke)
            && PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint)
            && Objects.equals(this.rangeGridlineStroke, that.rangeGridlineStroke)
            && PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint)
            && Objects.equals(this.domainMinorGridlineStroke, that.domainMinorGridlineStroke)
            && PaintUtilities.equal(this.domainMinorGridlinePaint, that.domainMinorGridlinePaint)
            && Objects.equals(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke)
            && PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint)
            && PaintUtilities.equal(this.domainZeroBaselinePaint, that.domainZeroBaselinePaint)
            && Objects.equals(this.domainZeroBaselineStroke, that.domainZeroBaselineStroke)
            && PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint)
            && Objects.equals(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke)
            && Objects.equals(this.domainCrosshairStroke, that.domainCrosshairStroke)
            && PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint)
            && Objects.equals(this.rangeCrosshairStroke, that.rangeCrosshairStroke)
            && PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint)
            && Objects.equals(this.foregroundDomainMarkers, that.foregroundDomainMarkers)
            && Objects.equals(this.backgroundDomainMarkers, that.backgroundDomainMarkers)
            && Objects.equals(this.foregroundRangeMarkers, that.foregroundRangeMarkers)
            && Objects.equals(this.backgroundRangeMarkers, that.backgroundRangeMarkers)
            && Objects.equals(this.annotations, that.annotations)
            && PaintUtilities.equal(this.domainTickBandPaint, that.domainTickBandPaint)
            && PaintUtilities.equal(this.rangeTickBandPaint, that.rangeTickBandPaint)
            && Objects.equals(this.quadrantOrigin, that.quadrantOrigin)
            && Arrays.equals(this.quadrantPaint, that.quadrantPaint)
            && super.equals(obj);
}