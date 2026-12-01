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
    
    // Check primitive and simple object fields
    if (!areSimpleFieldsEqual(that)) {
        return false;
    }
    
    // Check Paint utilities fields
    if (!arePaintFieldsEqual(that)) {
        return false;
    }
    
    // Check Object utilities fields
    if (!areObjectFieldsEqual(that)) {
        return false;
    }
    
    // Check remaining fields
    if (!areOtherFieldsEqual(that)) {
        return false;
    }
    
    return true;
}

private boolean areSimpleFieldsEqual(PiePlot that) {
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
           this.minimumArcAngleToDraw == that.minimumArcAngleToDraw &&
           this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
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

private boolean areObjectFieldsEqual(PiePlot that) {
    return ObjectUtilities.equal(this.sectionPaintMap, that.sectionPaintMap) &&
           ObjectUtilities.equal(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap) &&
           ObjectUtilities.equal(this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           ObjectUtilities.equal(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           ObjectUtilities.equal(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           ObjectUtilities.equal(this.explodePercentages, that.explodePercentages) &&
           ObjectUtilities.equal(this.labelGenerator, that.labelGenerator) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           ObjectUtilities.equal(this.labelOutlineStroke, that.labelOutlineStroke) &&
           ObjectUtilities.equal(this.toolTipGenerator, that.toolTipGenerator) &&
           ObjectUtilities.equal(this.urlGenerator, that.urlGenerator) &&
           ObjectUtilities.equal(this.legendLabelGenerator, that.legendLabelGenerator) &&
           ObjectUtilities.equal(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           ObjectUtilities.equal(this.legendLabelURLGenerator, that.legendLabelURLGenerator);
}

private boolean areOtherFieldsEqual(PiePlot that) {
    return this.simpleLabelOffset.equals(that.simpleLabelOffset) &&
           this.labelPadding.equals(that.labelPadding) &&
           this.labelLinkStyle.equals(that.labelLinkStyle) &&
           ShapeUtilities.equal(this.legendItemShape, that.legendItemShape);
}