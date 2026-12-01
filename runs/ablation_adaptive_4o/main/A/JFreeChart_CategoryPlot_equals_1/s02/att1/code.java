@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }
    CategoryPlot that = (CategoryPlot) obj;

    return this.orientation == that.orientation &&
           Objects.equals(this.axisOffset, that.axisOffset) &&
           Objects.equals(this.domainAxes, that.domainAxes) &&
           Objects.equals(this.domainAxisLocations, that.domainAxisLocations) &&
           this.drawSharedDomainAxis == that.drawSharedDomainAxis &&
           Objects.equals(this.rangeAxes, that.rangeAxes) &&
           Objects.equals(this.rangeAxisLocations, that.rangeAxisLocations) &&
           Objects.equals(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) &&
           Objects.equals(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap) &&
           Objects.equals(this.renderers, that.renderers) &&
           this.renderingOrder == that.renderingOrder &&
           this.columnRenderingOrder == that.columnRenderingOrder &&
           this.rowRenderingOrder == that.rowRenderingOrder &&
           this.domainGridlinesVisible == that.domainGridlinesVisible &&
           this.domainGridlinePosition == that.domainGridlinePosition &&
           Objects.equals(this.domainGridlineStroke, that.domainGridlineStroke) &&
           PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
           this.rangeGridlinesVisible == that.rangeGridlinesVisible &&
           Objects.equals(this.rangeGridlineStroke, that.rangeGridlineStroke) &&
           PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
           this.anchorValue == that.anchorValue &&
           this.rangeCrosshairVisible == that.rangeCrosshairVisible &&
           this.rangeCrosshairValue == that.rangeCrosshairValue &&
           Objects.equals(this.rangeCrosshairStroke, that.rangeCrosshairStroke) &&
           PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint) &&
           this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData &&
           Objects.equals(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           Objects.equals(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           Objects.equals(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           Objects.equals(this.backgroundRangeMarkers, that.backgroundRangeMarkers) &&
           Objects.equals(this.annotations, that.annotations) &&
           this.weight == that.weight &&
           Objects.equals(this.fixedDomainAxisSpace, that.fixedDomainAxisSpace) &&
           Objects.equals(this.fixedRangeAxisSpace, that.fixedRangeAxisSpace) &&
           Objects.equals(this.fixedLegendItems, that.fixedLegendItems) &&
           this.domainCrosshairVisible == that.domainCrosshairVisible &&
           this.crosshairDatasetIndex == that.crosshairDatasetIndex &&
           Objects.equals(this.domainCrosshairColumnKey, that.domainCrosshairColumnKey) &&
           Objects.equals(this.domainCrosshairRowKey, that.domainCrosshairRowKey) &&
           PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint) &&
           Objects.equals(this.domainCrosshairStroke, that.domainCrosshairStroke) &&
           this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible &&
           PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint) &&
           Objects.equals(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke) &&
           this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible &&
           PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint) &&
           Objects.equals(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke) &&
           super.equals(obj);
}