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
    
    // Compare primitive and simple fields
    if (!compareSimpleFields(that)) {
        return false;
    }
    
    // Compare paint fields
    if (!comparePaintFields(that)) {
        return false;
    }
    
    // Compare object fields
    if (!compareObjectFields(that)) {
        return false;
    }
    
    // Compare label-related fields
    if (!compareLabelFields(that)) {
        return false;
    }
    
    // Compare legend-related fields
    if (!compareLegendFields(that)) {
        return false;
    }
    
    // Compare auto-populate flags
    if (!compareAutoPopulateFlags(that)) {
        return false;
    }
    
    return true;
}

private boolean compareSimpleFields(PiePlot that) {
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
           this.maximumLabelWidth == that.maximumLabelWidth &&
           this.labelGap == that.labelGap &&
           this.labelLinkMargin == that.labelLinkMargin &&
           this.labelLinksVisible == that.labelLinksVisible &&
           this.minimumArcAngleToDraw == that.minimumArcAngleToDraw;
}

private boolean comparePaintFields(PiePlot that) {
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

private boolean compareObjectFields(PiePlot that) {
    return ObjectUtilities.equal(this.sectionPaintMap, that.sectionPaintMap) &&
           ObjectUtilities.equal(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap) &&
           ObjectUtilities.equal(this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           ObjectUtilities.equal(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           ObjectUtilities.equal(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           ObjectUtilities.equal(this.explodePercentages, that.explodePercentages) &&
           ObjectUtilities.equal(this.labelGenerator, that.labelGenerator) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           ObjectUtilities.equal(this.labelOutlineStroke, that.labelOutlineStroke) &&
           ObjectUtilities.equal(this.labelLinkStroke, that.labelLinkStroke) &&
           ObjectUtilities.equal(this.toolTipGenerator, that.toolTipGenerator) &&
           ObjectUtilities.equal(this.urlGenerator, that.urlGenerator);
}

private boolean compareLabelFields(PiePlot that) {
    return this.simpleLabels == that.simpleLabels &&
           this.simpleLabelOffset.equals(that.simpleLabelOffset) &&
           this.labelPadding.equals(that.labelPadding) &&
           this.labelLinkStyle.equals(that.labelLinkStyle);
}

private boolean compareLegendFields(PiePlot that) {
    return ShapeUtilities.equal(this.legendItemShape, that.legendItemShape) &&
           ObjectUtilities.equal(this.legendLabelGenerator, that.legendLabelGenerator) &&
           ObjectUtilities.equal(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           ObjectUtilities.equal(this.legendLabelURLGenerator, that.legendLabelURLGenerator);
}

private boolean compareAutoPopulateFlags(PiePlot that) {
    return this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}