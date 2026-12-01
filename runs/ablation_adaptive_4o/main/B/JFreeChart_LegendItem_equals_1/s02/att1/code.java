public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof LegendItem)) {
        return false;
    }
    LegendItem that = (LegendItem) obj;

    return this.datasetIndex == that.datasetIndex &&
           this.series == that.series &&
           this.shapeVisible == that.shapeVisible &&
           this.shapeFilled == that.shapeFilled &&
           this.shapeOutlineVisible == that.shapeOutlineVisible &&
           this.lineVisible == that.lineVisible &&
           isEqual(this.label, that.label) &&
           AttributedStringUtilities.equal(this.attributedLabel, that.attributedLabel) &&
           ObjectUtilities.equal(this.description, that.description) &&
           ShapeUtilities.equal(this.shape, that.shape) &&
           PaintUtilities.equal(this.fillPaint, that.fillPaint) &&
           ObjectUtilities.equal(this.fillPaintTransformer, that.fillPaintTransformer) &&
           isEqual(this.outlineStroke, that.outlineStroke) &&
           PaintUtilities.equal(this.outlinePaint, that.outlinePaint) &&
           ShapeUtilities.equal(this.line, that.line) &&
           isEqual(this.lineStroke, that.lineStroke) &&
           PaintUtilities.equal(this.linePaint, that.linePaint) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           PaintUtilities.equal(this.labelPaint, that.labelPaint);
}

private boolean isEqual(Object a, Object b) {
    return (a == b) || (a != null && a.equals(b));
}