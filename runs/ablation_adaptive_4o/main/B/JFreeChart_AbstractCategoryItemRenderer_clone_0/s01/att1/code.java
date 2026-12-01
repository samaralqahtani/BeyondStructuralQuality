@Override
public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPossible(this.itemLabelGenerator, CategoryItemLabelGenerator.class, "ItemLabelGenerator");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = cloneIfPossible(this.baseItemLabelGenerator, CategoryItemLabelGenerator.class, "BaseItemLabelGenerator");

    clone.toolTipGenerator = cloneIfPossible(this.toolTipGenerator, CategoryToolTipGenerator.class, "ToolTipGenerator");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = cloneIfPossible(this.baseToolTipGenerator, CategoryToolTipGenerator.class, "BaseToolTipGenerator");

    clone.itemURLGenerator = cloneIfPossible(this.itemURLGenerator, CategoryURLGenerator.class, "ItemURLGenerator");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = cloneIfPossible(this.baseItemURLGenerator, CategoryURLGenerator.class, "BaseItemURLGenerator");

    clone.legendItemLabelGenerator = cloneIfPossible(this.legendItemLabelGenerator, CategorySeriesLabelGenerator.class, "LegendItemLabelGenerator");
    clone.legendItemToolTipGenerator = cloneIfPossible(this.legendItemToolTipGenerator, CategorySeriesLabelGenerator.class, "LegendItemToolTipGenerator");
    clone.legendItemURLGenerator = cloneIfPossible(this.legendItemURLGenerator, CategorySeriesLabelGenerator.class, "LegendItemURLGenerator");

    return clone;
}

private <T> T cloneIfPossible(Object source, Class<T> targetType, String fieldName) throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    if (source instanceof PublicCloneable) {
        return targetType.cast(((PublicCloneable) source).clone());
    }
    throw new CloneNotSupportedException(fieldName + " not cloneable.");
}

private ObjectList cloneObjectList(ObjectList sourceList) {
    return (sourceList != null) ? (ObjectList) sourceList.clone() : null;
}