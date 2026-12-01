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
    if (!hasSameGeneralAttributes(that)) {
        return false;
    }
    if (!hasSameSectionAttributes(that)) {
        return false;
    }
    if (!hasSameShadowAndExplodeAttributes(that)) {
        return false;
    }
    if (!hasSameLabelAttributes(that)) {
        return false;
    }
    if (!hasSameGeneratorAttributes(that)) {
        return false;
    }
    return hasSameRemainingAttributes(that);
}

private boolean hasSameGeneralAttributes(PiePlot that) {
    return this.pieIndex == that.pieIndex
            && this.interiorGap == that.interiorGap
            && this.circular == that.circular
            && this.startAngle == that.startAngle
            && this.direction == that.direction
            && this.ignoreZeroValues == that.ignoreZeroValues
            && this.ignoreNullValues == that.ignoreNullValues;
}

private boolean hasSameSectionAttributes(PiePlot that) {
    if (!PaintUtilities.equal(this.sectionPaint, that.sectionPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.sectionPaintMap, that.sectionPaintMap)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.baseSectionPaint, that.baseSectionPaint)) {
        return false;
    }
    if (this.sectionOutlinesVisible != that.sectionOutlinesVisible) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.sectionOutlinePaint, that.sectionOutlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.sectionOutlinePaintMap, that.sectionOutlinePaintMap)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.baseSectionOutlinePaint, that.baseSectionOutlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.sectionOutlineStroke, that.sectionOutlineStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.sectionOutlineStrokeMap, that.sectionOutlineStrokeMap)) {
        return false;
    }
    return ObjectUtilities.equal(
            this.baseSectionOutlineStroke, that.baseSectionOutlineStroke);
}

private boolean hasSameShadowAndExplodeAttributes(PiePlot that) {
    return PaintUtilities.equal(this.shadowPaint, that.shadowPaint)
            && this.shadowXOffset == that.shadowXOffset
            && this.shadowYOffset == that.shadowYOffset
            && ObjectUtilities.equal(
                    this.explodePercentages, that.explodePercentages);
}

private boolean hasSameLabelAttributes(PiePlot that) {
    if (!ObjectUtilities.equal(this.labelGenerator, that.labelGenerator)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.labelFont, that.labelFont)) {
        return false;
    }
    if (!PaintUtilities.equal(this.labelPaint, that.labelPaint)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.labelBackgroundPaint, that.labelBackgroundPaint)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.labelOutlinePaint, that.labelOutlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.labelOutlineStroke, that.labelOutlineStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.labelShadowPaint, that.labelShadowPaint)) {
        return false;
    }
    if (this.simpleLabels != that.simpleLabels) {
        return false;
    }
    if (!this.simpleLabelOffset.equals(that.simpleLabelOffset)) {
        return false;
    }
    if (!this.labelPadding.equals(that.labelPadding)) {
        return false;
    }
    if (this.maximumLabelWidth != that.maximumLabelWidth) {
        return false;
    }
    if (this.labelGap != that.labelGap) {
        return false;
    }
    if (this.labelLinkMargin != that.labelLinkMargin) {
        return false;
    }
    if (this.labelLinksVisible != that.labelLinksVisible) {
        return false;
    }
    if (!this.labelLinkStyle.equals(that.labelLinkStyle)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.labelLinkPaint, that.labelLinkPaint)) {
        return false;
    }
    return ObjectUtilities.equal(
            this.labelLinkStroke, that.labelLinkStroke);
}

private boolean hasSameGeneratorAttributes(PiePlot that) {
    return ObjectUtilities.equal(
                    this.toolTipGenerator, that.toolTipGenerator)
            && ObjectUtilities.equal(this.urlGenerator, that.urlGenerator);
}

private boolean hasSameRemainingAttributes(PiePlot that) {
    if (this.minimumArcAngleToDraw != that.minimumArcAngleToDraw) {
        return false;
    }
    if (!ShapeUtilities.equal(this.legendItemShape, that.legendItemShape)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.legendLabelGenerator, that.legendLabelGenerator)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.legendLabelToolTipGenerator,
            that.legendLabelToolTipGenerator)) {
        return false;
    }
    if (!ObjectUtilities.equal(
            this.legendLabelURLGenerator, that.legendLabelURLGenerator)) {
        return false;
    }
    return this.autoPopulateSectionPaint
                == that.autoPopulateSectionPaint
            && this.autoPopulateSectionOutlinePaint
                == that.autoPopulateSectionOutlinePaint
            && this.autoPopulateSectionOutlineStroke
                == that.autoPopulateSectionOutlineStroke;
}