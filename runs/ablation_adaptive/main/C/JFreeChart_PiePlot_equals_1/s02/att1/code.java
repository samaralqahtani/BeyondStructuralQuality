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
           isEqual(this.sectionPaint, that.sectionPaint) &&
           isEqual(this.sectionPaintMap, that.sectionPaintMap) &&
           isEqual(this.baseSectionPaint, that.baseSectionPaint) &&
           this.sectionOutlinesVisible == that.sectionOutlinesVisible &&
           isEqual(this.sectionOutlinePaint, that.sectionOutlinePaint) &&
           isEqual(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap) &&
           isEqual(this.baseSectionOutlinePaint, that.baseSectionOutlinePaint) &&
           isEqual(this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           isEqual(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           isEqual(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           isEqual(this.shadowPaint, that.shadowPaint) &&
           this.shadowXOffset == that.shadowXOffset &&
           this.shadowYOffset == that.shadowYOffset &&
           isEqual(this.explodePercentages, that.explodePercentages) &&
           isEqual(this.labelGenerator, that.labelGenerator) &&
           isEqual(this.labelFont, that.labelFont) &&
           isEqual(this.labelPaint, that.labelPaint) &&
           isEqual(this.labelBackgroundPaint, that.labelBackgroundPaint) &&
           isEqual(this.labelOutlinePaint, that.labelOutlinePaint) &&
           isEqual(this.labelOutlineStroke, that.labelOutlineStroke) &&
           isEqual(this.labelShadowPaint, that.labelShadowPaint) &&
           this.simpleLabels == that.simpleLabels &&
           this.simpleLabelOffset.equals(that.simpleLabelOffset) &&
           this.labelPadding.equals(that.labelPadding) &&
           this.maximumLabelWidth == that.maximumLabelWidth &&
           this.labelGap == that.labelGap &&
           this.labelLinkMargin == that.labelLinkMargin &&
           this.labelLinksVisible == that.labelLinksVisible &&
           this.labelLinkStyle.equals(that.labelLinkStyle) &&
           isEqual(this.labelLinkPaint, that.labelLinkPaint) &&
           isEqual(this.labelLinkStroke, that.labelLinkStroke) &&
           isEqual(this.toolTipGenerator, that.toolTipGenerator) &&
           isEqual(this.urlGenerator, that.urlGenerator) &&
           this.minimumArcAngleToDraw == that.minimumArcAngleToDraw &&
           isEqual(this.legendItemShape, that.legendItemShape) &&
           isEqual(this.legendLabelGenerator, that.legendLabelGenerator) &&
           isEqual(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           isEqual(this.legendLabelURLGenerator, that.legendLabelURLGenerator) &&
           this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}

private boolean isEqual(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}