@Override
protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneIfPublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = cloneIfPublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneIfPublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = deepCloneList(this.foregroundAnnotations);
    clone.backgroundAnnotations = deepCloneList(this.backgroundAnnotations);

    return clone;
}

private <T> T cloneIfPublicCloneable(T object) {
    if (object instanceof PublicCloneable) {
        return (T) ObjectUtilities.clone(object);
    }
    return object;
}

private ObjectList cloneObjectList(ObjectList list) {
    return list != null ? (ObjectList) list.clone() : null;
}

private List deepCloneList(List list) {
    return list != null ? (List) ObjectUtilities.deepClone(list) : null;
}