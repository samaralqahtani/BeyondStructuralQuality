@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof PiePlot) || !super.equals(obj)) {
        return false;
    }
    PiePlot that = (PiePlot) obj;

    return this.pieIndex == that.pieIndex &&
           this.interiorGap == that.interiorGap &&
           this.circular == that.circular &&
           this.startAngle == that.startAngle &&
           this.direction == that.direction &&
           this.ignoreZeroValues == that.ignoreZeroValues &&
           this.ignoreNullValues == that.ignoreNullValues &&
           areEqual(PaintUtilities::equal, this.sectionPaint, that.sectionPaint) &&
           areEqual(ObjectUtilities::equal, this.sectionPaintMap, that.sectionPaintMap) &&
           areEqual(PaintUtilities::equal, this.baseSectionPaint, that.baseSectionPaint) &&
           this.sectionOutlinesVisible == that.sectionOutlinesVisible &&
           areEqual(PaintUtilities::equal, this.sectionOutlinePaint, that.sectionOutlinePaint) &&
           areEqual(ObjectUtilities::equal, this.sectionOutlinePaintMap, that.sectionOutlinePaintMap) &&
           areEqual(PaintUtilities::equal, this.baseSectionOutlinePaint, that.baseSectionOutlinePaint) &&
           areEqual(ObjectUtilities::equal, this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           areEqual(ObjectUtilities::equal, this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           areEqual(ObjectUtilities::equal, this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           areEqual(PaintUtilities::equal, this.shadowPaint, that.shadowPaint) &&
           this.shadowXOffset == that.shadowXOffset &&
           this.shadowYOffset == that.shadowYOffset &&
           areEqual(ObjectUtilities::equal, this.explodePercentages, that.explodePercentages) &&
           areEqual(ObjectUtilities::equal, this.labelGenerator, that.labelGenerator) &&
           areEqual(ObjectUtilities::equal, this.labelFont, that.labelFont) &&
           areEqual(PaintUtilities::equal, this.labelPaint, that.labelPaint) &&
           areEqual(PaintUtilities::equal, this.labelBackgroundPaint, that.labelBackgroundPaint) &&
           areEqual(PaintUtilities::equal, this.labelOutlinePaint, that.labelOutlinePaint) &&
           areEqual(ObjectUtilities::equal, this.labelOutlineStroke, that.labelOutlineStroke) &&
           areEqual(PaintUtilities::equal, this.labelShadowPaint, that.labelShadowPaint) &&
           this.simpleLabels == that.simpleLabels &&
           areEqual(Object::equals, this.simpleLabelOffset, that.simpleLabelOffset) &&
           areEqual(Object::equals, this.labelPadding, that.labelPadding) &&
           this.maximumLabelWidth == that.maximumLabelWidth &&
           this.labelGap == that.labelGap &&
           this.labelLinkMargin == that.labelLinkMargin &&
           this.labelLinksVisible == that.labelLinksVisible &&
           areEqual(Object::equals, this.labelLinkStyle, that.labelLinkStyle) &&
           areEqual(PaintUtilities::equal, this.labelLinkPaint, that.labelLinkPaint) &&
           areEqual(ObjectUtilities::equal, this.labelLinkStroke, that.labelLinkStroke) &&
           areEqual(ObjectUtilities::equal, this.toolTipGenerator, that.toolTipGenerator) &&
           areEqual(ObjectUtilities::equal, this.urlGenerator, that.urlGenerator) &&
           this.minimumArcAngleToDraw == that.minimumArcAngleToDraw &&
           areEqual(ShapeUtilities::equal, this.legendItemShape, that.legendItemShape) &&
           areEqual(ObjectUtilities::equal, this.legendLabelGenerator, that.legendLabelGenerator) &&
           areEqual(ObjectUtilities::equal, this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           areEqual(ObjectUtilities::equal, this.legendLabelURLGenerator, that.legendLabelURLGenerator) &&
           this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}

private <T> boolean areEqual(BiFunction<T, T, Boolean> comparator, T a, T b) {
    return comparator.apply(a, b);
}