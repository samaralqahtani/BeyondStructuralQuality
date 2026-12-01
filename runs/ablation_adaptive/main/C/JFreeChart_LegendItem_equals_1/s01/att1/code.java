public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof LegendItem)) {
        return false;
    }
    LegendItem that = (LegendItem) obj;
    return isSameDatasetIndex(that)
            && isSameSeries(that)
            && isSameLabel(that)
            && isSameAttributedLabel(that)
            && isSameDescription(that)
            && isSameShapeVisible(that)
            && isSameShape(that)
            && isSameShapeFilled(that)
            && isSameFillPaint(that)
            && isSameFillPaintTransformer(that)
            && isSameShapeOutlineVisible(that)
            && isSameOutlineStroke(that)
            && isSameOutlinePaint(that)
            && isSameLineVisible(that)
            && isSameLine(that)
            && isSameLineStroke(that)
            && isSameLinePaint(that)
            && isSameLabelFont(that)
            && isSameLabelPaint(that);
}

private boolean isSameDatasetIndex(LegendItem that) {
    return this.datasetIndex == that.datasetIndex;
}

private boolean isSameSeries(LegendItem that) {
    return this.series == that.series;
}

private boolean isSameLabel(LegendItem that) {
    return this.label.equals(that.label);
}

private boolean isSameAttributedLabel(LegendItem that) {
    return AttributedStringUtilities.equal(this.attributedLabel, that.attributedLabel);
}

private boolean isSameDescription(LegendItem that) {
    return ObjectUtilities.equal(this.description, that.description);
}

private boolean isSameShapeVisible(LegendItem that) {
    return this.shapeVisible == that.shapeVisible;
}

private boolean isSameShape(LegendItem that) {
    return ShapeUtilities.equal(this.shape, that.shape);
}

private boolean isSameShapeFilled(LegendItem that) {
    return this.shapeFilled == that.shapeFilled;
}

private boolean isSameFillPaint(LegendItem that) {
    return PaintUtilities.equal(this.fillPaint, that.fillPaint);
}

private boolean isSameFillPaintTransformer(LegendItem that) {
    return ObjectUtilities.equal(this.fillPaintTransformer, that.fillPaintTransformer);
}

private boolean isSameShapeOutlineVisible(LegendItem that) {
    return this.shapeOutlineVisible == that.shapeOutlineVisible;
}

private boolean isSameOutlineStroke(LegendItem that) {
    return this.outlineStroke.equals(that.outlineStroke);
}

private boolean isSameOutlinePaint(LegendItem that) {
    return PaintUtilities.equal(this.outlinePaint, that.outlinePaint);
}

private boolean isSameLineVisible(LegendItem that) {
    return this.lineVisible == that.lineVisible;
}

private boolean isSameLine(LegendItem that) {
    return ShapeUtilities.equal(this.line, that.line);
}

private boolean isSameLineStroke(LegendItem that) {
    return this.lineStroke.equals(that.lineStroke);
}

private boolean isSameLinePaint(LegendItem that) {
    return PaintUtilities.equal(this.linePaint, that.linePaint);
}

private boolean isSameLabelFont(LegendItem that) {
    return ObjectUtilities.equal(this.labelFont, that.labelFont);
}

private boolean isSameLabelPaint(LegendItem that) {
    return PaintUtilities.equal(this.labelPaint, that.labelPaint);
}