protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    
    // Clone boolean lists
    clone.seriesVisibleList = cloneBooleanList(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneBooleanList(this.seriesVisibleInLegendList);
    clone.itemLabelsVisibleList = cloneBooleanList(this.itemLabelsVisibleList);
    clone.createEntitiesList = cloneBooleanList(this.createEntitiesList);
    
    // Clone paint lists
    clone.paintList = clonePaintList(this.paintList);
    clone.fillPaintList = clonePaintList(this.fillPaintList);
    clone.outlinePaintList = clonePaintList(this.outlinePaintList);
    clone.itemLabelPaintList = clonePaintList(this.itemLabelPaintList);
    clone.legendTextPaint = clonePaintList(this.legendTextPaint);
    
    // Clone stroke lists
    clone.strokeList = cloneStrokeList(this.strokeList);
    clone.outlineStrokeList = cloneStrokeList(this.outlineStrokeList);
    
    // Clone object lists
    clone.itemLabelFontList = cloneObjectList(this.itemLabelFontList);
    clone.positiveItemLabelPositionList = cloneObjectList(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList = cloneObjectList(this.negativeItemLabelPositionList);
    clone.legendTextFont = cloneObjectList(this.legendTextFont);
    
    // Clone shapes
    clone.shape = cloneShape(this.shape);
    clone.shapeList = cloneShapeList(this.shapeList);
    clone.baseShape = cloneShape(this.baseShape);
    clone.legendShape = cloneShapeList(this.legendShape);
    
    // Initialize event-related fields
    clone.listenerList = new EventListenerList();
    clone.event = null;
    
    return clone;
}

private BooleanList cloneBooleanList(BooleanList list) {
    return list != null ? (BooleanList) list.clone() : null;
}

private PaintList clonePaintList(PaintList list) {
    return list != null ? (PaintList) list.clone() : null;
}

private StrokeList cloneStrokeList(StrokeList list) {
    return list != null ? (StrokeList) list.clone() : null;
}

private ObjectList cloneObjectList(ObjectList list) {
    return list != null ? (ObjectList) list.clone() : null;
}

private Shape cloneShape(Shape shape) {
    return shape != null ? ShapeUtilities.clone(shape) : null;
}

private ShapeList cloneShapeList(ShapeList shapeList) {
    return shapeList != null ? (ShapeList) shapeList.clone() : null;
}