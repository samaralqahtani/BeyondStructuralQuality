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
           this.drawSharedDomainAxis == that.drawSharedDomainAxis &&
           this.renderingOrder == that.renderingOrder &&
           this.columnRenderingOrder == that.columnRenderingOrder &&
           this.rowRenderingOrder == that.rowRenderingOrder &&
           this.domainGridlinesVisible == that.domainGridlinesVisible &&
           this.domainGridlinePosition == that.domainGridlinePosition &&
           this.rangeGridlinesVisible == that.rangeGridlinesVisible &&
           this.anchorValue == that.anchorValue &&
           this.rangeCrosshairVisible == that.rangeCrosshairVisible &&
           this.rangeCrosshairValue == that.rangeCrosshairValue &&
           this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData &&
           this.weight == that.weight &&
           this.domainCrosshairVisible == that.domainCrosshairVisible &&
           this.crosshairDatasetIndex == that.crosshairDatasetIndex &&
           this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible &&
           this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible &&
           ObjectUtilities.equal(this.axisOffset, that.axisOffset) &&
           ObjectUtilities.equal(this.domainAxes, that.domainAxes) &&
           ObjectUtilities.equal(this.domainAxisLocations, that.domainAxisLocations) &&
           ObjectUtilities.equal(this.rangeAxes, that.rangeAxes) &&
           ObjectUtilities.equal(this.rangeAxisLocations, that.rangeAxisLocations) &&
           ObjectUtilities.equal(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) &&
           ObjectUtilities.equal(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap) &&
           ObjectUtilities.equal(this.renderers, that.renderers) &&
           ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke) &&
           PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
           ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke) &&
           PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
           ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke) &&
           PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint) &&
           ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers) &&
           ObjectUtilities.equal(this.annotations, that.annotations) &&
           ObjectUtilities.equal(this.fixedDomainAxisSpace, that.fixedDomainAxisSpace) &&
           ObjectUtilities.equal(this.fixedRangeAxisSpace, that.fixedRangeAxisSpace) &&
           ObjectUtilities.equal(this.fixedLegendItems, that.fixedLegendItems) &&
           ObjectUtilities.equal(this.domainCrosshairColumnKey, that.domainCrosshairColumnKey) &&
           ObjectUtilities.equal(this.domainCrosshairRowKey, that.domainCrosshairRowKey) &&
           PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint) &&
           ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke) &&
           PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint) &&
           ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke) &&
           PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint) &&
           ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke) &&
           super.equals(obj);
}