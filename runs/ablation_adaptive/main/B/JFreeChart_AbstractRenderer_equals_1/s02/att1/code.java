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
            && this.baseSeriesVisible == that.baseSeriesVisible
            && this.baseSeriesVisibleInLegend == that.baseSeriesVisibleInLegend
            && this.itemLabelAnchorOffset == that.itemLabelAnchorOffset
            && this.baseCreateEntities == that.baseCreateEntities
            && equalsUtil(this.seriesVisible, that.seriesVisible)
            && equalsUtil(this.seriesVisibleInLegend, that.seriesVisibleInLegend)
            && equalsUtil(this.paint, that.paint, PaintUtilities::equal)
            && equalsUtil(this.fillPaint, that.fillPaint, PaintUtilities::equal)
            && equalsUtil(this.baseFillPaint, that.baseFillPaint, PaintUtilities::equal)
            && equalsUtil(this.outlinePaint, that.outlinePaint, PaintUtilities::equal)
            && equalsUtil(this.baseOutlinePaint, that.baseOutlinePaint, PaintUtilities::equal)
            && equalsUtil(this.stroke, that.stroke)
            && equalsUtil(this.baseStroke, that.baseStroke)
            && equalsUtil(this.outlineStroke, that.outlineStroke)
            && equalsUtil(this.baseOutlineStroke, that.baseOutlineStroke)
            && equalsUtil(this.shape, that.shape, ShapeUtilities::equal)
            && equalsUtil(this.baseShape, that.baseShape, ShapeUtilities::equal)
            && equalsUtil(this.itemLabelsVisible, that.itemLabelsVisible)
            && equalsUtil(this.baseItemLabelsVisible, that.baseItemLabelsVisible)
            && equalsUtil(this.itemLabelFont, that.itemLabelFont)
            && equalsUtil(this.baseItemLabelFont, that.baseItemLabelFont)
            && equalsUtil(this.itemLabelPaint, that.itemLabelPaint, PaintUtilities::equal)
            && equalsUtil(this.baseItemLabelPaint, that.baseItemLabelPaint, PaintUtilities::equal)
            && equalsUtil(this.positiveItemLabelPosition, that.positiveItemLabelPosition)
            && equalsUtil(this.basePositiveItemLabelPosition, that.basePositiveItemLabelPosition)
            && equalsUtil(this.negativeItemLabelPosition, that.negativeItemLabelPosition)
            && equalsUtil(this.baseNegativeItemLabelPosition, that.baseNegativeItemLabelPosition)
            && equalsUtil(this.createEntities, that.createEntities)
            && equalsUtil(this.legendShape, that.legendShape)
            && equalsUtil(this.baseLegendShape, that.baseLegendShape, ShapeUtilities::equal)
            && equalsUtil(this.legendTextFont, that.legendTextFont)
            && equalsUtil(this.baseLegendTextFont, that.baseLegendTextFont)
            && equalsUtil(this.legendTextPaint, that.legendTextPaint)
            && equalsUtil(this.baseLegendTextPaint, that.baseLegendTextPaint, PaintUtilities::equal)
            && equalsList(this.seriesVisibleList, that.seriesVisibleList)
            && equalsList(this.seriesVisibleInLegendList, that.seriesVisibleInLegendList)
            && equalsList(this.paintList, that.paintList)
            && equalsList(this.fillPaintList, that.fillPaintList)
            && equalsList(this.outlinePaintList, that.outlinePaintList)
            && equalsList(this.strokeList, that.strokeList)
            && equalsList(this.outlineStrokeList, that.outlineStrokeList)
            && equalsList(this.shapeList, that.shapeList)
            && equalsList(this.itemLabelsVisibleList, that.itemLabelsVisibleList)
            && equalsList(this.itemLabelFontList, that.itemLabelFontList)
            && equalsList(this.itemLabelPaintList, that.itemLabelPaintList)
            && equalsList(this.positiveItemLabelPositionList, that.positiveItemLabelPositionList)
            && equalsList(this.negativeItemLabelPositionList, that.negativeItemLabelPositionList)
            && equalsList(this.createEntitiesList, that.createEntitiesList);
}

private static boolean equalsList(ObjectList list1, ObjectList list2) {
    return ObjectUtilities.equal(list1, list2);
}

private static <T> boolean equalsUtil(T obj1, T obj2) {
    return ObjectUtilities.equal(obj1, obj2);
}

private static <T> boolean equalsUtil(T obj1, T obj2, BiPredicate<T, T> equalsFunction) {
    return equalsFunction.test(obj1, obj2);
}