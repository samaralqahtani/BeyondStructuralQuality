@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }

    AbstractRenderer that = (AbstractRenderer) obj;
    return hasSameGeneralSettings(that)
            && hasSameVisibilitySettings(that)
            && hasSamePaintSettings(that)
            && hasSameStrokeAndShapeSettings(that)
            && hasSameItemLabelSettings(that)
            && hasSameItemLabelPositions(that)
            && hasSameEntitySettings(that)
            && hasSameLegendSettings(that);
}

private boolean hasSameGeneralSettings(AbstractRenderer that) {
    return this.dataBoundsIncludesVisibleSeriesOnly
                == that.dataBoundsIncludesVisibleSeriesOnly
            && this.defaultEntityRadius == that.defaultEntityRadius;
}

private boolean hasSameVisibilitySettings(AbstractRenderer that) {
    return ObjectUtilities.equal(this.seriesVisible, that.seriesVisible)
            && this.seriesVisibleList.equals(that.seriesVisibleList)
            && this.baseSeriesVisible == that.baseSeriesVisible
            && ObjectUtilities.equal(
                    this.seriesVisibleInLegend,
                    that.seriesVisibleInLegend)
            && this.seriesVisibleInLegendList.equals(
                    that.seriesVisibleInLegendList)
            && this.baseSeriesVisibleInLegend
                    == that.baseSeriesVisibleInLegend;
}

private boolean hasSamePaintSettings(AbstractRenderer that) {
    return PaintUtilities.equal(this.paint, that.paint)
            && ObjectUtilities.equal(this.paintList, that.paintList)
            && PaintUtilities.equal(this.basePaint, that.basePaint)
            && PaintUtilities.equal(this.fillPaint, that.fillPaint)
            && ObjectUtilities.equal(this.fillPaintList, that.fillPaintList)
            && PaintUtilities.equal(this.baseFillPaint, that.baseFillPaint)
            && PaintUtilities.equal(this.outlinePaint, that.outlinePaint)
            && ObjectUtilities.equal(
                    this.outlinePaintList,
                    that.outlinePaintList)
            && PaintUtilities.equal(
                    this.baseOutlinePaint,
                    that.baseOutlinePaint);
}

private boolean hasSameStrokeAndShapeSettings(AbstractRenderer that) {
    return ObjectUtilities.equal(this.stroke, that.stroke)
            && ObjectUtilities.equal(this.strokeList, that.strokeList)
            && ObjectUtilities.equal(this.baseStroke, that.baseStroke)
            && ObjectUtilities.equal(this.outlineStroke, that.outlineStroke)
            && ObjectUtilities.equal(
                    this.outlineStrokeList,
                    that.outlineStrokeList)
            && ObjectUtilities.equal(
                    this.baseOutlineStroke,
                    that.baseOutlineStroke)
            && ShapeUtilities.equal(this.shape, that.shape)
            && ObjectUtilities.equal(this.shapeList, that.shapeList)
            && ShapeUtilities.equal(this.baseShape, that.baseShape);
}

private boolean hasSameItemLabelSettings(AbstractRenderer that) {
    return ObjectUtilities.equal(
                    this.itemLabelsVisible,
                    that.itemLabelsVisible)
            && ObjectUtilities.equal(
                    this.itemLabelsVisibleList,
                    that.itemLabelsVisibleList)
            && ObjectUtilities.equal(
                    this.baseItemLabelsVisible,
                    that.baseItemLabelsVisible)
            && ObjectUtilities.equal(
                    this.itemLabelFont,
                    that.itemLabelFont)
            && ObjectUtilities.equal(
                    this.itemLabelFontList,
                    that.itemLabelFontList)
            && ObjectUtilities.equal(
                    this.baseItemLabelFont,
                    that.baseItemLabelFont)
            && PaintUtilities.equal(
                    this.itemLabelPaint,
                    that.itemLabelPaint)
            && ObjectUtilities.equal(
                    this.itemLabelPaintList,
                    that.itemLabelPaintList)
            && PaintUtilities.equal(
                    this.baseItemLabelPaint,
                    that.baseItemLabelPaint);
}

private boolean hasSameItemLabelPositions(AbstractRenderer that) {
    return ObjectUtilities.equal(
                    this.positiveItemLabelPosition,
                    that.positiveItemLabelPosition)
            && ObjectUtilities.equal(
                    this.positiveItemLabelPositionList,
                    that.positiveItemLabelPositionList)
            && ObjectUtilities.equal(
                    this.basePositiveItemLabelPosition,
                    that.basePositiveItemLabelPosition)
            && ObjectUtilities.equal(
                    this.negativeItemLabelPosition,
                    that.negativeItemLabelPosition)
            && ObjectUtilities.equal(
                    this.negativeItemLabelPositionList,
                    that.negativeItemLabelPositionList)
            && ObjectUtilities.equal(
                    this.baseNegativeItemLabelPosition,
                    that.baseNegativeItemLabelPosition)
            && this.itemLabelAnchorOffset
                    == that.itemLabelAnchorOffset;
}

private boolean hasSameEntitySettings(AbstractRenderer that) {
    return ObjectUtilities.equal(
                    this.createEntities,
                    that.createEntities)
            && ObjectUtilities.equal(
                    this.createEntitiesList,
                    that.createEntitiesList)
            && this.baseCreateEntities == that.baseCreateEntities;
}

private boolean hasSameLegendSettings(AbstractRenderer that) {
    return ObjectUtilities.equal(this.legendShape, that.legendShape)
            && ShapeUtilities.equal(
                    this.baseLegendShape,
                    that.baseLegendShape)
            && ObjectUtilities.equal(
                    this.legendTextFont,
                    that.legendTextFont)
            && ObjectUtilities.equal(
                    this.baseLegendTextFont,
                    that.baseLegendTextFont)
            && ObjectUtilities.equal(
                    this.legendTextPaint,
                    that.legendTextPaint)
            && PaintUtilities.equal(
                    this.baseLegendTextPaint,
                    that.baseLegendTextPaint);
}