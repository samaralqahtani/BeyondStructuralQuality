public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();
    clone.itemLabelGenerator = cloneGenerator(this.itemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneGenerator(this.baseItemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.toolTipGenerator = cloneGenerator(this.toolTipGenerator, "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneGenerator(this.baseToolTipGenerator, "Base tool tip generator not cloneable.");
    clone.itemURLGenerator = cloneGenerator(this.itemURLGenerator, "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneGenerator(this.baseItemURLGenerator, "Base item URL generator not cloneable.");
    clone.legendItemLabelGenerator = cloneObject(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneObject(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneObject(this.legendItemURLGenerator);
    return clone;
}

private Object cloneGenerator(Object generator, String errorMessage) throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            return ((PublicCloneable) generator).clone();
        } else {
            throw new CloneNotSupportedException(errorMessage);
        }
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    return (list != null) ? (ObjectList) list.clone() : null;
}

private Object cloneObject(Object object) throws CloneNotSupportedException {
    return (object instanceof PublicCloneable) ? ObjectUtilities.clone(object) : null;
}