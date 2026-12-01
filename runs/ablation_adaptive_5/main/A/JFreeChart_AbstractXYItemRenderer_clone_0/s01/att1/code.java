protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    // Retain the plot reference rather than creating a deep copy.
    clone.itemLabelGenerator = (XYItemLabelGenerator)
            cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList =
            (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = (XYItemLabelGenerator)
            cloneIfPublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = (XYToolTipGenerator)
            cloneIfPublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList =
            (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = (XYToolTipGenerator)
            cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = (XYSeriesLabelGenerator)
            cloneWithObjectUtilities(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = (XYSeriesLabelGenerator)
            cloneWithObjectUtilities(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = (XYSeriesLabelGenerator)
            cloneWithObjectUtilities(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(
            this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(
            this.backgroundAnnotations);

    return clone;
}

private Object cloneIfPublicCloneable(Object object)
        throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return ((PublicCloneable) object).clone();
    }
    return object;
}

private Object cloneWithObjectUtilities(Object object)
        throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return ObjectUtilities.clone(object);
    }
    return object;
}