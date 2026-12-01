protected Object clone() throws CloneNotSupportedException
{
    AbstractRenderer clone = (AbstractRenderer) super.clone();

    clone.seriesVisibleList = cloneBooleanList(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneBooleanList(this.seriesVisibleInLegendList);
    
    // 'paint' : immutable, no need to clone reference
    clone.paintList = clonePaintList(this.paintList);
    // 'basePaint' : immutable, no need to clone reference

    clone.fillPaintList = clonePaintList(this.fillPaintList);
    // 'outlinePaint' : immutable, no need to clone reference
    clone.outlinePaintList = clonePaintList(this.outlinePaintList);
    // 'baseOutlinePaint' : immutable, no need to clone reference

    // 'stroke' : immutable, no need to clone reference
    clone.strokeList = cloneStrokeList(this.strokeList);
    // 'baseStroke' : immutable, no need to clone reference

    // 'outlineStroke' : immutable, no need to clone reference
    clone.outlineStrokeList = cloneStrokeList(this.outlineStrokeList);
    // 'baseOutlineStroke' : immutable, no need to clone reference

    clone.shape = ShapeUtilities.clone(this.shape);
    clone.shapeList = cloneShapeList(this.shapeList);
    clone.baseShape = ShapeUtilities.clone(this.baseShape);

    // 'itemLabelsVisible' : immutable, no need to clone reference
    clone.itemLabelsVisibleList = cloneBooleanList(this.itemLabelsVisibleList);
    // 'basePaint' : immutable, no need to clone reference

    // 'itemLabelFont' : immutable, no need to clone reference
    clone.itemLabelFontList = cloneObjectList(this.itemLabelFontList);
    // 'baseItemLabelFont' : immutable, no need to clone reference

    // 'itemLabelPaint' : immutable, no need to clone reference
    clone.itemLabelPaintList = clonePaintList(this.itemLabelPaintList);
    // 'baseItemLabelPaint' : immutable, no need to clone reference

    // 'postiveItemLabelAnchor' : immutable, no need to clone reference
    clone.positiveItemLabelPositionList = cloneObjectList(this.positiveItemLabelPositionList);
    // 'baseItemLabelAnchor' : immutable, no need to clone reference

    // 'negativeItemLabelAnchor' : immutable, no need to clone reference
    clone.negativeItemLabelPositionList = cloneObjectList(this.negativeItemLabelPositionList);
    // 'baseNegativeItemLabelAnchor' : immutable, no need to clone reference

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