@Override
protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();

    clone.seriesVisibleList = cloneList(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneList(this.seriesVisibleInLegendList);
    clone.paintList = cloneList(this.paintList);
    clone.fillPaintList = cloneList(this.fillPaintList);
    clone.outlinePaintList = cloneList(this.outlinePaintList);
    clone.strokeList = cloneList(this.strokeList);
    clone.outlineStrokeList = cloneList(this.outlineStrokeList);
    clone.shape = cloneShape(this.shape);
    clone.shapeList = cloneList(this.shapeList);
    clone.baseShape = cloneShape(this.baseShape);
    clone.itemLabelsVisibleList = cloneList(this.itemLabelsVisibleList);
    clone.itemLabelFontList = cloneList(this.itemLabelFontList);
    clone.itemLabelPaintList = cloneList(this.itemLabelPaintList);
    clone.positiveItemLabelPositionList = cloneList(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList = cloneList(this.negativeItemLabelPositionList);
    clone.createEntitiesList = cloneList(this.createEntitiesList);
    clone.legendShape = cloneList(this.legendShape);
    clone.legendTextFont = cloneList(this.legendTextFont);
    clone.legendTextPaint = cloneList(this.legendTextPaint);
    clone.listenerList = new EventListenerList();
    clone.event = null;

    return clone;
}

private <T extends Cloneable> T cloneList(T list) throws CloneNotSupportedException {
    return list != null ? (T) list.clone() : null;
}

private Shape cloneShape(Shape shape) {
    return shape != null ? ShapeUtilities.clone(shape) : null;
}