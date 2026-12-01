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
           ObjectUtilities.equal(this.label, that.label) &&
           AttributedStringUtilities.equal(this.attributedLabel, that.attributedLabel) &&
           ObjectUtilities.equal(this.description, that.description) &&
           ShapeUtilities.equal(this.shape, that.shape) &&
           PaintUtilities.equal(this.fillPaint, that.fillPaint) &&
           ObjectUtilities.equal(this.fillPaintTransformer, that.fillPaintTransformer) &&
           ObjectUtilities.equal(this.outlineStroke, that.outlineStroke) &&
           PaintUtilities.equal(this.outlinePaint, that.outlinePaint) &&
           ShapeUtilities.equal(this.line, that.line) &&
           ObjectUtilities.equal(this.lineStroke, that.lineStroke) &&
           PaintUtilities.equal(this.linePaint, that.linePaint) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           PaintUtilities.equal(this.labelPaint, that.labelPaint);
}