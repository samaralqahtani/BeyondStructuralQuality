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
            && ObjectUtilities.equal(this.seriesVisible, that.seriesVisible)
            && equalsList(this.seriesVisibleList, that.seriesVisibleList)
            && this.baseSeriesVisible == that.baseSeriesVisible
            && ObjectUtilities.equal(this.seriesVisibleInLegend, that.seriesVisibleInLegend)
            && equalsList(this.seriesVisibleInLegendList, that.seriesVisibleInLegendList)
            && this.baseSeriesVisibleInLegend == that.baseSeriesVisibleInLegend
            && PaintUtilities.equal(this.paint, that.paint)
            && ObjectUtilities.equal(this.paintList, that.paintList)
            && PaintUtilities.equal(this.basePaint, that.basePaint)
            && PaintUtilities.equal(this.fillPaint, that.fillPaint)
            && ObjectUtilities.equal(this.fillPaintList, that.fillPaintList)
            && PaintUtilities.equal(this.baseFillPaint, that.baseFillPaint)
            && PaintUtilities.equal(this.outlinePaint, that.outlinePaint)
            && ObjectUtilities.equal(this.outlinePaintList, that.outlinePaintList)
            && PaintUtilities.equal(this.baseOutlinePaint, that.baseOutlinePaint)
            && ObjectUtilities.equal(this.stroke, that.stroke)
            && ObjectUtilities.equal(this.strokeList, that.strokeList)
            && ObjectUtilities.equal(this.baseStroke, that.baseStroke)
            && ObjectUtilities.equal(this.outlineStroke, that.outlineStroke)
            && ObjectUtilities.equal(this.outlineStrokeList, that.outlineStrokeList)
            && ObjectUtilities.equal(this.baseOutlineStroke, that.baseOutlineStroke)
            && ShapeUtilities.equal(this.shape, that.shape)
            && ObjectUtilities.equal(this.shapeList, that.shapeList)
            && ShapeUtilities.equal(this.baseShape, that.baseShape)
            && ObjectUtilities.equal(this.itemLabelsVisible, that.itemLabelsVisible)
            && equalsList(this.itemLabelsVisibleList, that.itemLabelsVisibleList)
            && ObjectUtilities.equal(this.baseItemLabelsVisible, that.baseItemLabelsVisible)
            && ObjectUtilities.equal(this.itemLabelFont, that.itemLabelFont)
            && equalsList(this.itemLabelFontList, that.itemLabelFontList)
            && ObjectUtilities.equal(this.baseItemLabelFont, that.baseItemLabelFont)
            && PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint)
            && ObjectUtilities.equal(this.itemLabelPaintList, that.itemLabelPaintList)
            && PaintUtilities.equal(this.baseItemLabelPaint, that.baseItemLabelPaint)
            && ObjectUtilities.equal(this.positiveItemLabelPosition, that.positiveItemLabelPosition)
            && equalsList(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList)
            && ObjectUtilities.equal(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition)
            && ObjectUtilities.equal(this.negativeItemLabelPosition, that.negativeItemLabelPosition)
            && equalsList(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList)
            && ObjectUtilities.equal(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition)
            && this.itemLabelAnchorOffset == that.itemLabelAnchorOffset
            && ObjectUtilities.equal(this.createEntities, that.createEntities)
            && equalsList(this.createEntitiesList, that.createEntitiesList)
            && this.baseCreateEntities == that.baseCreateEntities
            && ObjectUtilities.equal(this.legendShape, that.legendShape)
            && ShapeUtilities.equal(this.baseLegendShape, that.baseLegendShape)
            && ObjectUtilities.equal(this.legendTextFont, that.legendTextFont)
            && ObjectUtilities.equal(this.baseLegendTextFont, that.baseLegendTextFont)
            && ObjectUtilities.equal(this.legendTextPaint, that.legendTextPaint)
            && PaintUtilities.equal(this.baseLegendTextPaint, that.baseLegendTextPaint);
}

private boolean equalsList(Object list1, Object list2) {
    return ObjectUtilities.equal(list1, list2);
}