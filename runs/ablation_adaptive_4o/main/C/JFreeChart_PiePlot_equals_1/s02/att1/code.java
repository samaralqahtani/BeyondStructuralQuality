@Override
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
            && Double.compare(this.interiorGap, that.interiorGap) == 0
            && this.circular == that.circular
            && Double.compare(this.startAngle, that.startAngle) == 0
            && this.direction == that.direction
            && this.ignoreZeroValues == that.ignoreZeroValues
            && this.ignoreNullValues == that.ignoreNullValues
            && PaintUtilities.equal(this.sectionPaint, that.sectionPaint)
            && ObjectUtilities.equal(this.sectionPaintMap, that.sectionPaintMap)
            && PaintUtilities.equal(this.baseSectionPaint, that.baseSectionPaint)
            && this.sectionOutlinesVisible == that.sectionOutlinesVisible
            && PaintUtilities.equal(this.sectionOutlinePaint, that.sectionOutlinePaint)
            && ObjectUtilities.equal(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap)
            && PaintUtilities.equal(this.baseSectionOutlinePaint, that.baseSectionOutlinePaint)
            && ObjectUtilities.equal(this.sectionOutlineStroke, that.sectionOutlineStroke)
            && ObjectUtilities.equal(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap)
            && ObjectUtilities.equal(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke)
            && PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && Double.compare(this.shadowXOffset, that.shadowXOffset) == 0
            && Double.compare(this.shadowYOffset, that.shadowYOffset) == 0
            && ObjectUtilities.equal(this.explodePercentages, that.explodePercentages)
            && ObjectUtilities.equal(this.labelGenerator, that.labelGenerator)
            && ObjectUtilities.equal(this.labelFont, that.labelFont)
            && PaintUtilities.equal(this.labelPaint, that.labelPaint)
            && PaintUtilities.equal(this.labelBackgroundPaint, that.labelBackgroundPaint)
            && PaintUtilities.equal(this.labelOutlinePaint, that.labelOutlinePaint)
            && ObjectUtilities.equal(this.labelOutlineStroke, that.labelOutlineStroke)
            && PaintUtilities.equal(this.labelShadowPaint, that.labelShadowPaint)
            && this.simpleLabels == that.simpleLabels
            && ObjectUtilities.equal(this.simpleLabelOffset, that.simpleLabelOffset)
            && ObjectUtilities.equal(this.labelPadding, that.labelPadding)
            && Double.compare(this.maximumLabelWidth, that.maximumLabelWidth) == 0
            && Double.compare(this.labelGap, that.labelGap) == 0
            && Double.compare(this.labelLinkMargin, that.labelLinkMargin) == 0
            && this.labelLinksVisible == that.labelLinksVisible
            && ObjectUtilities.equal(this.labelLinkStyle, that.labelLinkStyle)
            && PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint)
            && ObjectUtilities.equal(this.labelLinkStroke, that.labelLinkStroke)
            && ObjectUtilities.equal(this.toolTipGenerator, that.toolTipGenerator)
            && ObjectUtilities.equal(this.urlGenerator, that.urlGenerator)
            && Double.compare(this.minimumArcAngleToDraw, that.minimumArcAngleToDraw) == 0
            && ShapeUtilities.equal(this.legendItemShape, that.legendItemShape)
            && ObjectUtilities.equal(this.legendLabelGenerator, that.legendLabelGenerator)
            && ObjectUtilities.equal(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator)
            && ObjectUtilities.equal(this.legendLabelURLGenerator, that.legendLabelURLGenerator)
            && this.autoPopulateSectionPaint == that.autoPopulateSectionPaint
            && this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint
            && this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}