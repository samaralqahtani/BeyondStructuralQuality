private static Object cloneRequiredGenerator(Object generator, String message)
        throws CloneNotSupportedException {
    if (generator == null) {
        return null;
    }
    if (!(generator instanceof PublicCloneable)) {
        throw new CloneNotSupportedException(message);
    }
    return ((PublicCloneable) generator).clone();
}

private static ObjectList cloneObjectList(ObjectList list)
        throws CloneNotSupportedException {
    return list != null ? (ObjectList) list.clone() : null;
}

private static Object clonePublicCloneable(Object object)
        throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return ObjectUtilities.clone(object);
    }
    return object;
}

public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone
            = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = (CategoryItemLabelGenerator)
            cloneRequiredGenerator(
                    this.itemLabelGenerator,
                    "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList
            = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = (CategoryItemLabelGenerator)
            cloneRequiredGenerator(
                    this.baseItemLabelGenerator,
                    "ItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = (CategoryToolTipGenerator)
            cloneRequiredGenerator(
                    this.toolTipGenerator,
                    "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList
            = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = (CategoryToolTipGenerator)
            cloneRequiredGenerator(
                    this.baseToolTipGenerator,
                    "Base tool tip generator not cloneable.");

    clone.itemURLGenerator = (CategoryURLGenerator)
            cloneRequiredGenerator(
                    this.itemURLGenerator,
                    "Item URL generator not cloneable.");
    clone.itemURLGeneratorList
            = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = (CategoryURLGenerator)
            cloneRequiredGenerator(
                    this.baseItemURLGenerator,
                    "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator = (CategorySeriesLabelGenerator)
            clonePublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = (CategorySeriesLabelGenerator)
            clonePublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = (CategorySeriesLabelGenerator)
            clonePublicCloneable(this.legendItemURLGenerator);

    return clone;
}