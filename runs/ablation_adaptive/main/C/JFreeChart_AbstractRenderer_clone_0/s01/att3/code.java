@Override
protected Object clone() {
    AbstractRenderer clone;
    try {
        clone = (AbstractRenderer) super.clone();
        cloneSeriesLists(clone);
        clonePaintLists(clone);
        cloneStrokeLists(clone);
        cloneShapeLists(clone);
        cloneItemLabelLists(clone);
        cloneLegendLists(clone);
        clone.listenerList = new EventListenerList();
        clone.event = null;
    } catch (CloneNotSupportedException e) {
        throw new RuntimeException("Super class clone() threw exception", e);
    }
    return clone;
}

private void cloneSeriesLists(AbstractRenderer clone) {
    clone.seriesVisibleList = (BooleanList) seriesVisibleList.clone();
    clone.seriesVisibleInLegendList = (BooleanList) seriesVisibleInLegendList.clone();
}

private void clonePaintLists(AbstractRenderer clone) {
    clone.paintList = (PaintList) paintList.clone();
    clone.fillPaintList = (PaintList) fillPaintList.clone();
    clone.outlinePaintList = (PaintList) outlinePaintList.clone();
    clone.itemLabelPaintList = (PaintList) itemLabelPaintList.clone();
}

private void cloneStrokeLists(AbstractRenderer clone) {
    clone.strokeList = (StrokeList) strokeList.clone();
    clone.outlineStrokeList = (StrokeList) outlineStrokeList.clone();
}

private void cloneShapeLists(AbstractRenderer clone) {
    clone.shape = ShapeUtilities.clone(shape);
    clone.shapeList = (ShapeList) shapeList.clone();
    clone.baseShape = ShapeUtilities.clone(baseShape);
}

private void cloneItemLabelLists(AbstractRenderer clone) {
    clone.itemLabelsVisibleList = (BooleanList) itemLabelsVisibleList.clone();
    clone.itemLabelFontList = (ObjectList) itemLabelFontList.clone();
    clone.positiveItemLabelPositionList = (ObjectList) positiveItemLabelPositionList.clone();
    clone.negativeItemLabelPositionList = (ObjectList) negativeItemLabelPositionList.clone();
    clone.createEntitiesList = (BooleanList) createEntitiesList.clone();
}

private void cloneLegendLists(AbstractRenderer clone) {
    clone.legendShape = (ShapeList) legendShape.clone();
    clone.legendTextFont = (ObjectList) legendTextFont.clone();
    clone.legendTextPaint = (PaintList) legendTextPaint.clone();
}