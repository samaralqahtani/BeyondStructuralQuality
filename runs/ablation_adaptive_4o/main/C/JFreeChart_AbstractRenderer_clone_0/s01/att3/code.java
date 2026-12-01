protected Object clone() {
    AbstractRenderer clone;
    try {
        clone = (AbstractRenderer) super.clone();
    } catch (CloneNotSupportedException e) {
        throw new RuntimeException("Failed to clone AbstractRenderer", e);
    }

    clone.seriesVisibleList = safeClone(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = safeClone(this.seriesVisibleInLegendList);
    clone.paintList = safeClone(this.paintList);
    clone.fillPaintList = safeClone(this.fillPaintList);
    clone.outlinePaintList = safeClone(this.outlinePaintList);
    clone.strokeList = safeClone(this.strokeList);
    clone.outlineStrokeList = safeClone(this.outlineStrokeList);
    clone.shape = safeCloneShape(this.shape);
    clone.shapeList = safeClone(this.shapeList);
    clone.baseShape = safeCloneShape(this.baseShape);
    clone.itemLabelsVisibleList = safeClone(this.itemLabelsVisibleList);
    clone.itemLabelFontList = safeClone(this.itemLabelFontList);
    clone.itemLabelPaintList = safeClone(this.itemLabelPaintList);
    clone.positiveItemLabelPositionList = safeClone(this.positiveItemLabelPositionList);
    clone.negativeItemLabelPositionList = safeClone(this.negativeItemLabelPositionList);
    clone.createEntitiesList = safeClone(this.createEntitiesList);
    clone.legendShape = safeClone(this.legendShape);
    clone.legendTextFont = safeClone(this.legendTextFont);
    clone.legendTextPaint = safeClone(this.legendTextPaint);

    clone.listenerList = new EventListenerList();
    clone.event = null;

    return clone;
}

private <T extends Cloneable> T safeClone(T object) {
    if (object == null) {
        return null;
    }
    try {
        return (T) object.getClass().getMethod("clone").invoke(object);
    } catch (Exception e) {
        throw new RuntimeException("Failed to clone object of type: " + object.getClass().getName(), e);
    }
}

private Shape safeCloneShape(Shape shape) {
    return shape != null ? ShapeUtilities.clone(shape) : null;
}