@Override
protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPublicCloneable(this.itemLabelGenerator, XYItemLabelGenerator.class);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = cloneIfPublicCloneable(this.baseItemLabelGenerator, XYItemLabelGenerator.class);

    clone.toolTipGenerator = cloneIfPublicCloneable(this.toolTipGenerator, XYToolTipGenerator.class);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = cloneIfPublicCloneable(this.baseToolTipGenerator, XYToolTipGenerator.class);

    clone.legendItemLabelGenerator = cloneIfPublicCloneable(this.legendItemLabelGenerator, XYSeriesLabelGenerator.class);
    clone.legendItemToolTipGenerator = cloneIfPublicCloneable(this.legendItemToolTipGenerator, XYSeriesLabelGenerator.class);
    clone.legendItemURLGenerator = cloneIfPublicCloneable(this.legendItemURLGenerator, XYSeriesLabelGenerator.class);

    clone.foregroundAnnotations = deepCloneList(this.foregroundAnnotations);
    clone.backgroundAnnotations = deepCloneList(this.backgroundAnnotations);

    return clone;
}

@SuppressWarnings("unchecked")
private <T> T cloneIfPublicCloneable(Object obj, Class<T> clazz) {
    if (obj instanceof PublicCloneable) {
        return clazz.cast(ObjectUtilities.clone(obj));
    }
    return null;
}

@SuppressWarnings("unchecked")
private ObjectList cloneObjectList(ObjectList list) {
    return list != null ? (ObjectList) list.clone() : null;
}

@SuppressWarnings("unchecked")
private List deepCloneList(List list) {
    return list != null ? (List) ObjectUtilities.deepClone(list) : null;
}