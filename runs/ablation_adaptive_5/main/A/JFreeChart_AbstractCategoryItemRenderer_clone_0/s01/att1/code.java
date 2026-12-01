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
            cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator =
            cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator =
            cloneIfPublicCloneable(this.legendItemURLGenerator);

    return clone;
}

@SuppressWarnings("unchecked")
private static <T> T cloneRequired(T source, String errorMessage)
        throws CloneNotSupportedException {
    if (source == null) {
        return null;
    }
    if (!(source instanceof PublicCloneable)) {
        throw new CloneNotSupportedException(errorMessage);
    }
    return (T) ((PublicCloneable) source).clone();
}

private static ObjectList cloneList(ObjectList source)
        throws CloneNotSupportedException {
    return source != null ? (ObjectList) source.clone() : null;
}

@SuppressWarnings("unchecked")
private static <T> T cloneIfPublicCloneable(T source)
        throws CloneNotSupportedException {
    if (!(source instanceof PublicCloneable)) {
        return source;
    }
    return (T) ObjectUtilities.clone(source);
}