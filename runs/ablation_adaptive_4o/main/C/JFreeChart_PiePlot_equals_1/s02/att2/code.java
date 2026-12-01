public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof PiePlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }
    PiePlot that = (PiePlot) obj;

    return this.pieIndex == that.pieIndex
            && areDoublesEqual(this.interiorGap, that.interiorGap)
            && this.circular == that.circular
            && areDoublesEqual(this.startAngle, that.startAngle)
            && this.direction == that.direction
            && this.ignoreZeroValues == that.ignoreZeroValues
            && this.ignoreNullValues == that.ignoreNullValues
            && arePaintsEqual(this.sectionPaint, that.sectionPaint)
            && areObjectsEqual(this.sectionPaintMap, that.sectionPaintMap)
            && arePaintsEqual(this.baseSectionPaint, that.baseSectionPaint)
            && this.sectionOutlinesVisible == that.sectionOutlinesVisible
            && arePaintsEqual(this.sectionOutlinePaint, that.sectionOutlinePaint)
            && areObjectsEqual(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap)
            && arePaintsEqual(this.baseSectionOutlinePaint, that.baseSectionOutlinePaint)
            && areObjectsEqual(this.sectionOutlineStroke, that.sectionOutlineStroke)
            && areObjectsEqual(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap)
            && areObjectsEqual(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke)
            && arePaintsEqual(this.shadowPaint, that.shadowPaint)
            && areDoublesEqual(this.shadowXOffset, that.shadowXOffset)
            && areDoublesEqual(this.shadowYOffset, that.shadowYOffset)
            && areObjectsEqual(this.explodePercentages, that.explodePercentages)
            && areObjectsEqual(this.labelGenerator, that.labelGenerator)
            && areObjectsEqual(this.labelFont, that.labelFont)
            && arePaintsEqual(this.labelPaint, that.labelPaint)
            && arePaintsEqual(this.labelBackgroundPaint, that.labelBackgroundPaint)
            && arePaintsEqual(this.labelOutlinePaint, that.labelOutlinePaint)
            && areObjectsEqual(this.labelOutlineStroke, that.labelOutlineStroke)
            && arePaintsEqual(this.labelShadowPaint, that.labelShadowPaint)
            && this.simpleLabels == that.simpleLabels
            && areObjectsEqual(this.simpleLabelOffset, that.simpleLabelOffset)
            && areObjectsEqual(this.labelPadding, that.labelPadding)
            && areDoublesEqual(this.maximumLabelWidth, that.maximumLabelWidth)
            && areDoublesEqual(this.labelGap, that.labelGap)
            && areDoublesEqual(this.labelLinkMargin, that.labelLinkMargin)
            && this.labelLinksVisible == that.labelLinksVisible
            && areObjectsEqual(this.labelLinkStyle, that.labelLinkStyle)
            && arePaintsEqual(this.labelLinkPaint, that.labelLinkPaint)
            && areObjectsEqual(this.labelLinkStroke, that.labelLinkStroke)
            && areObjectsEqual(this.toolTipGenerator, that.toolTipGenerator)
            && areObjectsEqual(this.urlGenerator, that.urlGenerator)
            && areDoublesEqual(this.minimumArcAngleToDraw, that.minimumArcAngleToDraw)
            && areShapesEqual(this.legendItemShape, that.legendItemShape)
            && areObjectsEqual(this.legendLabelGenerator, that.legendLabelGenerator)
            && areObjectsEqual(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator)
            && areObjectsEqual(this.legendLabelURLGenerator, that.legendLabelURLGenerator)
            && this.autoPopulateSectionPaint == that.autoPopulateSectionPaint
            && this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint
            && this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}

private boolean areDoublesEqual(double d1, double d2) {
    return Double.compare(d1, d2) == 0;
}

private boolean arePaintsEqual(Paint p1, Paint p2) {
    return PaintUtilities.equal(p1, p2);
}

private boolean areObjectsEqual(Object o1, Object o2) {
    return ObjectUtilities.equal(o1, o2);
}

private boolean areShapesEqual(Shape s1, Shape s2) {
    return ShapeUtilities.equal(s1, s2);
}