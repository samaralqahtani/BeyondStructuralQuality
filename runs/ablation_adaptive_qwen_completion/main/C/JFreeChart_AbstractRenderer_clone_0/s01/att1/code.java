protected Object clone() throws CloneNotSupportedException
{
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    
    clone.seriesVisibleList = cloneIfNotNull(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneIfNotNull(this.seriesVisibleInLegendList);
    
    clone.paintList = cloneIfNotNull(this.paintList);
    clone.fillPaintList = cloneIfNotNull(this.fillPaintList);
    clone.outlinePaintList = cloneIfNotNull(this.outlinePaintList);
    
    clone.strokeList = cloneIfNotNull(this.strokeList);
    clone.outlineStrokeList = cloneIfNotNull(this.outlineStrokeList);
    
    clone.shape = ShapeUtilities.clone(this.shape);
    clone.shapeList = cloneIfNotNull(this.shapeList);
    clone.baseShape = ShapeUtilities.clone(this.baseShape);
    
    clone.itemLabelsVisibleList = cloneIfNotNull(this.itemLabelsVisibleList);
    clone.itemLabelFontList = cloneIfNotNull(this.itemLabelFontList);
    clone.itemLabelPaintList = cloneIfNotNull(this.itemLabelPaintList);
    clone.positiveItemLabelPositionList = cloneIfNotNull(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList = cloneIfNotNull(this.negativeItemLabelPositionList);
    
    clone.createEntitiesList = cloneIfNotNull(this.createEntitiesList);
    clone.legendShape = cloneIfNotNull(this.legendShape);
    clone.legendTextFont = cloneIfNotNull(this.legendTextFont);
    clone.legendTextPaint = cloneIfNotNull(this.legendTextPaint);
    
    clone.listenerList = new EventListenerList();
    clone.event = null;
    
    return clone;
}

private static Object cloneIfNotNull(Object obj) throws CloneNotSupportedException {
    if (obj != null) {
        if (obj instanceof BooleanList) {
            return ((BooleanList) obj).clone();
        } else if (obj instanceof PaintList) {
            return ((PaintList) obj).clone();
        } else if (obj instanceof StrokeList) {
            return ((StrokeList) obj).clone();
        } else if (obj instanceof ShapeList) {
            return ((ShapeList) obj).clone();
        } else if (obj instanceof ObjectList) {
            return ((ObjectList) obj).clone();
        }
    }
    return null;
}