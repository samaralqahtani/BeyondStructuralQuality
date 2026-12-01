public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPossible(this.itemLabelGenerator, CategoryItemLabelGenerator.class, "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = cloneIfPossible(this.baseItemLabelGenerator, CategoryItemLabelGenerator.class, "BaseItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = cloneIfPossible(this.toolTipGenerator, CategoryToolTipGenerator.class, "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = cloneIfPossible(this.baseToolTipGenerator, CategoryToolTipGenerator.class, "Base tool tip generator not cloneable.");

    clone.itemURLGenerator = cloneIfPossible(this.itemURLGenerator, CategoryURLGenerator.class, "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = cloneIfPossible(this.baseItemURLGenerator, CategoryURLGenerator.class, "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator = cloneIfPublicCloneable(this.legendItemLabelGenerator, CategorySeriesLabelGenerator.class);
    clone.legendItemToolTipGenerator = cloneIfPublicCloneable(this.legendItemToolTipGenerator, CategorySeriesLabelGenerator.class);
    clone.legendItemURLGenerator = cloneIfPublicCloneable(this.legendItemURLGenerator, CategorySeriesLabelGenerator.class);

    return clone;
}

private <T> T cloneIfPossible(Object source, Class<T> targetType, String errorMessage) throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    if (source instanceof PublicCloneable) {
        return targetType.cast(((PublicCloneable) source).clone());
    } else {
        throw new CloneNotSupportedException(errorMessage);
    }
}

private ObjectList cloneObjectList(ObjectList sourceList) {
    return sourceList != null ? (ObjectList) sourceList.clone() : null;
}

private <T> T cloneIfPublicCloneable(Object source, Class<T> targetType) {
    return source instanceof PublicCloneable ? targetType.cast(ObjectUtilities.clone(source)) : null;
}