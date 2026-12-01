public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof XYPlot)) {
        return false;
    }

    XYPlot that = (XYPlot) obj;
    return hasEqualBasicProperties(that)
            && hasEqualAxisProperties(that)
            && hasEqualGridlineProperties(that)
            && hasEqualBaselineProperties(that)
            && hasEqualCrosshairProperties(that)
            && hasEqualMarkerProperties(that)
            && hasEqualDecorationProperties(that)
            && super.equals(obj);
}

private boolean hasEqualBasicProperties(XYPlot that) {
    return this.weight == that.weight
            && this.orientation == that.orientation
            && this.domainGridlinesVisible == that.domainGridlinesVisible
            && this.rangeGridlinesVisible == that.rangeGridlinesVisible
            && this.domainMinorGridlinesVisible
                    == that.domainMinorGridlinesVisible
            && this.rangeMinorGridlinesVisible
                    == that.rangeMinorGridlinesVisible
            && this.domainZeroBaselineVisible
                    == that.domainZeroBaselineVisible
            && this.rangeZeroBaselineVisible
                    == that.rangeZeroBaselineVisible;
}

private boolean hasEqualAxisProperties(XYPlot that) {
    return this.domainAxes.equals(that.domainAxes)
            && this.domainAxisLocations.equals(that.domainAxisLocations)
            && ObjectUtilities.equal(this.rangeAxes, that.rangeAxes)
            && this.rangeAxisLocations.equals(that.rangeAxisLocations)
            && ObjectUtilities.equal(this.axisOffset, that.axisOffset)
            && ObjectUtilities.equal(this.datasetToDomainAxesMap,
                    that.datasetToDomainAxesMap)
            && ObjectUtilities.equal(this.datasetToRangeAxesMap,
                    that.datasetToRangeAxesMap)
            && ObjectUtilities.equal(this.renderers, that.renderers);
}

private boolean hasEqualGridlineProperties(XYPlot that) {
    return hasEqualDomainGridlineProperties(that)
            && hasEqualRangeGridlineProperties(that);
}

private boolean hasEqualDomainGridlineProperties(XYPlot that) {
    return ObjectUtilities.equal(this.domainGridlineStroke,
                    that.domainGridlineStroke)
            && PaintUtilities.equal(this.domainGridlinePaint,
                    that.domainGridlinePaint)
            && ObjectUtilities.equal(this.domainMinorGridlineStroke,
                    that.domainMinorGridlineStroke)
            && PaintUtilities.equal(this.domainMinorGridlinePaint,
                    that.domainMinorGridlinePaint);
}

private boolean hasEqualRangeGridlineProperties(XYPlot that) {
    return ObjectUtilities.equal(this.rangeGridlineStroke,
                    that.rangeGridlineStroke)
            && PaintUtilities.equal(this.rangeGridlinePaint,
                    that.rangeGridlinePaint)
            && ObjectUtilities.equal(this.rangeMinorGridlineStroke,
                    that.rangeMinorGridlineStroke)
            && PaintUtilities.equal(this.rangeMinorGridlinePaint,
                    that.rangeMinorGridlinePaint);
}

private boolean hasEqualBaselineProperties(XYPlot that) {
    return PaintUtilities.equal(this.domainZeroBaselinePaint,
                    that.domainZeroBaselinePaint)
            && ObjectUtilities.equal(this.domainZeroBaselineStroke,
                    that.domainZeroBaselineStroke)
            && PaintUtilities.equal(this.rangeZeroBaselinePaint,
                    that.rangeZeroBaselinePaint)
            && ObjectUtilities.equal(this.rangeZeroBaselineStroke,
                    that.rangeZeroBaselineStroke);
}

private boolean hasEqualCrosshairProperties(XYPlot that) {
    return hasEqualDomainCrosshairProperties(that)
            && hasEqualRangeCrosshairProperties(that);
}

private boolean hasEqualDomainCrosshairProperties(XYPlot that) {
    return this.domainCrosshairVisible == that.domainCrosshairVisible
            && this.domainCrosshairValue == that.domainCrosshairValue
            && this.domainCrosshairLockedOnData
                    == that.domainCrosshairLockedOnData
            && ObjectUtilities.equal(this.domainCrosshairStroke,
                    that.domainCrosshairStroke)
            && PaintUtilities.equal(this.domainCrosshairPaint,
                    that.domainCrosshairPaint);
}

private boolean hasEqualRangeCrosshairProperties(XYPlot that) {
    return this.rangeCrosshairVisible == that.rangeCrosshairVisible
            && this.rangeCrosshairValue == that.rangeCrosshairValue
            && this.rangeCrosshairLockedOnData
                    == that.rangeCrosshairLockedOnData
            && ObjectUtilities.equal(this.rangeCrosshairStroke,
                    that.rangeCrosshairStroke)
            && PaintUtilities.equal(this.rangeCrosshairPaint,
                    that.rangeCrosshairPaint);
}

private boolean hasEqualMarkerProperties(XYPlot that) {
    return ObjectUtilities.equal(this.foregroundDomainMarkers,
                    that.foregroundDomainMarkers)
            && ObjectUtilities.equal(this.backgroundDomainMarkers,
                    that.backgroundDomainMarkers)
            && ObjectUtilities.equal(this.foregroundRangeMarkers,
                    that.foregroundRangeMarkers)
            && ObjectUtilities.equal(this.backgroundRangeMarkers,
                    that.backgroundRangeMarkers);
}

private boolean hasEqualDecorationProperties(XYPlot that) {
    return ObjectUtilities.equal(this.annotations, that.annotations)
            && PaintUtilities.equal(this.domainTickBandPaint,
                    that.domainTickBandPaint)
            && PaintUtilities.equal(this.rangeTickBandPaint,
                    that.rangeTickBandPaint)
            && this.quadrantOrigin.equals(that.quadrantOrigin)
            && hasEqualQuadrantPaints(that);
}

private boolean hasEqualQuadrantPaints(XYPlot that) {
    for (int i = 0; i < 4; i++) {
        if (!PaintUtilities.equal(this.quadrantPaint[i],
                that.quadrantPaint[i])) {
            return false;
        }
    }
    return true;
}