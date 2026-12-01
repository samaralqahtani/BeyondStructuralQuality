public boolean equals(Object obj)
{
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }
    AbstractRenderer that = (AbstractRenderer) obj;
    
    // Check primitive fields
    if (this.dataBoundsIncludesVisibleSeriesOnly != that.dataBoundsIncludesVisibleSeriesOnly) {
        return false;
    }
    if (this.defaultEntityRadius != that.defaultEntityRadius) {
        return false;
    }
    if (this.baseSeriesVisible != that.baseSeriesVisible) {
        return false;
    }
    if (this.baseSeriesVisibleInLegend != that.baseSeriesVisibleInLegend) {
        return false;
    }
    if (this.itemLabelAnchorOffset != that.itemLabelAnchorOffset) {
        return false;
    }
    if (this.baseCreateEntities != that.baseCreateEntities) {
        return false;
    }
    
    // Check Boolean fields
    if (!ObjectUtilities.equal(this.seriesVisible, that.seriesVisible)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.seriesVisibleInLegend, that.seriesVisibleInLegend)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.itemLabelsVisible, that.itemLabelsVisible)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseItemLabelsVisible, that.baseItemLabelsVisible)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.itemLabelFont, that.itemLabelFont)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseItemLabelFont, that.baseItemLabelFont)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.positiveItemLabelPosition, that.positiveItemLabelPosition)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.negativeItemLabelPosition, that.negativeItemLabelPosition)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.createEntities, that.createEntities)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.legendShape, that.legendShape)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.legendTextFont, that.legendTextFont)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseLegendTextFont, that.baseLegendTextFont)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.legendTextPaint, that.legendTextPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.stroke, that.stroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseStroke, that.baseStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.outlineStroke, that.outlineStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseOutlineStroke, that.baseOutlineStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.paint, that.paint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.basePaint, that.basePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.fillPaint, that.fillPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseFillPaint, that.baseFillPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.outlinePaint, that.outlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseOutlinePaint, that.baseOutlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.shape, that.shape)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseShape, that.baseShape)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.itemLabelPaint, that.itemLabelPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseItemLabelPaint, that.baseItemLabelPaint)) {
        return false;
    }
    
    // Check List fields
    if (!this.seriesVisibleList.equals(that.seriesVisibleList)) {
        return false;
    }
    if (!this.seriesVisibleInLegendList.equals(that.seriesVisibleInLegendList)) {
        return false;
    }
    if (!this.itemLabelsVisibleList.equals(that.itemLabelsVisibleList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.itemLabelFontList, that.itemLabelFontList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.createEntitiesList, that.createEntitiesList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.paintList, that.paintList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.fillPaintList, that.fillPaintList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.outlinePaintList, that.outlinePaintList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.strokeList, that.strokeList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.outlineStrokeList, that.outlineStrokeList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.shapeList, that.shapeList)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.itemLabelPaintList, that.itemLabelPaintList)) {
        return false;
    }
    
    // Check ShapeUtilities fields
    if (!ShapeUtilities.equal(this.baseLegendShape, that.baseLegendShape)) {
        return false;
    }
    
    // Check PaintUtilities fields
    if (!PaintUtilities.equal(this.baseLegendTextPaint, that.baseLegendTextPaint)) {
        return false;
    }
    
    return true;
}