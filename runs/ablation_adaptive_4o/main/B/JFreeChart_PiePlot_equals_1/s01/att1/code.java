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

    return this.pieIndex == that.pieIndex &&
           Double.compare(this.interiorGap, that.interiorGap) == 0 &&
           this.circular == that.circular &&
           Double.compare(this.startAngle, that.startAngle) == 0 &&
           this.direction == that.direction &&
           this.ignoreZeroValues == that.ignoreZeroValues &&
           this.ignoreNullValues == that.ignoreNullValues &&
           comparePaint(this.sectionPaint, that.sectionPaint) &&
           compareObjects(this.sectionPaintMap, that.sectionPaintMap) &&
           comparePaint(this.baseSectionPaint, that.baseSectionPaint) &&
           this.sectionOutlinesVisible == that.sectionOutlinesVisible &&
           comparePaint(this.sectionOutlinePaint, that.sectionOutlinePaint) &&
           compareObjects(this.sectionOutlinePaintMap, that.sectionOutlinePaintMap) &&
           comparePaint(this.baseSectionOutlinePaint, that.baseSectionOutlinePaint) &&
           compareObjects(this.sectionOutlineStroke, that.sectionOutlineStroke) &&
           compareObjects(this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap) &&
           compareObjects(this.baseSectionOutlineStroke, that.baseSectionOutlineStroke) &&
           comparePaint(this.shadowPaint, that.shadowPaint) &&
           Double.compare(this.shadowXOffset, that.shadowXOffset) == 0 &&
           Double.compare(this.shadowYOffset, that.shadowYOffset) == 0 &&
           compareObjects(this.explodePercentages, that.explodePercentages) &&
           compareObjects(this.labelGenerator, that.labelGenerator) &&
           compareObjects(this.labelFont, that.labelFont) &&
           comparePaint(this.labelPaint, that.labelPaint) &&
           comparePaint(this.labelBackgroundPaint, that.labelBackgroundPaint) &&
           comparePaint(this.labelOutlinePaint, that.labelOutlinePaint) &&
           compareObjects(this.labelOutlineStroke, that.labelOutlineStroke) &&
           comparePaint(this.labelShadowPaint, that.labelShadowPaint) &&
           this.simpleLabels == that.simpleLabels &&
           compareObjects(this.simpleLabelOffset, that.simpleLabelOffset) &&
           compareObjects(this.labelPadding, that.labelPadding) &&
           Double.compare(this.maximumLabelWidth, that.maximumLabelWidth) == 0 &&
           Double.compare(this.labelGap, that.labelGap) == 0 &&
           Double.compare(this.labelLinkMargin, that.labelLinkMargin) == 0 &&
           this.labelLinksVisible == that.labelLinksVisible &&
           compareObjects(this.labelLinkStyle, that.labelLinkStyle) &&
           comparePaint(this.labelLinkPaint, that.labelLinkPaint) &&
           compareObjects(this.labelLinkStroke, that.labelLinkStroke) &&
           compareObjects(this.toolTipGenerator, that.toolTipGenerator) &&
           compareObjects(this.urlGenerator, that.urlGenerator) &&
           Double.compare(this.minimumArcAngleToDraw, that.minimumArcAngleToDraw) == 0 &&
           compareShapes(this.legendItemShape, that.legendItemShape) &&
           compareObjects(this.legendLabelGenerator, that.legendLabelGenerator) &&
           compareObjects(this.legendLabelToolTipGenerator, that.legendLabelToolTipGenerator) &&
           compareObjects(this.legendLabelURLGenerator, that.legendLabelURLGenerator) &&
           this.autoPopulateSectionPaint == that.autoPopulateSectionPaint &&
           this.autoPopulateSectionOutlinePaint == that.autoPopulateSectionOutlinePaint &&
           this.autoPopulateSectionOutlineStroke == that.autoPopulateSectionOutlineStroke;
}

private boolean comparePaint(Paint p1, Paint p2) {
    return PaintUtilities.equal(p1, p2);
}

private boolean compareObjects(Object o1, Object o2) {
    return ObjectUtilities.equal(o1, o2);
}

private boolean compareShapes(Shape s1, Shape s2) {
    return ShapeUtilities.equal(s1, s2);
}