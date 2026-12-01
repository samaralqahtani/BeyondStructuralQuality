public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }
    AbstractRenderer that = (AbstractRenderer) obj;
    return isDataBoundsEquals(that)
            && isDefaultEntityRadiusEquals(that)
            && isSeriesVisibleEquals(that)
            && isSeriesVisibleListEquals(that)
            && isBaseSeriesVisibleEquals(that)
            && isSeriesVisibleInLegendEquals(that)
            && isSeriesVisibleInLegendListEquals(that)
            && isBaseSeriesVisibleInLegendEquals(that)
            && isPaintEquals(that)
            && isPaintListEquals(that)
            && isBasePaintEquals(that)
            && isFillPaintEquals(that)
            && isFillPaintListEquals(that)
            && isBaseFillPaintEquals(that)
            && isOutlinePaintEquals(that)
            && isOutlinePaintListEquals(that)
            && isBaseOutlinePaintEquals(that)
            && isStrokeEquals(that)
            && isStrokeListEquals(that)
            && isBaseStrokeEquals(that)
            && isOutlineStrokeEquals(that)
            && isOutlineStrokeListEquals(that)
            && isBaseOutlineStrokeEquals(that)
            && isShapeEquals(that)
            && isShapeListEquals(that)
            && isBaseShapeEquals(that)
            && isItemLabelsVisibleEquals(that)
            && isItemLabelsVisibleListEquals(that)
            && isBaseItemLabelsVisibleEquals(that)
            && isItemLabelFontEquals(that)
            && isItemLabelFontListEquals(that)
            && isBaseItemLabelFontEquals(that)
            && isItemLabelPaintEquals(that)
            && isItemLabelPaintListEquals(that)
            && isBaseItemLabelPaintEquals(that)
            && isPositiveItemLabelPositionEquals(that)
            && isPositiveItemLabelPositionListEquals(that)
            && isBasePositiveItemLabelPositionEquals(that)
            && isNegativeItemLabelPositionEquals(that)
            && isNegativeItemLabelPositionListEquals(that)
            && isBaseNegativeItemLabelPositionEquals(that)
            && isItemLabelAnchorOffsetEquals(that)
            && isCreateEntitiesEquals(that)
            && isCreateEntitiesListEquals(that)
            && isBaseCreateEntitiesEquals(that)
            && isLegendShapeEquals(that)
            && isBaseLegendShapeEquals(that)
            && isLegendTextFontEquals(that)
            && isBaseLegendTextFontEquals(that)
            && isLegendTextPaintEquals(that)
            && isBaseLegendTextPaintEquals(that);
}

private boolean isDataBoundsEquals(AbstractRenderer that) {
    return this.dataBoundsIncludesVisibleSeriesOnly == that.dataBoundsIncludesVisibleSeriesOnly;
}

// Similar methods for all other fields