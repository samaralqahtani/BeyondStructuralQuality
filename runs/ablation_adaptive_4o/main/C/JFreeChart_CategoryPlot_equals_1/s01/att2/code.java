public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }
    CategoryPlot that = (CategoryPlot) obj;

    return isEqual(this.orientation, that.orientation)
            && ObjectUtilities.equal(this.axisOffset, that.axisOffset)
            && isEqual(this.domainAxes, that.domainAxes)
            && isEqual(this.domainAxisLocations, that.domainAxisLocations)
            && this.drawSharedDomainAxis == that.drawSharedDomainAxis
            && isEqual(this.rangeAxes, that.rangeAxes)
            && isEqual(this.rangeAxisLocations, that.rangeAxisLocations)
            && ObjectUtilities.equal(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap)
            && ObjectUtilities.equal(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap)
            && ObjectUtilities.equal(this.renderers, that.renderers)
            && isEqual(this.renderingOrder, that.renderingOrder)
            && isEqual(this.columnRenderingOrder, that.columnRenderingOrder)
            && isEqual(this.rowRenderingOrder, that.rowRenderingOrder)
            && this.domainGridlinesVisible == that.domainGridlinesVisible
            && isEqual(this.domainGridlinePosition, that.domainGridlinePosition)
            && ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke)
            && PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint)
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke)
            && PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint)
            && Double.compare(this.anchorValue, that.anchorValue) == 0
            && this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && Double.compare(this.rangeCrosshairValue, that.rangeCrosshairValue) == 0
            && ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke)
            && PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint)
            && this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData
            && ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers)
            && ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers)
            && ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers)
            && ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers)
            && ObjectUtilities.equal(this.annotations, that.annotations)
            && this.weight == that.weight
            && ObjectUtilities.equal(this.fixedDomainAxisSpace, that.fixedDomainAxisSpace)
            && ObjectUtilities.equal(this.fixedRangeAxisSpace, that.fixedRangeAxisSpace)
            && ObjectUtilities.equal(this.fixedLegendItems, that.fixedLegendItems)
            && this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.crosshairDatasetIndex == that.crosshairDatasetIndex
            && ObjectUtilities.equal(this.domainCrosshairColumnKey, that.domainCrosshairColumnKey)
            && ObjectUtilities.equal(this.domainCrosshairRowKey, that.domainCrosshairRowKey)
            && PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint)
            && ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke)
            && this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible
            && PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint)
            && ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke)
            && this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible
            && PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint)
            && ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke)
            && super.equals(obj);
}

private boolean isEqual(Object a, Object b) {
    return a == b || (a != null && a.equals(b));
}

private boolean isEqual(Collection a, Collection b) {
    return a == b || (a != null && a.equals(b));
}