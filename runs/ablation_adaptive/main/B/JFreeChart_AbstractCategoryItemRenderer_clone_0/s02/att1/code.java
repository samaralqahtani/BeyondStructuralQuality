public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneItemIfPossible(this.itemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneItemIfPossible(this.baseItemLabelGenerator, "ItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = cloneItemIfPossible(this.toolTipGenerator, "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneItemIfPossible(this.baseToolTipGenerator, "Base tool tip generator not cloneable.");

    clone.itemURLGenerator = cloneItemIfPossible(this.itemURLGenerator, "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneItemIfPossible(this.baseItemURLGenerator, "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator = cloneItemIfPossible(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneItemIfPossible(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneItemIfPossible(this.legendItemURLGenerator);

    return clone;
}

private <T> T cloneItemIfPossible(T item, String errorMessage) throws CloneNotSupportedException {
    if (item != null && item instanceof PublicCloneable) {
        return (T) ((PublicCloneable) item).clone();
    } else if (item != null) {
        throw new CloneNotSupportedException(errorMessage);
    }
    return null;
}

private <T> T cloneItemIfPossible(T item) throws CloneNotSupportedException {
    return item instanceof PublicCloneable ? (T) ObjectUtilities.clone(item) : null;
}

private ObjectList cloneObjectList(ObjectList list) {
    return list != null ? (ObjectList) list.clone() : null;
}