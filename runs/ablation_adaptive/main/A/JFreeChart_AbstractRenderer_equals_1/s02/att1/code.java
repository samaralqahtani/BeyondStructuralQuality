public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }
    AbstractRenderer that = (AbstractRenderer) obj;
    return isDataBoundsEqual(that) && isEntityRadiusEqual(that) && isSeriesVisibleEqual(that)
            && isSeriesVisibleListEqual(that) && isBaseSeriesVisibleEqual(that)
            && isSeriesVisibleInLegendEqual(that) && isSeriesVisibleInLegendListEqual(that)
            && isBaseSeriesVisibleInLegendEqual(that) && isPaintEqual(that) && isPaintListEqual(that)
            && isBasePaintEqual(that) && isFillPaintEqual(that) && isFillPaintListEqual(that)
            && isBaseFillPaintEqual(that) && isOutlinePaintEqual(that) && isOutlinePaintListEqual(that)
            && isBaseOutlinePaintEqual(that) && isStrokeEqual(that) && isStrokeListEqual(that)
            && isBaseStrokeEqual(that) && isOutlineStrokeEqual(that) && isOutlineStrokeListEqual(that)
            && isBaseOutlineStrokeEqual(that) && isShapeEqual(that) && isShapeListEqual(that)
            && isBaseShapeEqual(that) && isItemLabelsVisibleEqual(that) && isItemLabelsVisibleListEqual(that)
            && isBaseItemLabelsVisibleEqual(that) && isItemLabelFontEqual(that) && isItemLabelFontListEqual(that)
            && isBaseItemLabelFontEqual(that) && isItemLabelPaintEqual(that) && isItemLabelPaintListEqual(that)
            && isBaseItemLabelPaintEqual(that) && isPositiveItemLabelPositionEqual(that)
            && isPositiveItemLabelPositionListEqual(that) && isBasePositiveItemLabelPositionEqual(that)
            && isNegativeItemLabelPositionEqual(that) && isNegativeItemLabelPositionListEqual(that)
            && isBaseNegativeItemLabelPositionEqual(that) && isItemLabelAnchorOffsetEqual(that)
            && isCreateEntitiesEqual(that) && isCreateEntitiesListEqual(that) && isBaseCreateEntitiesEqual(that)
            && isLegendShapeEqual(that) && isBaseLegendShapeEqual(that) && isLegendTextFontEqual(that)
            && isBaseLegendTextFontEqual(that) && isLegendTextPaintEqual(that) && isBaseLegendTextPaintEqual(that);
}

private boolean isDataBoundsEqual(AbstractRenderer that) {
    return this.dataBoundsIncludesVisibleSeriesOnly == that.dataBoundsIncludesVisibleSeriesOnly;
}

// Similar methods for other fields...