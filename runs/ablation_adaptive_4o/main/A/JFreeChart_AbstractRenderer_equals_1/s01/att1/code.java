@Override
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
            && Objects.equals(this.seriesVisible, that.seriesVisible)
            && Objects.equals(this.seriesVisibleList, that.seriesVisibleList)
            && this.baseSeriesVisible == that.baseSeriesVisible
            && Objects.equals(this.seriesVisibleInLegend, that.seriesVisibleInLegend)
            && Objects.equals(this.seriesVisibleInLegendList, that.seriesVisibleInLegendList)
            && this.baseSeriesVisibleInLegend == that.baseSeriesVisibleInLegend
            && PaintUtilities.equal(this.paint, that.paint)
            && Objects.equals(this.paintList, that.paintList)
            && PaintUtilities.equal(this.basePaint, that.basePaint)
            && PaintUtilities.equal(this.fillPaint, that.fillPaint)
            && Objects.equals(this.fillPaintList, that.fillPaintList)
            && PaintUtilities.equal(this.baseFillPaint, that.baseFillPaint)
            && PaintUtilities.equal(this.outlinePaint, that.outlinePaint)
            && Objects.equals(this.outlinePaintList, that.outlinePaintList)
            && PaintUtilities.equal(this.baseOutlinePaint, that.baseOutlinePaint)
            && Objects.equals(this.stroke, that.stroke)
            && Objects.equals(this.strokeList, that.strokeList)
            && Objects.equals(this.baseStroke, that.baseStroke)
            && Objects.equals(this.outlineStroke, that.outlineStroke)
            && Objects.equals(this.outlineStrokeList, that.outlineStrokeList)
            && Objects.equals(this.baseOutlineStroke, that.baseOutlineStroke)
            && ShapeUtilities.equal(this.shape, that.shape)
            && Objects.equals(this.shapeList, that.shapeList)
            && ShapeUtilities.equal(this.baseShape, that.baseShape)
            && Objects.equals(this.itemLabelsVisible, that.itemLabelsVisible)
            && Objects.equals(this.itemLabelsVisibleList, that.itemLabelsVisibleList)
            && Objects.equals(this.baseItemLabelsVisible, that.baseItemLabelsVisible)
            && Objects.equals(this.itemLabelFont, that.itemLabelFont)
            && Objects.equals(this.itemLabelFontList, that.itemLabelFontList)
            && Objects.equals(this.baseItemLabelFont, that.baseItemLabelFont)
            && PaintUtilities.equal(this.itemLabelPaint, that.itemLabelPaint)
            && Objects.equals(this.itemLabelPaintList, that.itemLabelPaintList)
            && PaintUtilities.equal(this.baseItemLabelPaint, that.baseItemLabelPaint)
            && Objects.equals(this.positiveItemLabelPosition, that.positiveItemLabelPosition)
            && Objects.equals(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList)
            && Objects.equals(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition)
            && Objects.equals(this.negativeItemLabelPosition, that.negativeItemLabelPosition)
            && Objects.equals(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList)
            && Objects.equals(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition)
            && this.itemLabelAnchorOffset == that.itemLabelAnchorOffset
            && Objects.equals(this.createEntities, that.createEntities)
            && Objects.equals(this.createEntitiesList, that.createEntitiesList)
            && this.baseCreateEntities == that.baseCreateEntities
            && Objects.equals(this.legendShape, that.legendShape)
            && ShapeUtilities.equal(this.baseLegendShape, that.baseLegendShape)
            && Objects.equals(this.legendTextFont, that.legendTextFont)
            && Objects.equals(this.baseLegendTextFont, that.baseLegendTextFont)
            && Objects.equals(this.legendTextPaint, that.legendTextPaint)
            && PaintUtilities.equal(this.baseLegendTextPaint, that.baseLegendTextPaint);
}