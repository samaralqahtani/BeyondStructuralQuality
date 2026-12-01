public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = clonePublicCloneable(this.itemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = clonePublicCloneable(this.baseItemLabelGenerator, "Base ItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = clonePublicCloneable(this.toolTipGenerator, "ToolTipGenerator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = clonePublicCloneable(this.baseToolTipGenerator, "Base ToolTipGenerator not cloneable.");

    clone.itemURLGenerator = clonePublicCloneable(this.itemURLGenerator, "Item URL Generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = clonePublicCloneable(this.baseItemURLGenerator, "Base Item URL Generator not cloneable.");

    clone.legendItemLabelGenerator = clonePublicCloneableWithoutException(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = clonePublicCloneableWithoutException(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = clonePublicCloneableWithoutException(this.legendItemURLGenerator);

    return clone;
}

private CategoryItemLabelGenerator clonePublicCloneable(CategoryItemLabelGenerator object, String errorMessage) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return (CategoryItemLabelGenerator) ((PublicCloneable) object).clone();
    } else if (object != null) {
        throw new CloneNotSupportedException(errorMessage);
    }
    return null;
}

private CategoryToolTipGenerator clonePublicCloneable(CategoryToolTipGenerator object, String errorMessage) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return (CategoryToolTipGenerator) ((PublicCloneable) object).clone();
    } else if (object != null) {
        throw new CloneNotSupportedException(errorMessage);
    }
    return null;
}

private CategoryURLGenerator clonePublicCloneable(CategoryURLGenerator object, String errorMessage) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        return (CategoryURLGenerator) ((PublicCloneable) object).clone();
    } else if (object != null) {
        throw new CloneNotSupportedException(errorMessage);
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) {
    return (list != null) ? (ObjectList) list.clone() : null;
}

private CategorySeriesLabelGenerator clonePublicCloneableWithoutException(CategorySeriesLabelGenerator object) {
    return (object instanceof PublicCloneable) ? (CategorySeriesLabelGenerator) ObjectUtilities.clone(object) : null;
}