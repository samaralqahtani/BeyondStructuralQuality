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
           equalsOrNull(this.label, that.label) &&
           AttributedStringUtilities.equal(this.attributedLabel, that.attributedLabel) &&
           ObjectUtilities.equal(this.description, that.description) &&
           this.shapeVisible == that.shapeVisible &&
           ShapeUtilities.equal(this.shape, that.shape) &&
           this.shapeFilled == that.shapeFilled &&
           PaintUtilities.equal(this.fillPaint, that.fillPaint) &&
           ObjectUtilities.equal(this.fillPaintTransformer, that.fillPaintTransformer) &&
           this.shapeOutlineVisible == that.shapeOutlineVisible &&
           equalsOrNull(this.outlineStroke, that.outlineStroke) &&
           PaintUtilities.equal(this.outlinePaint, that.outlinePaint) &&
           this.lineVisible == that.lineVisible &&
           ShapeUtilities.equal(this.line, that.line) &&
           equalsOrNull(this.lineStroke, that.lineStroke) &&
           PaintUtilities.equal(this.linePaint, that.linePaint) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           PaintUtilities.equal(this.labelPaint, that.labelPaint);
}

private boolean equalsOrNull(Object obj1, Object obj2) {
    return (obj1 == null) ? (obj2 == null) : obj1.equals(obj2);
}