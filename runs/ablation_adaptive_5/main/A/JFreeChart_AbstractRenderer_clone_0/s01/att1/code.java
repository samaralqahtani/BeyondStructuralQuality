protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();

    clone.seriesVisibleList = cloneOrNull(this.seriesVisibleList);
    clone.seriesVisibleInLegendList =
            cloneOrNull(this.seriesVisibleInLegendList);
    clone.paintList = cloneOrNull(this.paintList);
    clone.fillPaintList = cloneOrNull(this.fillPaintList);
    clone.outlinePaintList = cloneOrNull(this.outlinePaintList);
    clone.strokeList = cloneOrNull(this.strokeList);
    clone.outlineStrokeList = cloneOrNull(this.outlineStrokeList);
    clone.shape = cloneOrNull(this.shape);
    clone.shapeList = cloneOrNull(this.shapeList);
    clone.baseShape = cloneOrNull(this.baseShape);
    clone.itemLabelsVisibleList =
            cloneOrNull(this.itemLabelsVisibleList);
    clone.itemLabelFontList = cloneOrNull(this.itemLabelFontList);
    clone.itemLabelPaintList = cloneOrNull(this.itemLabelPaintList);
    clone.positiveItemLabelPositionList =
            cloneOrNull(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList =
            cloneOrNull(this.negativeItemLabelPositionList);
    clone.createEntitiesList = cloneOrNull(this.createEntitiesList);
    clone.legendShape = cloneOrNull(this.legendShape);
    clone.legendTextFont = cloneOrNull(this.legendTextFont);
    clone.legendTextPaint = cloneOrNull(this.legendTextPaint);

    clone.listenerList = new EventListenerList();
    clone.event = null;
    return clone;
}

private static BooleanList cloneOrNull(BooleanList source)
        throws CloneNotSupportedException {
    return source == null ? null : (BooleanList) source.clone();
}

private static PaintList cloneOrNull(PaintList source)
        throws CloneNotSupportedException {
    return source == null ? null : (PaintList) source.clone();
}

private static StrokeList cloneOrNull(StrokeList source)
        throws CloneNotSupportedException {
    return source == null ? null : (StrokeList) source.clone();
}

private static ShapeList cloneOrNull(ShapeList source)
        throws CloneNotSupportedException {
    return source == null ? null : (ShapeList) source.clone();
}

private static ObjectList cloneOrNull(ObjectList source)
        throws CloneNotSupportedException {
    return source == null ? null : (ObjectList) source.clone();
}

private static Shape cloneOrNull(Shape source) {
    return source == null ? null : ShapeUtilities.clone(source);
}