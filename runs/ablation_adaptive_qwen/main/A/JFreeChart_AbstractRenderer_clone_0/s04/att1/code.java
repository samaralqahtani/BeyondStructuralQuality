protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    
    clone.seriesVisibleList = cloneIfNotNull(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneIfNotNull(this.seriesVisibleInLegendList);
    
    // 'paint' : immutable, no need to clone reference
    clone.paintList = cloneIfNotNull(this.paintList);
    // 'basePaint' : immutable, no need to clone reference

    clone.fillPaintList = cloneIfNotNull(this.fillPaintList);
    // 'outlinePaint' : immutable, no need to clone reference
    clone.outlinePaintList = cloneIfNotNull(this.outlinePaintList);
    // 'baseOutlinePaint' : immutable, no need to clone reference

    // 'stroke' : immutable, no need to clone reference
    clone.strokeList = cloneIfNotNull(this.strokeList);
    // 'baseStroke' : immutable, no need to clone reference

    // 'outlineStroke' : immutable, no need to clone reference
    clone.outlineStrokeList = cloneIfNotNull(this.outlineStrokeList);
    // 'baseOutlineStroke' : immutable, no need to clone reference

    clone.shape = cloneShapeIfNotNull(this.shape);
    clone.shapeList = cloneIfNotNull(this.shapeList);
    clone.baseShape = cloneShapeIfNotNull(this.baseShape);

    // 'itemLabelsVisible' : immutable, no need to clone reference
    clone.itemLabelsVisibleList = cloneIfNotNull(this.itemLabelsVisibleList);
    // 'basePaint' : immutable, no need to clone reference

    // 'itemLabelFont' : immutable, no need to clone reference
    clone.itemLabelFontList = cloneIfNotNull(this.itemLabelFontList);
    // 'baseItemLabelFont' : immutable, no need to clone reference

    // 'itemLabelPaint' : immutable, no need to clone reference
    clone.itemLabelPaintList = cloneIfNotNull(this.itemLabelPaintList);
    // 'baseItemLabelPaint' : immutable, no need to clone reference

    // 'postiveItemLabelAnchor' : immutable, no need to clone reference
    clone.positiveItemLabelPositionList = cloneIfNotNull(this.positiveItemLabelPositionList);
    // 'baseItemLabelAnchor' : immutable, no need to clone reference

    // 'negativeItemLabelAnchor' : immutable, no need to clone reference
    clone.negativeItemLabelPositionList = cloneIfNotNull(this.negativeItemLabelPositionList);
    // 'baseNegativeItemLabelAnchor' : immutable, no need to clone reference

    clone.createEntitiesList = cloneIfNotNull(this.createEntitiesList);
    clone.legendShape = cloneIfNotNull(this.legendShape);
    clone.legendTextFont = cloneIfNotNull(this.legendTextFont);
    clone.legendTextPaint = cloneIfNotNull(this.legendTextPaint);
    
    clone.listenerList = new EventListenerList();
    clone.event = null;
    return clone;
}

@SuppressWarnings("unchecked")
private <T> T cloneIfNotNull(T object) throws CloneNotSupportedException {
    return object != null ? (T) object.clone() : null;
}

private Shape cloneShapeIfNotNull(Shape shape) {
    return shape != null ? ShapeUtilities.clone(shape) : null;
}