public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (obj == null || getClass() != obj.getClass()) {
        return false;
    }

    LegendItem that = (LegendItem) obj;

    return datasetIndex == that.datasetIndex &&
           series == that.series &&
           label.equals(that.label) &&
           attributedLabel.equals(that.attributedLabel) &&
           Objects.equals(description, that.description) &&
           shapeVisible == that.shapeVisible &&
           Objects.equals(shape, that.shape) &&
           shapeFilled == that.shapeFilled &&
           Objects.equals(fillPaint, that.fillPaint) &&
           Objects.equals(fillPaintTransformer, that.fillPaintTransformer) &&
           shapeOutlineVisible == that.shapeOutlineVisible &&
           outlineStroke.equals(that.outlineStroke) &&
           Objects.equals(outlinePaint, that.outlinePaint) &&
           lineVisible == that.lineVisible &&
           Objects.equals(line, that.line) &&
           lineStroke.equals(that.lineStroke) &&
           Objects.equals(linePaint, that.linePaint) &&
           Objects.equals(labelFont, that.labelFont) &&
           Objects.equals(labelPaint, that.labelPaint);
}