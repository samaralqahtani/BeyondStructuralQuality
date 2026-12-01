private Object cloneIfPublicCloneable(Object object)
        throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return ((PublicCloneable) object).clone();
    }
    return object;
}

protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone
            = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = (XYItemLabelGenerator)
            cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList
            = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = (XYItemLabelGenerator)
            cloneIfPublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = (XYToolTipGenerator)
            cloneIfPublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList
            = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = (XYToolTipGenerator)
            cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = (XYSeriesLabelGenerator)
            cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = (XYSeriesLabelGenerator)
            cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = (XYSeriesLabelGenerator)
            cloneIfPublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(
            this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(
            this.backgroundAnnotations);

    return clone;
}