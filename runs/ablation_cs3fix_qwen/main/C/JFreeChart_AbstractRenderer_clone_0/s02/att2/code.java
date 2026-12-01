protected Object clone() throws CloneNotSupportedException
{
    AbstractRenderer clone = (AbstractRenderer) super.clone();

    try {
        // BooleanList clones
        if (this.seriesVisibleList != null) {
            clone.seriesVisibleList = (BooleanList) this.seriesVisibleList.clone();
        }
        if (this.seriesVisibleInLegendList != null) {
            clone.seriesVisibleInLegendList = (BooleanList) this.seriesVisibleInLegendList.clone();
        }
        if (this.itemLabelsVisibleList != null) {
            clone.itemLabelsVisibleList = (BooleanList) this.itemLabelsVisibleList.clone();
        }
        if (this.createEntitiesList != null) {
            clone.createEntitiesList = (BooleanList) this.createEntitiesList.clone();
        }

        // Shape clones
        if (this.shape != null) {
            clone.shape = ShapeUtilities.clone(this.shape);
        }
        if (this.baseShape != null) {
            clone.baseShape = ShapeUtilities.clone(this.baseShape);
        }

        // ShapeList clones
        if (this.shapeList != null) {
            clone.shapeList = (ShapeList) this.shapeList.clone();
        }
        if (this.legendShape != null) {
            clone.legendShape = (ShapeList) this.legendShape.clone();
        }

        // PaintList clones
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

        // StrokeList clones
        if (this.strokeList != null) {
            clone.strokeList = (StrokeList) this.strokeList.clone();
        }
        if (this.outlineStrokeList != null) {
            clone.outlineStrokeList = (StrokeList) this.outlineStrokeList.clone();
        }

        // ObjectList clones
        if (this.itemLabelFontList != null) {
            clone.itemLabelFontList = (ObjectList) this.itemLabelFontList.clone();
        }
        if (this.positiveItemLabelPositionList != null) {
            clone.positiveItemLabelPositionList = (ObjectList) this.positiveItemLabelPositionList.clone();
        }
        if (this.negativeItemLabelPositionList != null) {
            clone.negativeItemLabelPositionList = (ObjectList) this.negativeItemLabelPositionList.clone();
        }
        if (this.legendTextFont != null) {
            clone.legendTextFont = (ObjectList) this.legendTextFont.clone();
        }
    } catch (CloneNotSupportedException e) {
        throw e;
    }

    clone.listenerList = new EventListenerList();
    clone.event = null;

    return clone;
}