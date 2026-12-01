public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = clonePublicCloneable(this.itemLabelGenerator, "ItemLabelGenerator");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = clonePublicCloneable(this.baseItemLabelGenerator, "BaseItemLabelGenerator");

    clone.toolTipGenerator = clonePublicCloneable(this.toolTipGenerator, "ToolTipGenerator");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = clonePublicCloneable(this.baseToolTipGenerator, "BaseToolTipGenerator");

    clone.itemURLGenerator = clonePublicCloneable(this.itemURLGenerator, "ItemURLGenerator");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = clonePublicCloneable(this.baseItemURLGenerator, "BaseItemURLGenerator");

    clone.legendItemLabelGenerator = clonePublicCloneable(this.legendItemLabelGenerator, null);
    clone.legendItemToolTipGenerator = clonePublicCloneable(this.legendItemToolTipGenerator, null);
    clone.legendItemURLGenerator = clonePublicCloneable(this.legendItemURLGenerator, null);

    return clone;
}

private Object clonePublicCloneable(Object object, String objectName) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return ((PublicCloneable) object).clone();
    } else if (object != null && objectName != null) {
        throw new CloneNotSupportedException(objectName + " not cloneable.");
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) {
    return (list != null) ? (ObjectList) list.clone() : null;
}