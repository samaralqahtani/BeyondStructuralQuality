public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof LegendItem)) {
        return false;
    }

    LegendItem that = (LegendItem) obj;
    return hasEqualLabelData(that)
            && hasEqualShapeData(that)
            && hasEqualLineData(that)
            && hasEqualLabelStyle(that);
}

private boolean hasEqualLabelData(LegendItem that) {
    return this.datasetIndex == that.datasetIndex
            && this.series == that.series
            && this.label.equals(that.label)
            && AttributedStringUtilities.equal(
                    this.attributedLabel, that.attributedLabel)
            && ObjectUtilities.equal(this.description, that.description);
}

private boolean hasEqualShapeData(LegendItem that) {
    return this.shapeVisible == that.shapeVisible
            && ShapeUtilities.equal(this.shape, that.shape)
            && this.shapeFilled == that.shapeFilled
            && PaintUtilities.equal(this.fillPaint, that.fillPaint)
            && ObjectUtilities.equal(
                    this.fillPaintTransformer, that.fillPaintTransformer)
            && this.shapeOutlineVisible == that.shapeOutlineVisible
            && this.outlineStroke.equals(that.outlineStroke)
            && PaintUtilities.equal(this.outlinePaint, that.outlinePaint);
}

private boolean hasEqualLineData(LegendItem that) {
    return this.lineVisible == that.lineVisible
            && ShapeUtilities.equal(this.line, that.line)
            && this.lineStroke.equals(that.lineStroke)
            && PaintUtilities.equal(this.linePaint, that.linePaint);
}

private boolean hasEqualLabelStyle(LegendItem that) {
    return ObjectUtilities.equal(this.labelFont, that.labelFont)
            && PaintUtilities.equal(this.labelPaint, that.labelPaint);
}