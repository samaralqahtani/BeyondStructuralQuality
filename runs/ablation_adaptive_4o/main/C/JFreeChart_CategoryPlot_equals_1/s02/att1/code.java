public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }
    CategoryPlot that = (CategoryPlot) obj;

    return isEqual(this.orientation, that.orientation)
            && isEqual(this.axisOffset, that.axisOffset)
            && isEqual(this.domainAxes, that.domainAxes)
            && isEqual(this.domainAxisLocations, that.domainAxisLocations)
            && this.drawSharedDomainAxis == that.drawSharedDomainAxis
            && isEqual(this.rangeAxes, that.rangeAxes)
            && isEqual(this.rangeAxisLocations, that.rangeAxisLocations)
            && isEqual(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap)
            && isEqual(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap)
            && isEqual(this.renderers, that.renderers)
            && this.renderingOrder == that.renderingOrder
            && this.columnRenderingOrder == that.columnRenderingOrder
            && this.rowRenderingOrder == that.rowRenderingOrder
            && this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.domainGridlinePosition == that.domainGridlinePosition
            && isEqual(this.domainGridlineStroke, that.domainGridlineStroke)
            && isEqual(this.domainGridlinePaint, that.domainGridlinePaint)
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && isEqual(this.rangeGridlineStroke, that.rangeGridlineStroke)
            && isEqual(this.rangeGridlinePaint, that.rangeGridlinePaint)
            && this.anchorValue == that.anchorValue
            && this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue
            && isEqual(this.rangeCrosshairStroke, that.rangeCrosshairStroke)
            && isEqual(this.rangeCrosshairPaint, that.rangeCrosshairPaint)
            && this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData
            && isEqual(this.foregroundDomainMarkers, that.foregroundDomainMarkers)
            && isEqual(this.backgroundDomainMarkers, that.backgroundDomainMarkers)
            && isEqual(this.foregroundRangeMarkers, that.foregroundRangeMarkers)
            && isEqual(this.backgroundRangeMarkers, that.backgroundRangeMarkers)
            && isEqual(this.annotations, that.annotations)
            && this.weight == that.weight
            && isEqual(this.fixedDomainAxisSpace, that.fixedDomainAxisSpace)
            && isEqual(this.fixedRangeAxisSpace, that.fixedRangeAxisSpace)
            && isEqual(this.fixedLegendItems, that.fixedLegendItems)
            && this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.crosshairDatasetIndex == that.crosshairDatasetIndex
            && isEqual(this.domainCrosshairColumnKey, that.domainCrosshairColumnKey)
            && isEqual(this.domainCrosshairRowKey, that.domainCrosshairRowKey)
            && isEqual(this.domainCrosshairPaint, that.domainCrosshairPaint)
            && isEqual(this.domainCrosshairStroke, that.domainCrosshairStroke)
            && this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible
            && isEqual(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint)
            && isEqual(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke)
            && this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible
            && isEqual(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint)
            && isEqual(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke)
            && super.equals(obj);
}

private boolean isEqual(Object obj1, Object obj2) {
    return ObjectUtilities.equal(obj1, obj2);
}

private boolean isEqual(Paint paint1, Paint paint2) {
    return PaintUtilities.equal(paint1, paint2);
}