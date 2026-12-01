public Object clone() throws CloneNotSupportedException {

    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneItem(this.itemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneItem(this.baseItemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.toolTipGenerator = cloneItem(this.toolTipGenerator, "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneItem(this.baseToolTipGenerator, "Base tool tip generator not cloneable.");
    clone.itemURLGenerator = cloneItem(this.itemURLGenerator, "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneItem(this.baseItemURLGenerator, "Base item URL generator not cloneable.");
    clone.legendItemLabelGenerator = cloneObject(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneObject(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneObject(this.legendItemURLGenerator);

    return clone;
}

private <T> T cloneItem(T item, String errorMessage) throws CloneNotSupportedException {
    if (item != null) {
        if (item instanceof PublicCloneable) {
            return (T) ((PublicCloneable) item).clone();
        } else {
            throw new CloneNotSupportedException(errorMessage);
        }
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    return list != null ? (ObjectList) list.clone() : null;
}

private <T> T cloneObject(T object) throws CloneNotSupportedException {
    return object instanceof PublicCloneable ? (T) ObjectUtilities.clone(object) : null;
}