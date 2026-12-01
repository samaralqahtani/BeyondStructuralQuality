protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    clone.itemLabelGenerator = cloneItem(this.itemLabelGenerator, clone.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneItem(this.baseItemLabelGenerator, clone.baseItemLabelGenerator);
    clone.toolTipGenerator = cloneItem(this.toolTipGenerator, clone.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneItem(this.baseToolTipGenerator, clone.baseToolTipGenerator);
    clone.legendItemLabelGenerator = cloneLegendItem(this.legendItemLabelGenerator, clone.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendItem(this.legendItemToolTipGenerator, clone.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendItem(this.legendItemURLGenerator, clone.legendItemURLGenerator);
    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);
    return clone;
}

private <T> T cloneItem(T item, T cloneItem) throws CloneNotSupportedException {
    if (item != null && item instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) item;
        cloneItem = (T) pc.clone();
    }
    return cloneItem;
}

private <T> T cloneLegendItem(T item, T cloneItem) throws CloneNotSupportedException {
    if (cloneItem instanceof PublicCloneable) {
        cloneItem = (T) ObjectUtilities.clone(item);
    }
    return cloneItem;
}