public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof LegendItem)) {
        return false;
    }
    LegendItem that = (LegendItem) obj;
    return isDatasetIndexEqual(that)
            && isSeriesEqual(that)
            && isLabelEqual(that)
            && isAttributedLabelEqual(that)
            && isDescriptionEqual(that)
            && isShapeVisibleEqual(that)
            && isShapeEqual(that)
            && isShapeFilledEqual(that)
            && isFillPaintEqual(that)
            && isFillPaintTransformerEqual(that)
            && isShapeOutlineVisibleEqual(that)
            && isOutlineStrokeEqual(that)
            && isOutlinePaintEqual(that)
            && isLineVisibleEqual(that)
            && isLineEqual(that)
            && isLineStrokeEqual(that)
            && isLinePaintEqual(that)
            && isLabelFontEqual(that)
            && isLabelPaintEqual(that);
}

private boolean isDatasetIndexEqual(LegendItem that) {
    return this.datasetIndex == that.datasetIndex;
}

private boolean isSeriesEqual(LegendItem that) {
    return this.series == that.series;
}

private boolean isLabelEqual(LegendItem that) {
    return this.label.equals(that.label);
}

private boolean isAttributedLabelEqual(LegendItem that) {
    return AttributedStringUtilities.equal(this.attributedLabel, that.attributedLabel);
}

private boolean isDescriptionEqual(LegendItem that) {
    return ObjectUtilities.equal(this.description, that.description);
}

private boolean isShapeVisibleEqual(LegendItem that) {
    return this.shapeVisible == that.shapeVisible;
}

private boolean isShapeEqual(LegendItem that) {
    return ShapeUtilities.equal(this.shape, that.shape);
}

private boolean isShapeFilledEqual(LegendItem that) {
    return this.shapeFilled == that.shapeFilled;
}

private boolean isFillPaintEqual(LegendItem that) {
    return PaintUtilities.equal(this.fillPaint, that.fillPaint);
}

private boolean isFillPaintTransformerEqual(LegendItem that) {
    return ObjectUtilities.equal(this.fillPaintTransformer, that.fillPaintTransformer);
}

private boolean isShapeOutlineVisibleEqual(LegendItem that) {
    return this.shapeOutlineVisible == that.shapeOutlineVisible;
}

private boolean isOutlineStrokeEqual(LegendItem that) {
    return this.outlineStroke.equals(that.outlineStroke);
}

private boolean isOutlinePaintEqual(LegendItem that) {
    return PaintUtilities.equal(this.outlinePaint, that.outlinePaint);
}

private boolean isLineVisibleEqual(LegendItem that) {
    return this.lineVisible == that.lineVisible;
}

private boolean isLineEqual(LegendItem that) {
    return ShapeUtilities.equal(this.line, that.line);
}

private boolean isLineStrokeEqual(LegendItem that) {
    return this.lineStroke.equals(that.lineStroke);
}

private boolean isLinePaintEqual(LegendItem that) {
    return PaintUtilities.equal(this.linePaint, that.linePaint);
}

private boolean isLabelFontEqual(LegendItem that) {
    return ObjectUtilities.equal(this.labelFont, that.labelFont);
}

private boolean isLabelPaintEqual(LegendItem that) {
    return PaintUtilities.equal(this.labelPaint, that.labelPaint);
}