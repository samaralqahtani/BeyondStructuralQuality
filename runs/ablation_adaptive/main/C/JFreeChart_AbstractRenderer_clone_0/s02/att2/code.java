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

private ObjectList cloneList(ObjectList list) throws CloneNotSupportedException {
    return list != null ? (ObjectList) list.clone() : null;
}

private BooleanList cloneList(BooleanList list) throws CloneNotSupportedException {
    return list != null ? (BooleanList) list.clone() : null;
}

private PaintList cloneList(PaintList list) throws CloneNotSupportedException {
    return list != null ? (PaintList) list.clone() : null;
}

private StrokeList cloneList(StrokeList list) throws CloneNotSupportedException {
    return list != null ? (StrokeList) list.clone() : null;
}

private ShapeList cloneList(ShapeList list) throws CloneNotSupportedException {
    return list != null ? (ShapeList) list.clone() : null;
}

private Shape cloneShape(Shape shape) {
    return shape != null ? ShapeUtilities.clone(shape) : null;
}