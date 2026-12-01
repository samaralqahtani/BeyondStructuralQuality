protected Object clone() throws CloneNotSupportedException {
    AbstractRenderer clone = (AbstractRenderer) super.clone();
    
    cloneSeriesVisibility(clone);
    clonePaintLists(clone);
    cloneStrokeLists(clone);
    cloneShapeProperties(clone);
    cloneItemLabelProperties(clone);
    cloneLegendProperties(clone);
    
    clone.listenerList = new EventListenerList();
    clone.event = null;
    
    return clone;
}

private void cloneSeriesVisibility(AbstractRenderer clone) throws CloneNotSupportedException {
    if (this.seriesVisibleList != null) {
        clone.seriesVisibleList = (BooleanList) this.seriesVisibleList.clone();
    }
    if (this.seriesVisibleInLegendList != null) {
        clone.seriesVisibleInLegendList = (BooleanList) this.seriesVisibleInLegendList.clone();
    }
    if (this.createEntitiesList != null) {
        clone.createEntitiesList = (BooleanList) this.createEntitiesList.clone();
    }
}

private void clonePaintLists(AbstractRenderer clone) throws CloneNotSupportedException {
    // Paint lists
    if (this.paintList != null) {
        clone.paintList = (PaintList) this.paintList.clone();
    }
    if (this.fillPaintList != null) {
        clone.fillPaintList = (PaintList) this.fillPaintList.clone();
    }
    if (this.outlinePaintList != null) {
        clone.outlinePaintList = (PaintList) this.outlinePaintList.clone();
    }
    if (this.itemLabelPaintList != null) {
        clone.itemLabelPaintList = (PaintList) this.itemLabelPaintList.clone();
    }
    if (this.legendTextPaint != null) {
        clone.legendTextPaint = (PaintList) this.legendTextPaint.clone();
    }
}

private void cloneStrokeLists(AbstractRenderer clone) throws CloneNotSupportedException {
    // Stroke lists
    if (this.strokeList != null) {
        clone.strokeList = (StrokeList) this.strokeList.clone();
    }
    if (this.outlineStrokeList != null) {
        clone.outlineStrokeList = (StrokeList) this.outlineStrokeList.clone();
    }
}

private void cloneShapeProperties(AbstractRenderer clone) throws CloneNotSupportedException {
    // Shape properties
    if (this.shape != null) {
        clone.shape = ShapeUtilities.clone(this.shape);
    }
    if (this.shapeList != null) {
        clone.shapeList = (ShapeList) this.shapeList.clone();
    }
    if (this.baseShape != null) {
        clone.baseShape = ShapeUtilities.clone(this.baseShape);
    }
    if (this.legendShape != null) {
        clone.legendShape = (ShapeList) this.legendShape.clone();
    }
}

private void cloneItemLabelProperties(AbstractRenderer clone) throws CloneNotSupportedException {
    // Item label properties
    if (this.itemLabelsVisibleList != null) {
        clone.itemLabelsVisibleList = (BooleanList) this.itemLabelsVisibleList.clone();
    }
    if (this.itemLabelFontList != null) {
        clone.itemLabelFontList = (ObjectList) this.itemLabelFontList.clone();
    }
    if (this.positiveItemLabelPositionList != null) {
        clone.positiveItemLabelPositionList = (ObjectList) this.positiveItemLabelPositionList.clone();
    }
    if (this.negativeItemLabelPositionList != null) {
        clone.negativeItemLabelPositionList = (ObjectList) this.negativeItemLabelPositionList.clone();
    }
}

private void cloneLegendProperties(AbstractRenderer clone) throws CloneNotSupportedException {
    // Legend properties
    if (this.legendTextFont != null) {
        clone.legendTextFont = (ObjectList) this.legendTextFont.clone();
    }
}