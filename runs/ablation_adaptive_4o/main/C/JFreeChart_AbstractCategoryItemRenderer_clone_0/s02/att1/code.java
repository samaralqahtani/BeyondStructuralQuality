@Override
public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPossible(this.itemLabelGenerator, "ItemLabelGenerator");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = cloneIfPossible(this.baseItemLabelGenerator, "BaseItemLabelGenerator");

    clone.toolTipGenerator = cloneIfPossible(this.toolTipGenerator, "ToolTipGenerator");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = cloneIfPossible(this.baseToolTipGenerator, "BaseToolTipGenerator");

    clone.itemURLGenerator = cloneIfPossible(this.itemURLGenerator, "ItemURLGenerator");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = cloneIfPossible(this.baseItemURLGenerator, "BaseItemURLGenerator");

    clone.legendItemLabelGenerator = clonePublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = clonePublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = clonePublicCloneable(this.legendItemURLGenerator);

    return clone;
}

private <T> T cloneIfPossible(T object, String objectName) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return (T) ((PublicCloneable) object).clone();
    } else if (object != null) {
        throw new CloneNotSupportedException(objectName + " not cloneable.");
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) {
    return list != null ? (ObjectList) list.clone() : null;
}

private <T> T clonePublicCloneable(T object) {
    return object instanceof PublicCloneable ? (T) ObjectUtilities.clone(object) : null;
}