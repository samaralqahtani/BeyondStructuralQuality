public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof LegendItem)) {
        return false;
    }
    LegendItem that = (LegendItem) obj;
    
    // Check primitive and simple object fields
    if (this.datasetIndex != that.datasetIndex ||
        this.series != that.series ||
        this.shapeVisible != that.shapeVisible ||
        this.shapeFilled != that.shapeFilled ||
        this.shapeOutlineVisible != that.shapeOutlineVisible ||
        this.lineVisible != that.lineVisible) {
        return false;
    }
    
    // Check string fields
    if (!this.label.equals(that.label)) {
        return false;
    }
    
    // Check complex object fields
    if (!AttributedStringUtilities.equal(this.attributedLabel, that.attributedLabel) ||
        !ObjectUtilities.equal(this.description, that.description) ||
        !ObjectUtilities.equal(this.fillPaintTransformer, that.fillPaintTransformer) ||
        !ObjectUtilities.equal(this.labelFont, that.labelFont)) {
        return false;
    }
    
    // Check shape-related fields
    if (!ShapeUtilities.equal(this.shape, that.shape) ||
        !PaintUtilities.equal(this.fillPaint, that.fillPaint)) {
        return false;
    }
    
    // Check outline-related fields
    if (!this.outlineStroke.equals(that.outlineStroke) ||
        !PaintUtilities.equal(this.outlinePaint, that.outlinePaint)) {
        return false;
    }
    
    // Check line-related fields
    if (!ShapeUtilities.equal(this.line, that.line) ||
        !this.lineStroke.equals(that.lineStroke) ||
        !PaintUtilities.equal(this.linePaint, that.linePaint)) {
        return false;
    }
    
    // Check label paint
    if (!PaintUtilities.equal(this.labelPaint, that.labelPaint)) {
        return false;
    }
    
    return true;
}