public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }
    CategoryPlot that = (CategoryPlot) obj;
    
    // Check simple fields first
    if (!checkSimpleFields(that)) {
        return false;
    }
    
    // Check object fields
    if (!checkObjectFields(that)) {
        return false;
    }
    
    // Check paint fields
    if (!checkPaintFields(that)) {
        return false;
    }
    
    // Check marker fields
    if (!checkMarkerFields(that)) {
        return false;
    }
    
    return super.equals(obj);
}

private boolean checkSimpleFields(CategoryPlot that) {
    return this.orientation == that.orientation &&
           this.drawSharedDomainAxis == that.drawSharedDomainAxis &&
           this.renderingOrder == that.renderingOrder &&
           this.columnRenderingOrder == that.columnRenderingOrder &&
           this.rowRenderingOrder == that.rowRenderingOrder &&
           this.domainGridlinesVisible == that.domainGridlinesVisible &&
           this.rangeGridlinesVisible == that.rangeGridlinesVisible &&
           this.anchorValue == that.anchorValue &&
           this.rangeCrosshairVisible == that.rangeCrosshairVisible &&
           this.rangeCrosshairValue == that.rangeCrosshairValue &&
           this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData &&
           this.weight == that.weight &&
           this.domainCrosshairVisible == that.domainCrosshairVisible &&
           this.crosshairDatasetIndex == that.crosshairDatasetIndex &&
           this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible &&
           this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible;
}

private boolean checkObjectFields(CategoryPlot that) {
    return ObjectUtilities.equal(this.axisOffset, that.axisOffset) &&
           this.domainAxes.equals(that.domainAxes) &&
           this.domainAxisLocations.equals(that.domainAxisLocations) &&
           this.rangeAxes.equals(that.rangeAxes) &&
           this.rangeAxisLocations.equals(that.rangeAxisLocations) &&
           ObjectUtilities.equal(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) &&
           ObjectUtilities.equal(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap) &&
           ObjectUtilities.equal(this.renderers, that.renderers) &&
           this.domainGridlinePosition == that.domainGridlinePosition &&
           ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke) &&
           ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke) &&
           ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke) &&
           ObjectUtilities.equal(this.annotations, that.annotations) &&
           ObjectUtilities.equal(this.fixedDomainAxisSpace, that.fixedDomainAxisSpace) &&
           ObjectUtilities.equal(this.fixedRangeAxisSpace, that.fixedRangeAxisSpace) &&
           ObjectUtilities.equal(this.fixedLegendItems, that.fixedLegendItems) &&
           ObjectUtilities.equal(this.domainCrosshairColumnKey, that.domainCrosshairColumnKey) &&
           ObjectUtilities.equal(this.domainCrosshairRowKey, that.domainCrosshairRowKey) &&
           ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke) &&
           ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke) &&
           ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke);
}

private boolean checkPaintFields(CategoryPlot that) {
    return PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
           PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
           PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint) &&
           PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint) &&
           PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint) &&
           PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint);
}

private boolean checkMarkerFields(CategoryPlot that) {
    return ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
           ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
           ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
           ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers);
}