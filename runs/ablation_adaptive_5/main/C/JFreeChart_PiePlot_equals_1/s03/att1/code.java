public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof PiePlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }

    PiePlot that = (PiePlot) obj;
    return hasEqualPieSettings(that)
            && hasEqualSectionSettings(that)
            && hasEqualShadowAndExplodeSettings(that)
            && hasEqualLabelSettings(that)
            && hasEqualGeneratorSettings(that)
            && hasEqualLegendSettings(that)
            && hasEqualAutoPopulateSettings(that);
}

private boolean hasEqualPieSettings(PiePlot that) {
    return this.pieIndex == that.pieIndex
            && this.interiorGap == that.interiorGap
            && this.circular == that.circular
            && this.startAngle == that.startAngle
            && this.direction == that.direction
            && this.ignoreZeroValues == that.ignoreZeroValues
            && this.ignoreNullValues == that.ignoreNullValues;
}

private boolean hasEqualSectionSettings(PiePlot that) {
    return hasEqualSectionPaintSettings(that)
            && hasEqualSectionOutlinePaintSettings(that)
            && hasEqualSectionOutlineStrokeSettings(that);
}

private boolean hasEqualSectionPaintSettings(PiePlot that) {
    return PaintUtilities.equal(this.sectionPaint, that.sectionPaint)
            && ObjectUtilities.equal(
                    this.sectionPaintMap, that.sectionPaintMap)
            && PaintUtilities.equal(
                    this.baseSectionPaint, that.baseSectionPaint);
}

private boolean hasEqualSectionOutlinePaintSettings(PiePlot that) {
    return this.sectionOutlinesVisible == that.sectionOutlinesVisible
            && PaintUtilities.equal(
                    this.sectionOutlinePaint, that.sectionOutlinePaint)
            && ObjectUtilities.equal(
                    this.sectionOutlinePaintMap, that.sectionOutlinePaintMap)
            && PaintUtilities.equal(
                    this.baseSectionOutlinePaint,
                    that.baseSectionOutlinePaint);
}

private boolean hasEqualSectionOutlineStrokeSettings(PiePlot that) {
    return ObjectUtilities.equal(
                    this.sectionOutlineStroke, that.sectionOutlineStroke)
            && ObjectUtilities.equal(
                    this.sectionOutlineStrokeMap,
                    that.sectionOutlineStrokeMap)
            && ObjectUtilities.equal(
                    this.baseSectionOutlineStroke,
                    that.baseSectionOutlineStroke);
}

private boolean hasEqualShadowAndExplodeSettings(PiePlot that) {
    return PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && this.shadowXOffset == that.shadowXOffset
            && this.shadowYOffset == that.shadowYOffset
            && ObjectUtilities.equal(
                    this.explodePercentages, that.explodePercentages);
}

private boolean hasEqualLabelSettings(PiePlot that) {
    return hasEqualLabelAppearance(that)
            && hasEqualLabelLayout(that)
            && hasEqualLabelLinkSettings(that);
}

private boolean hasEqualLabelAppearance(PiePlot that) {
    return ObjectUtilities.equal(this.labelGenerator, that.labelGenerator)
            && ObjectUtilities.equal(this.labelFont, that.labelFont)
            && PaintUtilities.equal(this.labelPaint, that.labelPaint)
            && PaintUtilities.equal(
                    this.labelBackgroundPaint, that.labelBackgroundPaint)
            && PaintUtilities.equal(
                    this.labelOutlinePaint, that.labelOutlinePaint)
            && ObjectUtilities.equal(
                    this.labelOutlineStroke, that.labelOutlineStroke)
            && PaintUtilities.equal(
                    this.labelShadowPaint, that.labelShadowPaint);
}

private boolean hasEqualLabelLayout(PiePlot that) {
    return this.simpleLabels == that.simpleLabels
            && this.simpleLabelOffset.equals(that.simpleLabelOffset)
            && this.labelPadding.equals(that.labelPadding)
            && this.maximumLabelWidth == that.maximumLabelWidth
            && this.labelGap == that.labelGap;
}

private boolean hasEqualLabelLinkSettings(PiePlot that) {
    return this.labelLinkMargin == that.labelLinkMargin
            && this.labelLinksVisible == that.labelLinksVisible
            && this.labelLinkStyle.equals(that.labelLinkStyle)
            && PaintUtilities.equal(
                    this.labelLinkPaint, that.labelLinkPaint)
            && ObjectUtilities.equal(
                    this.labelLinkStroke, that.labelLinkStroke);
}

private boolean hasEqualGeneratorSettings(PiePlot that) {
    return ObjectUtilities.equal(
                    this.toolTipGenerator, that.toolTipGenerator)
            && ObjectUtilities.equal(this.urlGenerator, that.urlGenerator)
            && this.minimumArcAngleToDraw == that.minimumArcAngleToDraw;
}

private boolean hasEqualLegendSettings(PiePlot that) {
    return ShapeUtilities.equal(this.legendItemShape, that.legendItemShape)
            && ObjectUtilities.equal(
                    this.legendLabelGenerator,
                    that.legendLabelGenerator)
            && ObjectUtilities.equal(
                    this.legendLabelToolTipGenerator,
                    that.legendLabelToolTipGenerator)
            && ObjectUtilities.equal(
                    this.legendLabelURLGenerator,
                    that.legendLabelURLGenerator);
}

private boolean hasEqualAutoPopulateSettings(PiePlot that) {
    return this.autoPopulateSectionPaint
                    == that.autoPopulateSectionPaint
            && this.autoPopulateSectionOutlinePaint
                    == that.autoPopulateSectionOutlinePaint
            && this.autoPopulateSectionOutlineStroke
                    == that.autoPopulateSectionOutlineStroke;
}