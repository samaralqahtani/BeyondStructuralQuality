public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone
            = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = (CategoryItemLabelGenerator)
            cloneRequired(this.itemLabelGenerator,
                    "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = (CategoryItemLabelGenerator)
            cloneRequired(this.baseItemLabelGenerator,
                    "ItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = (CategoryToolTipGenerator)
            cloneRequired(this.toolTipGenerator,
                    "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = (CategoryToolTipGenerator)
            cloneRequired(this.baseToolTipGenerator,
                    "Base tool tip generator not cloneable.");

    clone.itemURLGenerator = (CategoryURLGenerator)
            cloneRequired(this.itemURLGenerator,
                    "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = (CategoryURLGenerator)
            cloneRequired(this.baseItemURLGenerator,
                    "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator = (CategorySeriesLabelGenerator)
            cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = (CategorySeriesLabelGenerator)
            cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = (CategorySeriesLabelGenerator)
            cloneIfPublicCloneable(this.legendItemURLGenerator);

    return clone;
}

private Object cloneRequired(Object object, String message)
        throws CloneNotSupportedException {
    if (object == null) {
        return null;
    }
    if (!(object instanceof PublicCloneable)) {
        throw new CloneNotSupportedException(message);
    }
    return ((PublicCloneable) object).clone();
}

private Object cloneIfPublicCloneable(Object object)
        throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return ObjectUtilities.clone(object);
    }
    return object;
}

private ObjectList cloneList(ObjectList list)
        throws CloneNotSupportedException {
    if (list == null) {
        return null;
    }
    return (ObjectList) list.clone();
}