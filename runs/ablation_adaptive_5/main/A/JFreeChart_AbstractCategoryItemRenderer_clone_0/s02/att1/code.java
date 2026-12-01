@Override
public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone =
            (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneRequired(
            this.itemLabelGenerator,
            "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneRequired(
            this.baseItemLabelGenerator,
            "ItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = cloneRequired(
            this.toolTipGenerator,
            "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneRequired(
            this.baseToolTipGenerator,
            "Base tool tip generator not cloneable.");

    clone.itemURLGenerator = cloneRequired(
            this.itemURLGenerator,
            "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneRequired(
            this.baseItemURLGenerator,
            "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator =
            cloneIfPubliclyCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator =
            cloneIfPubliclyCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator =
            cloneIfPubliclyCloneable(this.legendItemURLGenerator);

    return clone;
}

@SuppressWarnings("unchecked")
private static <T> T cloneRequired(T value, String errorMessage)
        throws CloneNotSupportedException {
    if (value == null) {
        return null;
    }
    if (!(value instanceof PublicCloneable)) {
        throw new CloneNotSupportedException(errorMessage);
    }
    return (T) ((PublicCloneable) value).clone();
}

private static ObjectList cloneList(ObjectList list)
        throws CloneNotSupportedException {
    return list == null ? null : (ObjectList) list.clone();
}

@SuppressWarnings("unchecked")
private static <T> T cloneIfPubliclyCloneable(T value)
        throws CloneNotSupportedException {
    if (!(value instanceof PublicCloneable)) {
        return value;
    }
    return (T) ObjectUtilities.clone(value);
}