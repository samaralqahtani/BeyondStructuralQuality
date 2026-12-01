protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();

    clone.seriesVisibleList = cloneBooleanList(this.seriesVisibleList);
    clone.seriesVisibleInLegendList
            = cloneBooleanList(this.seriesVisibleInLegendList);

    clone.paintList = clonePaintList(this.paintList);
    clone.fillPaintList = clonePaintList(this.fillPaintList);
    clone.outlinePaintList = clonePaintList(this.outlinePaintList);

    clone.strokeList = cloneStrokeList(this.strokeList);
    clone.outlineStrokeList = cloneStrokeList(this.outlineStrokeList);

    clone.shape = cloneShape(this.shape);
    clone.shapeList = cloneShapeList(this.shapeList);
    clone.baseShape = cloneShape(this.baseShape);

    clone.itemLabelsVisibleList
            = cloneBooleanList(this.itemLabelsVisibleList);
    clone.itemLabelFontList = cloneObjectList(this.itemLabelFontList);
    clone.itemLabelPaintList = clonePaintList(this.itemLabelPaintList);
    clone.positiveItemLabelPositionList
            = cloneObjectList(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList
            = cloneObjectList(this.negativeItemLabelPositionList);

    clone.createEntitiesList = cloneBooleanList(this.createEntitiesList);
    clone.legendShape = cloneShapeList(this.legendShape);
    clone.legendTextFont = cloneObjectList(this.legendTextFont);
    clone.legendTextPaint = clonePaintList(this.legendTextPaint);

    clone.listenerList = new EventListenerList();
    clone.event = null;

    return clone;
}

private static BooleanList cloneBooleanList(BooleanList source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return (BooleanList) source.clone();
}

private static PaintList clonePaintList(PaintList source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return (PaintList) source.clone();
}

private static StrokeList cloneStrokeList(StrokeList source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return (StrokeList) source.clone();
}

private static ShapeList cloneShapeList(ShapeList source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return (ShapeList) source.clone();
}

private static ObjectList cloneObjectList(ObjectList source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return (ObjectList) source.clone();
}

private static Shape cloneShape(Shape source)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    return ShapeUtilities.clone(source);
}