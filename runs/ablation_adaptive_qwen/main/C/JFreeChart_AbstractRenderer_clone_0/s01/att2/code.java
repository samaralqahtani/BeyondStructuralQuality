protected Object clone() throws CloneNotSupportedException
{
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    
    clone.seriesVisibleList = cloneBooleanList(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneBooleanList(this.seriesVisibleInLegendList);
    
    clone.paintList = clonePaintList(this.paintList);
    clone.fillPaintList = clonePaintList(this.fillPaintList);
    clone.outlinePaintList = clonePaintList(this.outlinePaintList);
    
    clone.strokeList = cloneStrokeList(this.strokeList);
    clone.outlineStrokeList = cloneStrokeList(this.outlineStrokeList);
    
    clone.shape = ShapeUtilities.clone(this.shape);
    clone.shapeList = cloneShapeList(this.shapeList);
    clone.baseShape = ShapeUtilities.clone(this.baseShape);
    
    clone.itemLabelsVisibleList = cloneBooleanList(this.itemLabelsVisibleList);
    clone.itemLabelFontList = cloneObjectList(this.itemLabelFontList);
    clone.itemLabelPaintList = clonePaintList(this.itemLabelPaintList);
    clone.positiveItemLabelPositionList = cloneObjectList(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList = cloneObjectList(this.negativeItemLabelPositionList);
    
    clone.createEntitiesList = cloneBooleanList(this.createEntitiesList);
    clone.legendShape = cloneShapeList(this.legendShape);
    clone.legendTextFont = cloneObjectList(this.legendTextFont);
    clone.legendTextPaint = clonePaintList(this.legendTextPaint);
    
    clone.listenerList = new EventListenerList();
    clone.event = null;
    
    return clone;
}

private BooleanList cloneBooleanList(BooleanList list) throws CloneNotSupportedException {
    if (list != null) {
        return (BooleanList) list.clone();
    }
    return null;
}

private PaintList clonePaintList(PaintList list) throws CloneNotSupportedException {
    if (list != null) {
        return (PaintList) list.clone();
    }
    return null;
}

private StrokeList cloneStrokeList(StrokeList list) throws CloneNotSupportedException {
    if (list != null) {
        return (StrokeList) list.clone();
    }
    return null;
}

private ShapeList cloneShapeList(ShapeList list) throws CloneNotSupportedException {
    if (list != null) {
        return (ShapeList) list.clone();
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    if (list != null) {
        return (ObjectList) list.clone();
    }
    return null;
}