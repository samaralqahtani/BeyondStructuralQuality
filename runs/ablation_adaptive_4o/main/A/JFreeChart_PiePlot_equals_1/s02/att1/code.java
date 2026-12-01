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
           areEqual(this.sectionPaint, that.sectionPaint) &&
           areEqual(this.sectionPaintMap, that.sectionPaintMap) &&
           areEqual(this.baseSectionPaint, that.baseSectionPaint) &&
           this.sectionOutlinesVisible == that.sectionOutlinesVisible &&
           areEqual(this.sectionOutlinePaint, that.sectionOutlinePaint) &&
           areEqual(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap) &&
           areEqual(this.baseSectionOutlinePaint, that.baseSectionOutlinePaint) &&
           areEqual(this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           areEqual(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           areEqual(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           areEqual(this.shadowPaint, that.shadowPaint) &&
           this.shadowXOffset == that.shadowXOffset &&
           this.shadowYOffset == that.shadowYOffset &&
           areEqual(this.explodePercentages, that.explodePercentages) &&
           areEqual(this.labelGenerator, that.labelGenerator) &&
           areEqual(this.labelFont, that.labelFont) &&
           areEqual(this.labelPaint, that.labelPaint) &&
           areEqual(this.labelBackgroundPaint, that.labelBackgroundPaint) &&
           areEqual(this.labelOutlinePaint, that.labelOutlinePaint) &&
           areEqual(this.labelOutlineStroke, that.labelOutlineStroke) &&
           areEqual(this.labelShadowPaint, that.labelShadowPaint) &&
           this.simpleLabels == that.simpleLabels &&
           areEqual(this.simpleLabelOffset, that.simpleLabelOffset) &&
           areEqual(this.labelPadding, that.labelPadding) &&
           this.maximumLabelWidth == that.maximumLabelWidth &&
           this.labelGap == that.labelGap &&
           this.labelLinkMargin == that.labelLinkMargin &&
           this.labelLinksVisible == that.labelLinksVisible &&
           areEqual(this.labelLinkStyle, that.labelLinkStyle) &&
           areEqual(this.labelLinkPaint, that.labelLinkPaint) &&
           areEqual(this.labelLinkStroke, that.labelLinkStroke) &&
           areEqual(this.toolTipGenerator, that.toolTipGenerator) &&
           areEqual(this.urlGenerator, that.urlGenerator) &&
           this.minimumArcAngleToDraw == that.minimumArcAngleToDraw &&
           areEqual(this.legendItemShape, that.legendItemShape) &&
           areEqual(this.legendLabelGenerator, that.legendLabelGenerator) &&
           areEqual(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           areEqual(this.legendLabelURLGenerator, that.legendLabelURLGenerator) &&
           this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}

private boolean areEqual(Object o1, Object o2) {
    return ObjectUtilities.equal(o1, o2);
}