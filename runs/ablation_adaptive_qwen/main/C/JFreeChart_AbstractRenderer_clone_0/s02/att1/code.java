protected Object clone() throws CloneNotSupportedException
{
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

private Object cloneList(Object list) throws CloneNotSupportedException {
    if (list != null) {
        return list.getClass().getMethod("clone").invoke(list);
    }
    return null;
}

private Shape cloneShape(Shape shape) throws CloneNotSupportedException {
    if (shape != null) {
        return ShapeUtilities.clone(shape);
    }
    return null;
}