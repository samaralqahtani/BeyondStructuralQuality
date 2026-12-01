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
            && baseSeriesVisible == that.baseSeriesVisible
            && baseSeriesVisibleInLegend == that.baseSeriesVisibleInLegend
            && baseCreateEntities == that.baseCreateEntities
            && itemLabelAnchorOffset == that.itemLabelAnchorOffset
            && seriesVisibleList.equals(that.seriesVisibleList)
            && seriesVisibleInLegendList.equals(that.seriesVisibleInLegendList)
            && ObjectUtilities.equal(seriesVisible, that.seriesVisible)
            && ObjectUtilities.equal(seriesVisibleInLegend, that.seriesVisibleInLegend)
            && ObjectUtilities.equal(paintList, that.paintList)
            && ObjectUtilities.equal(fillPaintList, that.fillPaintList)
            && ObjectUtilities.equal(outlinePaintList, that.outlinePaintList)
            && ObjectUtilities.equal(strokeList, that.strokeList)
            && ObjectUtilities.equal(outlineStrokeList, that.outlineStrokeList)
            && ObjectUtilities.equal(shapeList, that.shapeList)
            && ObjectUtilities.equal(itemLabelsVisibleList, that.itemLabelsVisibleList)
            && ObjectUtilities.equal(itemLabelFontList, that.itemLabelFontList)
            && ObjectUtilities.equal(itemLabelPaintList, that.itemLabelPaintList)
            && ObjectUtilities.equal(positiveItemLabelPositionList, that.positiveItemLabelPositionList)
            && ObjectUtilities.equal(negativeItemLabelPositionList, that.negativeItemLabelPositionList)
            && ObjectUtilities.equal(createEntitiesList, that.createEntitiesList)
            && PaintUtilities.equal(paint, that.paint)
            && PaintUtilities.equal(basePaint, that.basePaint)
            && PaintUtilities.equal(fillPaint, that.fillPaint)
            && PaintUtilities.equal(baseFillPaint, that.baseFillPaint)
            && PaintUtilities.equal(outlinePaint, that.outlinePaint)
            && PaintUtilities.equal(baseOutlinePaint, that.baseOutlinePaint)
            && PaintUtilities.equal(itemLabelPaint, that.itemLabelPaint)
            && PaintUtilities.equal(baseItemLabelPaint, that.baseItemLabelPaint)
            && PaintUtilities.equal(baseLegendTextPaint, that.baseLegendTextPaint)
            && ObjectUtilities.equal(stroke, that.stroke)
            && ObjectUtilities.equal(baseStroke, that.baseStroke)
            && ObjectUtilities.equal(outlineStroke, that.outlineStroke)
            && ObjectUtilities.equal(baseOutlineStroke, that.baseOutlineStroke)
            && ObjectUtilities.equal(shape, that.shape)
            && ObjectUtilities.equal(baseShape, that.baseShape)
            && ObjectUtilities.equal(itemLabelsVisible, that.itemLabelsVisible)
            && ObjectUtilities.equal(baseItemLabelsVisible, that.baseItemLabelsVisible)
            && ObjectUtilities.equal(itemLabelFont, that.itemLabelFont)
            && ObjectUtilities.equal(baseItemLabelFont, that.baseItemLabelFont)
            && ObjectUtilities.equal(positiveItemLabelPosition, that.positiveItemLabelPosition)
            && ObjectUtilities.equal(basePositiveItemLabelPosition, that.basePositiveItemLabelPosition)
            && ObjectUtilities.equal(negativeItemLabelPosition, that.negativeItemLabelPosition)
            && ObjectUtilities.equal(baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition)
            && ObjectUtilities.equal(createEntities, that.createEntities)
            && ObjectUtilities.equal(legendShape, that.legendShape)
            && ObjectUtilities.equal(baseLegendShape, that.baseLegendShape)
            && ObjectUtilities.equal(legendTextFont, that.legendTextFont)
            && ObjectUtilities.equal(baseLegendTextFont, that.baseLegendTextFont)
            && ObjectUtilities.equal(legendTextPaint, that.legendTextPaint);
}