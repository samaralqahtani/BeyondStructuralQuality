public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }
    AbstractRenderer that = (AbstractRenderer) obj;

    return this.dataBoundsIncludesVisibleSeriesOnly == that.dataBoundsIncludesVisibleSeriesOnly
            && this.defaultEntityRadius == that.defaultEntityRadius
            && this.baseSeriesVisible == that.baseSeriesVisible
            && this.baseSeriesVisibleInLegend == that.baseSeriesVisibleInLegend
            && this.itemLabelAnchorOffset == that.itemLabelAnchorOffset
            && this.baseCreateEntities == that.baseCreateEntities
            && checkEquality(this.seriesVisible, that.seriesVisible)
            && checkEquality(this.seriesVisibleList, that.seriesVisibleList)
            && checkEquality(this.seriesVisibleInLegend, that.seriesVisibleInLegend)
            && checkEquality(this.seriesVisibleInLegendList, that.seriesVisibleInLegendList)
            && checkEquality(this.paint, that.paint)
            && checkEquality(this.paintList, that.paintList)
            && checkEquality(this.basePaint, that.basePaint)
            && checkEquality(this.fillPaint, that.fillPaint)
            && checkEquality(this.fillPaintList, that.fillPaintList)
            && checkEquality(this.baseFillPaint, that.baseFillPaint)
            && checkEquality(this.outlinePaint, that.outlinePaint)
            && checkEquality(this.outlinePaintList, that.outlinePaintList)
            && checkEquality(this.baseOutlinePaint, that.baseOutlinePaint)
            && checkEquality(this.stroke, that.stroke)
            && checkEquality(this.strokeList, that.strokeList)
            && checkEquality(this.baseStroke, that.baseStroke)
            && checkEquality(this.outlineStroke, that.outlineStroke)
            && checkEquality(this.outlineStrokeList, that.outlineStrokeList)
            && checkEquality(this.baseOutlineStroke, that.baseOutlineStroke)
            && checkEquality(this.shape, that.shape)
            && checkEquality(this.shapeList, that.shapeList)
            && checkEquality(this.baseShape, that.baseShape)
            && checkEquality(this.itemLabelsVisible, that.itemLabelsVisible)
            && checkEquality(this.itemLabelsVisibleList, that.itemLabelsVisibleList)
            && checkEquality(this.baseItemLabelsVisible, that.baseItemLabelsVisible)
            && checkEquality(this.itemLabelFont, that.itemLabelFont)
            && checkEquality(this.itemLabelFontList, that.itemLabelFontList)
            && checkEquality(this.baseItemLabelFont, that.baseItemLabelFont)
            && checkEquality(this.itemLabelPaint, that.itemLabelPaint)
            && checkEquality(this.itemLabelPaintList, that.itemLabelPaintList)
            && checkEquality(this.baseItemLabelPaint, that.baseItemLabelPaint)
            && checkEquality(this.positiveItemLabelPosition, that.positiveItemLabelPosition)
            && checkEquality(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList)
            && checkEquality(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition)
            && checkEquality(this.negativeItemLabelPosition, that.negativeItemLabelPosition)
            && checkEquality(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList)
            && checkEquality(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition)
            && checkEquality(this.createEntities, that.createEntities)
            && checkEquality(this.createEntitiesList, that.createEntitiesList)
            && checkEquality(this.legendShape, that.legendShape)
            && checkEquality(this.baseLegendShape, that.baseLegendShape)
            && checkEquality(this.legendTextFont, that.legendTextFont)
            && checkEquality(this.baseLegendTextFont, that.baseLegendTextFont)
            && checkEquality(this.legendTextPaint, that.legendTextPaint)
            && checkEquality(this.baseLegendTextPaint, that.baseLegendTextPaint);
}

private boolean checkEquality(Object obj1, Object obj2) {
    if (obj1 == obj2) {
        return true;
    }
    if (obj1 == null || obj2 == null) {
        return false;
    }
    if (obj1 instanceof Paint) {
        return PaintUtilities.equal((Paint) obj1, (Paint) obj2);
    }
    if (obj1 instanceof Shape) {
        return ShapeUtilities.equal((Shape) obj1, (Shape) obj2);
    }
    return ObjectUtilities.equal(obj1, obj2);
}