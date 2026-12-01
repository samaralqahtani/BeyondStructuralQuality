protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    clone.seriesVisibleList = cloneBooleanList(this.seriesVisibleList);
    clone.seriesVisibleInLegendList = cloneBooleanList(this.seriesVisibleInLegendList);
    clone.paintList = clonePaintList(this.paintList);
    clone.fillPaintList = clonePaintList(this.fillPaintList);
    clone.outlinePaintList = clonePaintList(this.outlinePaintList);
    clone.strokeList = cloneStrokeList(this.strokeList);
    clone.outlineStrokeList = cloneStrokeList(this.outlineStrokeList);
    clone.shape = cloneShape(this.shape);
    clone.shapeList = cloneShapeList(this.shapeList);
    clone.baseShape = cloneShape(this.baseShape);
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

private BooleanList cloneBooleanList(BooleanList list) {
    try {
        return list != null ? (BooleanList) list.clone() : null;
    } catch (CloneNotSupportedException e) {
        return null;
    }
}

private PaintList clonePaintList(PaintList list) {
    try {
        return list != null ? (PaintList) list.clone() : null;
    } catch (CloneNotSupportedException e) {
        return null;
    }
}

private StrokeList cloneStrokeList(StrokeList list) {
    try {
        return list != null ? (StrokeList) list.clone() : null;
    } catch (CloneNotSupportedException e) {
        return null;
    }
}

private Shape cloneShape(Shape shape) {
    return shape != null ? ShapeUtilities.clone(shape) : null;
}

private ShapeList cloneShapeList(ShapeList list) {
    try {
        return list != null ? (ShapeList) list.clone() : null;
    } catch (CloneNotSupportedException e) {
        return null;
    }
}

private ObjectList cloneObjectList(ObjectList list) {
    try {
        return list != null ? (ObjectList) list.clone() : null;
    } catch (CloneNotSupportedException e) {
        return null;
    }
}