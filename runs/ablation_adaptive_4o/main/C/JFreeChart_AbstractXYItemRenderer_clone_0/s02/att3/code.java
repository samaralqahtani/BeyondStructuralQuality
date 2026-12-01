protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = (XYItemLabelGenerator) cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = (XYItemLabelGenerator) cloneIfPublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = (XYToolTipGenerator) cloneIfPublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = (XYToolTipGenerator) cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = (XYSeriesLabelGenerator) cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = (XYSeriesLabelGenerator) cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = (XYSeriesLabelGenerator) cloneIfPublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = deepCloneList(this.foregroundAnnotations);
    clone.backgroundAnnotations = deepCloneList(this.backgroundAnnotations);

    return clone;
}

private Object cloneIfPublicCloneable(Object object) {
    if (object instanceof PublicCloneable) {
        return ObjectUtilities.clone(object);
    }
    return object;
}

private ObjectList cloneObjectList(ObjectList list) {
    return list != null ? (ObjectList) list.clone() : null;
}

private List deepCloneList(List list) {
    return list != null ? (List) ObjectUtilities.deepClone(list) : null;
}