protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    cloneSeriesVisibleList(clone);
    cloneSeriesVisibleInLegendList(clone);
    clonePaintList(clone);
    cloneFillPaintList(clone);
    cloneOutlinePaintList(clone);
    cloneStrokeList(clone);
    cloneOutlineStrokeList(clone);
    cloneShape(clone);
    cloneShapeList(clone);
    cloneBaseShape(clone);
    cloneItemLabelsVisibleList(clone);
    cloneItemLabelFontList(clone);
    cloneItemLabelPaintList(clone);
    clonePositiveItemLabelPositionList(clone);
    cloneNegativeItemLabelPositionList(clone);
    cloneCreateEntitiesList(clone);
    cloneLegendShape(clone);
    cloneLegendTextFont(clone);
    cloneLegendTextPaint(clone);
    clone.listenerList = new EventListenerList();
    clone.event = null;
    return clone;
}

private void cloneSeriesVisibleList(AbstractRenderer clone) throws CloneNotSupportedException {
    if (this.seriesVisibleList != null) {
        clone.seriesVisibleList = (BooleanList) this.seriesVisibleList.clone();
    }
}

private void cloneSeriesVisibleInLegendList(AbstractRenderer clone) throws CloneNotSupportedException {
    if (this.seriesVisibleInLegendList != null) {
        clone.seriesVisibleInLegendList = (BooleanList) this.seriesVisibleInLegendList.clone();
    }
}

// similar methods for other properties...