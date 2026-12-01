public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof CategoryPlot)) {
        return false;
    }

    CategoryPlot that = (CategoryPlot) obj;
    return equalsAxes(that)
            && equalsRendering(that)
            && equalsGridlines(that)
            && equalsCrosshairs(that)
            && equalsMarkersAndAnnotations(that)
            && equalsFixedProperties(that)
            && super.equals(obj);
}

private boolean equalsAxes(CategoryPlot that) {
    return this.orientation == that.orientation
            && ObjectUtilities.equal(this.axisOffset, that.axisOffset)
            && equalsDomainAxes(that)
            && equalsRangeAxes(that)
            && ObjectUtilities.equal(this.datasetToDomainAxesMap,
                    that.datasetToDomainAxesMap)
            && ObjectUtilities.equal(this.datasetToRangeAxesMap,
                    that.datasetToRangeAxesMap);
}

private boolean equalsDomainAxes(CategoryPlot that) {
    return this.domainAxes.equals(that.domainAxes)
            && this.domainAxisLocations.equals(that.domainAxisLocations)
            && this.drawSharedDomainAxis == that.drawSharedDomainAxis;
}

private boolean equalsRangeAxes(CategoryPlot that) {
    return this.rangeAxes.equals(that.rangeAxes)
            && this.rangeAxisLocations.equals(that.rangeAxisLocations);
}

private boolean equalsRendering(CategoryPlot that) {
    return ObjectUtilities.equal(this.renderers, that.renderers)
            && this.renderingOrder == that.renderingOrder
            && this.columnRenderingOrder == that.columnRenderingOrder
            && this.rowRenderingOrder == that.rowRenderingOrder;
}

private boolean equalsGridlines(CategoryPlot that) {
    return equalsDomainGridlines(that)
            && equalsRangeGridlines(that)
            && equalsRangeMinorGridlines(that)
            && equalsRangeZeroBaseline(that);
}

private boolean equalsDomainGridlines(CategoryPlot that) {
    return this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.domainGridlinePosition == that.domainGridlinePosition
            && ObjectUtilities.equal(this.domainGridlineStroke,
                    that.domainGridlineStroke)
            && PaintUtilities.equal(this.domainGridlinePaint,
                    that.domainGridlinePaint);
}

private boolean equalsRangeGridlines(CategoryPlot that) {
    return this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && ObjectUtilities.equal(this.rangeGridlineStroke,
                    that.rangeGridlineStroke)
            && PaintUtilities.equal(this.rangeGridlinePaint,
                    that.rangeGridlinePaint);
}

private boolean equalsRangeMinorGridlines(CategoryPlot that) {
    return this.rangeMinorGridlinesVisible
                    == that.rangeMinorGridlinesVisible
            && PaintUtilities.equal(this.rangeMinorGridlinePaint,
                    that.rangeMinorGridlinePaint)
            && ObjectUtilities.equal(this.rangeMinorGridlineStroke,
                    that.rangeMinorGridlineStroke);
}

private boolean equalsRangeZeroBaseline(CategoryPlot that) {
    return this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible
            && PaintUtilities.equal(this.rangeZeroBaselinePaint,
                    that.rangeZeroBaselinePaint)
            && ObjectUtilities.equal(this.rangeZeroBaselineStroke,
                    that.rangeZeroBaselineStroke);
}

private boolean equalsCrosshairs(CategoryPlot that) {
    return this.anchorValue == that.anchorValue
            && equalsDomainCrosshair(that)
            && equalsRangeCrosshair(that);
}

private boolean equalsDomainCrosshair(CategoryPlot that) {
    return this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.crosshairDatasetIndex == that.crosshairDatasetIndex
            && ObjectUtilities.equal(this.domainCrosshairColumnKey,
                    that.domainCrosshairColumnKey)
            && ObjectUtilities.equal(this.domainCrosshairRowKey,
                    that.domainCrosshairRowKey)
            && PaintUtilities.equal(this.domainCrosshairPaint,
                    that.domainCrosshairPaint)
            && ObjectUtilities.equal(this.domainCrosshairStroke,
                    that.domainCrosshairStroke);
}

private boolean equalsRangeCrosshair(CategoryPlot that) {
    return this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue
            && ObjectUtilities.equal(this.rangeCrosshairStroke,
                    that.rangeCrosshairStroke)
            && PaintUtilities.equal(this.rangeCrosshairPaint,
                    that.rangeCrosshairPaint)
            && this.rangeCrosshairLockedOnData
                    == that.rangeCrosshairLockedOnData;
}

private boolean equalsMarkersAndAnnotations(CategoryPlot that) {
    return ObjectUtilities.equal(this.foregroundDomainMarkers,
                    that.foregroundDomainMarkers)
            && ObjectUtilities.equal(this.backgroundDomainMarkers,
                    that.backgroundDomainMarkers)
            && ObjectUtilities.equal(this.foregroundRangeMarkers,
                    that.foregroundRangeMarkers)
            && ObjectUtilities.equal(this.backgroundRangeMarkers,
                    that.backgroundRangeMarkers)
            && ObjectUtilities.equal(this.annotations, that.annotations);
}

private boolean equalsFixedProperties(CategoryPlot that) {
    return this.weight == that.weight
            && ObjectUtilities.equal(this.fixedDomainAxisSpace,
                    that.fixedDomainAxisSpace)
            && ObjectUtilities.equal(this.fixedRangeAxisSpace,
                    that.fixedRangeAxisSpace)
            && ObjectUtilities.equal(this.fixedLegendItems,
                    that.fixedLegendItems);
}