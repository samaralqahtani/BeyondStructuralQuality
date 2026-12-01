protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();

    clone.seriesVisibleList = (BooleanList) cloneObject(
            this.seriesVisibleList);
    clone.seriesVisibleInLegendList = (BooleanList) cloneObject(
            this.seriesVisibleInLegendList);

    clone.paintList = (PaintList) cloneObject(this.paintList);
    clone.fillPaintList = (PaintList) cloneObject(this.fillPaintList);
    clone.outlinePaintList = (PaintList) cloneObject(this.outlinePaintList);

    clone.strokeList = (StrokeList) cloneObject(this.strokeList);
    clone.outlineStrokeList = (StrokeList) cloneObject(
            this.outlineStrokeList);

    clone.shape = cloneShape(this.shape);
    clone.shapeList = (ShapeList) cloneObject(this.shapeList);
    clone.baseShape = cloneShape(this.baseShape);

    clone.itemLabelsVisibleList = (BooleanList) cloneObject(
            this.itemLabelsVisibleList);
    clone.itemLabelFontList = (ObjectList) cloneObject(
            this.itemLabelFontList);
    clone.itemLabelPaintList = (PaintList) cloneObject(
            this.itemLabelPaintList);
    clone.positiveItemLabelPositionList = (ObjectList) cloneObject(
            this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList = (ObjectList) cloneObject(
            this.negativeItemLabelPositionList);
    clone.createEntitiesList = (BooleanList) cloneObject(
            this.createEntitiesList);

    clone.legendShape = (ShapeList) cloneObject(this.legendShape);
    clone.legendTextFont = (ObjectList) cloneObject(this.legendTextFont);
    clone.legendTextPaint = (PaintList) cloneObject(this.legendTextPaint);

    clone.listenerList = new EventListenerList();
    clone.event = null;

    return clone;
}

private static Object cloneObject(Object source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return ObjectUtilities.clone(source);
}

private static Shape cloneShape(Shape source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return ShapeUtilities.clone(source);
}