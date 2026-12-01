public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = (CategoryItemLabelGenerator) clonePublicCloneable(this.itemLabelGenerator, "ItemLabelGenerator");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = (CategoryItemLabelGenerator) clonePublicCloneable(this.baseItemLabelGenerator, "BaseItemLabelGenerator");

    clone.toolTipGenerator = (CategoryToolTipGenerator) clonePublicCloneable(this.toolTipGenerator, "ToolTipGenerator");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = (CategoryToolTipGenerator) clonePublicCloneable(this.baseToolTipGenerator, "BaseToolTipGenerator");

    clone.itemURLGenerator = (CategoryURLGenerator) clonePublicCloneable(this.itemURLGenerator, "ItemURLGenerator");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = (CategoryURLGenerator) clonePublicCloneable(this.baseItemURLGenerator, "BaseItemURLGenerator");

    clone.legendItemLabelGenerator = (CategorySeriesLabelGenerator) clonePublicCloneable(this.legendItemLabelGenerator, null);
    clone.legendItemToolTipGenerator = (CategorySeriesLabelGenerator) clonePublicCloneable(this.legendItemToolTipGenerator, null);
    clone.legendItemURLGenerator = (CategorySeriesLabelGenerator) clonePublicCloneable(this.legendItemURLGenerator, null);

    return clone;
}

private PublicCloneable clonePublicCloneable(Object object, String objectName) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return (PublicCloneable) ((PublicCloneable) object).clone();
    } else if (object != null && objectName != null) {
        throw new CloneNotSupportedException(objectName + " not cloneable.");
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) {
    return (list != null) ? (ObjectList) list.clone() : null;
}