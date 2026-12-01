public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();
    clone.itemLabelGenerator = cloneItemLabelGenerator(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneItemLabelGenerator(this.baseItemLabelGenerator);
    clone.toolTipGenerator = cloneToolTipGenerator(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneToolTipGenerator(this.baseToolTipGenerator);
    clone.itemURLGenerator = cloneURLGenerator(this.itemURLGenerator);
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneURLGenerator(this.baseItemURLGenerator);
    clone.legendItemLabelGenerator = cloneLegendItemLabelGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendItemLabelGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendItemLabelGenerator(this.legendItemURLGenerator);
    return clone;
}

private CategoryItemLabelGenerator cloneItemLabelGenerator(CategoryItemLabelGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (CategoryItemLabelGenerator) ((PublicCloneable) generator).clone();
    } else if (generator != null) {
        throw new CloneNotSupportedException("ItemLabelGenerator not cloneable.");
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    return list != null ? (ObjectList) list.clone() : null;
}

private CategoryToolTipGenerator cloneToolTipGenerator(CategoryToolTipGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (CategoryToolTipGenerator) ((PublicCloneable) generator).clone();
    } else if (generator != null) {
        throw new CloneNotSupportedException("Tool tip generator not cloneable.");
    }
    return null;
}

private CategoryURLGenerator cloneURLGenerator(CategoryURLGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (CategoryURLGenerator) ((PublicCloneable) generator).clone();
    } else if (generator != null) {
        throw new CloneNotSupportedException("Item URL generator not cloneable.");
    }
    return null;
}

private CategorySeriesLabelGenerator cloneLegendItemLabelGenerator(CategorySeriesLabelGenerator generator) {
    return generator instanceof PublicCloneable ? (CategorySeriesLabelGenerator) ObjectUtilities.clone(generator) : null;
}