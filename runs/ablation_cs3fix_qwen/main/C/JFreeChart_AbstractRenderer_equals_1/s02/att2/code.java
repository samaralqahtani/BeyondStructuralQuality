public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }
    
    AbstractRenderer that = (AbstractRenderer) obj;
    
    // Check primitive fields first
    if (!checkPrimitiveFields(that)) {
        return false;
    }
    
    // Check object fields using helper methods
    if (!checkBooleanFields(that) || 
        !checkPaintFields(that) || 
        !checkObjectFields(that) || 
        !checkShapeFields(that) || 
        !checkItemLabelFields(that) || 
        !checkLegendFields(that)) {
        return false;
    }
    
    return true;
}

private boolean checkPrimitiveFields(AbstractRenderer that) {
    return this.dataBoundsIncludesVisibleSeriesOnly == that.dataBoundsIncludesVisibleSeriesOnly &&
           this.defaultEntityRadius == that.defaultEntityRadius &&
           this.baseSeriesVisible == that.baseSeriesVisible &&
           this.baseSeriesVisibleInLegend == that.baseSeriesVisibleInLegend &&
           this.itemLabelAnchorOffset == that.itemLabelAnchorOffset &&
           this.baseCreateEntities == that.baseCreateEntities;
}

private boolean checkBooleanFields(AbstractRenderer that) {
    return ObjectUtilities.equal(this.seriesVisible, that.seriesVisible) &&
           this.seriesVisibleList.equals(that.seriesVisibleList) &&
           ObjectUtilities.equal(this.seriesVisibleInLegend, that.seriesVisibleInLegend) &&
           this.seriesVisibleInLegendList.equals(that.seriesVisibleInLegendList) &&
           ObjectUtilities.equal(this.itemLabelsVisible, that.itemLabelsVisible) &&
           ObjectUtilities.equal(this.itemLabelsVisibleList, that.itemLabelsVisibleList) &&
           ObjectUtilities.equal(this.baseItemLabelsVisible, that.baseItemLabelsVisible) &&
           ObjectUtilities.equal(this.createEntities, that.createEntities) &&
           ObjectUtilities.equal(this.createEntitiesList, that.createEntitiesList);
}

private boolean checkPaintFields(AbstractRenderer that) {
    return PaintUtilities.equal(this.paint, that.paint) &&
           PaintUtilities.equal(this.basePaint, that.basePaint) &&
           PaintUtilities.equal(this.fillPaint, that.fillPaint) &&
           PaintUtilities.equal(this.baseFillPaint, that.baseFillPaint) &&
           PaintUtilities.equal(this.outlinePaint, that.outlinePaint) &&
           PaintUtilities.equal(this.baseOutlinePaint, that.baseOutlinePaint) &&
           PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint) &&
           PaintUtilities.equal(this.baseItemLabelPaint, that.baseItemLabelPaint) &&
           PaintUtilities.equal(this.baseLegendTextPaint, that.baseLegendTextPaint);
}

private boolean checkObjectFields(AbstractRenderer that) {
    return ObjectUtilities.equal(this.paintList, that.paintList) &&
           ObjectUtilities.equal(this.fillPaintList, that.fillPaintList) &&
           ObjectUtilities.equal(this.outlinePaintList, that.outlinePaintList) &&
           ObjectUtilities.equal(this.stroke, that.stroke) &&
           ObjectUtilities.equal(this.strokeList, that.strokeList) &&
           ObjectUtilities.equal(this.baseStroke, that.baseStroke) &&
           ObjectUtilities.equal(this.outlineStroke, that.outlineStroke) &&
           ObjectUtilities.equal(this.outlineStrokeList, that.outlineStrokeList) &&
           ObjectUtilities.equal(this.baseOutlineStroke, that.baseOutlineStroke) &&
           ObjectUtilities.equal(this.itemLabelFont, that.itemLabelFont) &&
           ObjectUtilities.equal(this.itemLabelFontList, that.itemLabelFontList) &&
           ObjectUtilities.equal(this.baseItemLabelFont, that.baseItemLabelFont) &&
           ObjectUtilities.equal(this.positiveItemLabelPosition, that.positiveItemLabelPosition) &&
           ObjectUtilities.equal(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList) &&
           ObjectUtilities.equal(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition) &&
           ObjectUtilities.equal(this.negativeItemLabelPosition, that.negativeItemLabelPosition) &&
           ObjectUtilities.equal(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList) &&
           ObjectUtilities.equal(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition) &&
           ObjectUtilities.equal(this.legendTextFont, that.legendTextFont) &&
           ObjectUtilities.equal(this.baseLegendTextFont, that.baseLegendTextFont) &&
           ObjectUtilities.equal(this.legendTextPaint, that.legendTextPaint);
}

private boolean checkShapeFields(AbstractRenderer that) {
    return ShapeUtilities.equal(this.shape, that.shape) &&
           ObjectUtilities.equal(this.shapeList, that.shapeList) &&
           ShapeUtilities.equal(this.baseShape, that.baseShape) &&
           ObjectUtilities.equal(this.legendShape, that.legendShape) &&
           ShapeUtilities.equal(this.baseLegendShape, that.baseLegendShape);
}

private boolean checkItemLabelFields(AbstractRenderer that) {
    return ObjectUtilities.equal(this.itemLabelsVisible, that.itemLabelsVisible) &&
           ObjectUtilities.equal(this.itemLabelsVisibleList, that.itemLabelsVisibleList) &&
           ObjectUtilities.equal(this.baseItemLabelsVisible, that.baseItemLabelsVisible) &&
           ObjectUtilities.equal(this.itemLabelFont, that.itemLabelFont) &&
           ObjectUtilities.equal(this.itemLabelFontList, that.itemLabelFontList) &&
           ObjectUtilities.equal(this.baseItemLabelFont, that.baseItemLabelFont) &&
           PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint) &&
           ObjectUtilities.equal(this.itemLabelPaintList, that.itemLabelPaintList) &&
           PaintUtilities.equal(this.baseItemLabelPaint, that.baseItemLabelPaint) &&
           ObjectUtilities.equal(this.positiveItemLabelPosition, that.positiveItemLabelPosition) &&
           ObjectUtilities.equal(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList) &&
           ObjectUtilities.equal(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition) &&
           ObjectUtilities.equal(this.negativeItemLabelPosition, that.negativeItemLabelPosition) &&
           ObjectUtilities.equal(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList) &&
           ObjectUtilities.equal(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition) &&
           this.itemLabelAnchorOffset == that.itemLabelAnchorOffset;
}

private boolean checkLegendFields(AbstractRenderer that) {
    return ObjectUtilities.equal(this.legendShape, that.legendShape) &&
           ShapeUtilities.equal(this.baseLegendShape, that.baseLegendShape) &&
           ObjectUtilities.equal(this.legendTextFont, that.legendTextFont) &&
           ObjectUtilities.equal(this.baseLegendTextFont, that.baseLegendTextFont) &&
           ObjectUtilities.equal(this.legendTextPaint, that.legendTextPaint) &&
           PaintUtilities.equal(this.baseLegendTextPaint, that.baseLegendTextPaint);
}