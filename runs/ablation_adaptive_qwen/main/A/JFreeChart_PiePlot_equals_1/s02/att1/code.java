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
    
    // Check primitive fields
    if (!arePrimitiveFieldsEqual(that)) {
        return false;
    }
    
    // Check paint fields
    if (!arePaintFieldsEqual(that)) {
        return false;
    }
    
    // Check stroke fields
    if (!areStrokeFieldsEqual(that)) {
        return false;
    }
    
    // Check label fields
    if (!areLabelFieldsEqual(that)) {
        return false;
    }
    
    // Check legend fields
    if (!areLegendFieldsEqual(that)) {
        return false;
    }
    
    // Check auto-populate fields
    if (!areAutoPopulateFieldsEqual(that)) {
        return false;
    }
    
    return true;
}

private boolean arePrimitiveFieldsEqual(PiePlot that) {
    return this.pieIndex == that.pieIndex &&
           this.interiorGap == that.interiorGap &&
           this.circular == that.circular &&
           this.startAngle == that.startAngle &&
           this.direction == that.direction &&
           this.ignoreZeroValues == that.ignoreZeroValues &&
           this.ignoreNullValues == that.ignoreNullValues &&
           this.sectionOutlinesVisible == that.sectionOutlinesVisible &&
           this.shadowXOffset == that.shadowXOffset &&
           this.shadowYOffset == that.shadowYOffset &&
           this.simpleLabels == that.simpleLabels &&
           this.maximumLabelWidth == that.maximumLabelWidth &&
           this.labelGap == that.labelGap &&
           this.labelLinkMargin == that.labelLinkMargin &&
           this.labelLinksVisible == that.labelLinksVisible &&
           this.minimumArcAngleToDraw == that.minimumArcAngleToDraw;
}

private boolean arePaintFieldsEqual(PiePlot that) {
    return PaintUtilities.equal(this.sectionPaint, that.sectionPaint) &&
           PaintUtilities.equal(this.baseSectionPaint, that.baseSectionPaint) &&
           PaintUtilities.equal(this.sectionOutlinePaint, that.sectionOutlinePaint) &&
           PaintUtilities.equal(this.baseSectionOutlinePaint, that.baseSectionOutlinePaint) &&
           PaintUtilities.equal(this.shadowPaint, that.shadowPaint) &&
           PaintUtilities.equal(this.labelPaint, that.labelPaint) &&
           PaintUtilities.equal(this.labelBackgroundPaint, that.labelBackgroundPaint) &&
           PaintUtilities.equal(this.labelOutlinePaint, that.labelOutlinePaint) &&
           PaintUtilities.equal(this.labelShadowPaint, that.labelShadowPaint) &&
           PaintUtilities.equal(this.labelLinkPaint, that.labelLinkPaint);
}

private boolean areStrokeFieldsEqual(PiePlot that) {
    return ObjectUtilities.equal(this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           ObjectUtilities.equal(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           ObjectUtilities.equal(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           ObjectUtilities.equal(this.labelOutlineStroke, that.labelOutlineStroke) &&
           ObjectUtilities.equal(this.labelLinkStroke, that.labelLinkStroke);
}

private boolean areLabelFieldsEqual(PiePlot that) {
    return ObjectUtilities.equal(this.explodePercentages, that.explodePercentages) &&
           ObjectUtilities.equal(this.labelGenerator, that.labelGenerator) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           this.simpleLabelOffset.equals(that.simpleLabelOffset) &&
           this.labelPadding.equals(that.labelPadding) &&
           this.labelLinkStyle.equals(that.labelLinkStyle);
}

private boolean areLegendFieldsEqual(PiePlot that) {
    return ShapeUtilities.equal(this.legendItemShape, that.legendItemShape) &&
           ObjectUtilities.equal(this.legendLabelGenerator, that.legendLabelGenerator) &&
           ObjectUtilities.equal(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           ObjectUtilities.equal(this.legendLabelURLGenerator, that.legendLabelURLGenerator);
}

private boolean areAutoPopulateFieldsEqual(PiePlot that) {
    return this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}