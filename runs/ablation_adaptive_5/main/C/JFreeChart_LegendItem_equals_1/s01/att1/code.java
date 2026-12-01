public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof LegendItem)) {
        return false;
    }

    LegendItem that = (LegendItem) obj;
    return hasEqualSeriesAttributes(that)
            && hasEqualShapeAttributes(that)
            && hasEqualOutlineAttributes(that)
            && hasEqualLineAttributes(that)
            && hasEqualLabelAttributes(that);
}

private boolean hasEqualSeriesAttributes(LegendItem that) {
    return this.datasetIndex == that.datasetIndex
            && this.series == that.series
            && this.label.equals(that.label)
            && AttributedStringUtilities.equal(
                    this.attributedLabel, that.attributedLabel)
            && ObjectUtilities.equal(this.description, that.description);
}

private boolean hasEqualShapeAttributes(LegendItem that) {
    return this.shapeVisible == that.shapeVisible
            && ShapeUtilities.equal(this.shape, that.shape)
            && this.shapeFilled == that.shapeFilled
            && PaintUtilities.equal(this.fillPaint, that.fillPaint)
            && ObjectUtilities.equal(
                    this.fillPaintTransformer, that.fillPaintTransformer);
}

private boolean hasEqualOutlineAttributes(LegendItem that) {
    return this.shapeOutlineVisible == that.shapeOutlineVisible
            && this.outlineStroke.equals(that.outlineStroke)
            && PaintUtilities.equal(this.outlinePaint, that.outlinePaint);
}

private boolean hasEqualLineAttributes(LegendItem that) {
    return this.lineVisible == that.lineVisible
            && ShapeUtilities.equal(this.line, that.line)
            && this.lineStroke.equals(that.lineStroke)
            && PaintUtilities.equal(this.linePaint, that.linePaint);
}

private boolean hasEqualLabelAttributes(LegendItem that) {
    return ObjectUtilities.equal(this.labelFont, that.labelFont)
            && PaintUtilities.equal(this.labelPaint, that.labelPaint);
}