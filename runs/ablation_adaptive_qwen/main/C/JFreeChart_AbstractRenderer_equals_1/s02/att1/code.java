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
    if (this.baseCreateEntities != that.baseCreateEntities) {
        return false;
    }
    if (this.itemLabelAnchorOffset != that.itemLabelAnchorOffset) {
        return false;
    }
    
    // Check object fields using utility methods
    if (!ObjectUtilities.equal(this.seriesVisible, that.seriesVisible)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.seriesVisibleInLegend, that.seriesVisibleInLegend)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.paint, that.paint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.fillPaint, that.fillPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.outlinePaint, that.outlinePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.stroke, that.stroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.outlineStroke, that.outlineStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseStroke, that.baseStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseOutlineStroke, that.baseOutlineStroke)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.shape, that.shape)) {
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
    if (!ObjectUtilities.equal(this.itemLabelPaint, that.itemLabelPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.baseItemLabelPaint, that.baseItemLabelPaint)) {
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
    if (!ObjectUtilities.equal(this.baseLegendShape, that.baseLegendShape)) {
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
    if (!ObjectUtilities.equal(this.baseLegendTextPaint, that.baseLegendTextPaint)) {
        return false;
    }
    
    // Check list fields
    if (!this.seriesVisibleList.equals(that.seriesVisibleList)) {
        return false;
    }
    if (!this.seriesVisibleInLegendList.equals(that.seriesVisibleInLegendList)) {
        return false;
    }
    if (!this.paintList.equals(that.paintList)) {
        return false;
    }
    if (!this.fillPaintList.equals(that.fillPaintList)) {
        return false;
    }
    if (!this.outlinePaintList.equals(that.outlinePaintList)) {
        return false;
    }
    if (!this.strokeList.equals(that.strokeList)) {
        return false;
    }
    if (!this.outlineStrokeList.equals(that.outlineStrokeList)) {
        return false;
    }
    if (!this.shapeList.equals(that.shapeList)) {
        return false;
    }
    if (!this.itemLabelsVisibleList.equals(that.itemLabelsVisibleList)) {
        return false;
    }
    if (!this.itemLabelFontList.equals(that.itemLabelFontList)) {
        return false;
    }
    if (!this.itemLabelPaintList.equals(that.itemLabelPaintList)) {
        return false;
    }
    if (!this.positiveItemLabelPositionList.equals(that.positiveItemLabelPositionList)) {
        return false;
    }
    if (!this.negativeItemLabelPositionList.equals(that.negativeItemLabelPositionList)) {
        return false;
    }
    if (!this.createEntitiesList.equals(that.createEntitiesList)) {
        return false;
    }
    
    // Check paint equality using PaintUtilities
    if (!PaintUtilities.equal(this.basePaint, that.basePaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.baseFillPaint, that.baseFillPaint)) {
        return false;
    }
    if (!PaintUtilities.equal(this.baseOutlinePaint, that.baseOutlinePaint)) {
        return false;
    }
    
    // Check shape equality using ShapeUtilities
    if (!ShapeUtilities.equal(this.baseShape, that.baseShape)) {
        return false;
    }
    
    return true;
}