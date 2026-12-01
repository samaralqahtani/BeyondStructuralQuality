public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();
    clone.itemLabelGenerator = cloneGenerator(this.itemLabelGenerator, "ItemLabelGenerator not cloneable.", CategoryItemLabelGenerator.class);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneGenerator(this.baseItemLabelGenerator, "ItemLabelGenerator not cloneable.", CategoryItemLabelGenerator.class);
    clone.toolTipGenerator = cloneGenerator(this.toolTipGenerator, "Tool tip generator not cloneable.", CategoryToolTipGenerator.class);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneGenerator(this.baseToolTipGenerator, "Base tool tip generator not cloneable.", CategoryToolTipGenerator.class);
    clone.itemURLGenerator = cloneGenerator(this.itemURLGenerator, "Item URL generator not cloneable.", CategoryURLGenerator.class);
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneGenerator(this.baseItemURLGenerator, "Base item URL generator not cloneable.", CategoryURLGenerator.class);
    clone.legendItemLabelGenerator = cloneObject(this.legendItemLabelGenerator, CategorySeriesLabelGenerator.class);
    clone.legendItemToolTipGenerator = cloneObject(this.legendItemToolTipGenerator, CategorySeriesLabelGenerator.class);
    clone.legendItemURLGenerator = cloneObject(this.legendItemURLGenerator, CategorySeriesLabelGenerator.class);
    return clone;
}

private <T> T cloneGenerator(Object generator, String errorMessage, Class<T> type) throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            return type.cast(((PublicCloneable) generator).clone());
        } else {
            throw new CloneNotSupportedException(errorMessage);
        }
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    return (list != null) ? (ObjectList) list.clone() : null;
}

private <T> T cloneObject(Object object, Class<T> type) throws CloneNotSupportedException {
    return (object instanceof PublicCloneable) ? type.cast(ObjectUtilities.clone(object)) : null;
}