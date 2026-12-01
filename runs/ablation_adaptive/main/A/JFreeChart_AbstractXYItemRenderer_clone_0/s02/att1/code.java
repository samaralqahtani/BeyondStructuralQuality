protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneIfPublicCloneable(this.baseItemLabelGenerator);
    clone.toolTipGenerator = cloneIfPublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneIfPublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private <T> T cloneIfPublicCloneable(T object) throws CloneNotSupportedException {
    if (object != null && object instanceof PublicCloneable) {
        return (T) ((PublicCloneable) object).clone();
    }
    return object;
}