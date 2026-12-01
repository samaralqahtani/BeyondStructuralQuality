protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = clonePublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = clonePublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = clonePublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = clonePublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = clonePublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = clonePublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = clonePublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = deepCloneList(this.foregroundAnnotations);
    clone.backgroundAnnotations = deepCloneList(this.backgroundAnnotations);

    return clone;
}

private Object clonePublicCloneable(Object obj) {
    if (obj instanceof PublicCloneable) {
        return ObjectUtilities.clone(obj);
    }
    return obj;
}

private ObjectList cloneObjectList(ObjectList list) {
    return (list != null) ? (ObjectList) list.clone() : null;
}

private List deepCloneList(List list) {
    return (list != null) ? (List) ObjectUtilities.deepClone(list) : null;
}