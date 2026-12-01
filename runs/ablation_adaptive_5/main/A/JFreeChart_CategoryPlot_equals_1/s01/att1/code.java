@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }

    CategoryPlot that = (CategoryPlot) obj;
    return hasEqualAxes(that)
            && hasEqualRenderingConfiguration(that)
            && hasEqualGridlines(that)
            && hasEqualRangeCrosshair(that)
            && hasEqualMarkersAndAnnotations(that)
            && hasEqualLayoutConfiguration(that)
            && hasEqualDomainCrosshair(that)
            && hasEqualRangeLineConfiguration(that)
            && super.equals(obj);
}

private boolean hasEqualAxes(CategoryPlot that) {
    return this.orientation == that.orientation
            && ObjectUtilities.equal(this.axisOffset, that.axisOffset)
            && this.domainAxes.equals(that.domainAxes)
            && this.domainAxisLocations.equals(that.domainAxisLocations)
            && this.drawSharedDomainAxis == that.drawSharedDomainAxis
            && this.rangeAxes.equals(that.rangeAxes)
            && this.rangeAxisLocations.equals(that.rangeAxisLocations)
            && ObjectUtilities.equal(
                    this.datasetToDomainAxesMap,
                    that.datasetToDomainAxesMap)
            && ObjectUtilities.equal(
                    this.datasetToRangeAxesMap,
                    that.datasetToRangeAxesMap);
}

private boolean hasEqualRenderingConfiguration(CategoryPlot that) {
    return ObjectUtilities.equal(this.renderers, that.renderers)
            && this.renderingOrder == that.renderingOrder
            && this.columnRenderingOrder == that.columnRenderingOrder
            && this.rowRenderingOrder == that.rowRenderingOrder;
}

private boolean hasEqualGridlines(CategoryPlot that) {
    return this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.domainGridlinePosition == that.domainGridlinePosition
            && ObjectUtilities.equal(
                    this.domainGridlineStroke,
                    that.domainGridlineStroke)
            && PaintUtilities.equal(
                    this.domainGridlinePaint,
                    that.domainGridlinePaint)
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && ObjectUtilities.equal(
                    this.rangeGridlineStroke,
                    that.rangeGridlineStroke)
            && PaintUtilities.equal(
                    this.rangeGridlinePaint,
                    that.rangeGridlinePaint);
}

private boolean hasEqualRangeCrosshair(CategoryPlot that) {
    return this.anchorValue == that.anchorValue
            && this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue
            && ObjectUtilities.equal(
                    this.rangeCrosshairStroke,
                    that.rangeCrosshairStroke)
            && PaintUtilities.equal(
                    this.rangeCrosshairPaint,
                    that.rangeCrosshairPaint)
            && this.rangeCrosshairLockedOnData
                    == that.rangeCrosshairLockedOnData;
}

private boolean hasEqualMarkersAndAnnotations(CategoryPlot that) {
    return ObjectUtilities.equal(
                    this.foregroundDomainMarkers,
                    that.foregroundDomainMarkers)
            && ObjectUtilities.equal(
                    this.backgroundDomainMarkers,
                    that.backgroundDomainMarkers)
            && ObjectUtilities.equal(
                    this.foregroundRangeMarkers,
                    that.foregroundRangeMarkers)
            && ObjectUtilities.equal(
                    this.backgroundRangeMarkers,
                    that.backgroundRangeMarkers)
            && ObjectUtilities.equal(this.annotations, that.annotations);
}

private boolean hasEqualLayoutConfiguration(CategoryPlot that) {
    return this.weight == that.weight
            && ObjectUtilities.equal(
                    this.fixedDomainAxisSpace,
                    that.fixedDomainAxisSpace)
            && ObjectUtilities.equal(
                    this.fixedRangeAxisSpace,
                    that.fixedRangeAxisSpace)
            && ObjectUtilities.equal(
                    this.fixedLegendItems,
                    that.fixedLegendItems);
}

private boolean hasEqualDomainCrosshair(CategoryPlot that) {
    return this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.crosshairDatasetIndex == that.crosshairDatasetIndex
            && ObjectUtilities.equal(
                    this.domainCrosshairColumnKey,
                    that.domainCrosshairColumnKey)
            && ObjectUtilities.equal(
                    this.domainCrosshairRowKey,
                    that.domainCrosshairRowKey)
            && PaintUtilities.equal(
                    this.domainCrosshairPaint,
                    that.domainCrosshairPaint)
            && ObjectUtilities.equal(
                    this.domainCrosshairStroke,
                    that.domainCrosshairStroke);
}

private boolean hasEqualRangeLineConfiguration(CategoryPlot that) {
    return this.rangeMinorGridlinesVisible
                    == that.rangeMinorGridlinesVisible
            && PaintUtilities.equal(
                    this.rangeMinorGridlinePaint,
                    that.rangeMinorGridlinePaint)
            && ObjectUtilities.equal(
                    this.rangeMinorGridlineStroke,
                    that.rangeMinorGridlineStroke)
            && this.rangeZeroBaselineVisible
                    == that.rangeZeroBaselineVisible
            && PaintUtilities.equal(
                    this.rangeZeroBaselinePaint,
                    that.rangeZeroBaselinePaint)
            && ObjectUtilities.equal(
                    this.rangeZeroBaselineStroke,
                    that.rangeZeroBaselineStroke);
}