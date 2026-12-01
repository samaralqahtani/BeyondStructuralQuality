public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof AbstractRenderer)) {
        return false;
    }
    AbstractRenderer that = (AbstractRenderer) obj;
    return isDataBoundsEqual(that) &&
           isDefaultEntityRadiusEqual(that) &&
           isSeriesVisibleEqual(that) &&
           isSeriesVisibleInLegendEqual(that) &&
           isPaintEqual(that) &&
           isFillPaintEqual(that) &&
           isOutlinePaintEqual(that) &&
           isStrokeEqual(that) &&
           isOutlineStrokeEqual(that) &&
           isShapeEqual(that) &&
           isItemLabelsVisibleEqual(that) &&
           isItemLabelFontEqual(that) &&
           isItemLabelPaintEqual(that) &&
           isItemLabelPositionEqual(that) &&
           isCreateEntitiesEqual(that) &&
           isLegendShapeEqual(that) &&
           isLegendTextFontEqual(that) &&
           isLegendTextPaintEqual(that);
}

private boolean isDataBoundsEqual(AbstractRenderer that) {
    return this.dataBoundsIncludesVisibleSeriesOnly == that.dataBoundsIncludesVisibleSeriesOnly;
}

private boolean isDefaultEntityRadiusEqual(AbstractRenderer that) {
    return this.defaultEntityRadius == that.defaultEntityRadius;
}

private boolean isSeriesVisibleEqual(AbstractRenderer that) {
    return ObjectUtilities.equal(this.seriesVisible, that.seriesVisible) &&
           this.seriesVisibleList.equals(that.seriesVisibleList) &&
           this.baseSeriesVisible == that.baseSeriesVisible;
}

// Similar methods for isSeriesVisibleInLegendEqual, isPaintEqual, isFillPaintEqual, isOutlinePaintEqual, isStrokeEqual, isOutlineStrokeEqual, isShapeEqual, isItemLabelsVisibleEqual, isItemLabelFontEqual, isItemLabelPaintEqual, isItemLabelPositionEqual, isCreateEntitiesEqual, isLegendShapeEqual, isLegendTextFontEqual, isLegendTextPaintEqual