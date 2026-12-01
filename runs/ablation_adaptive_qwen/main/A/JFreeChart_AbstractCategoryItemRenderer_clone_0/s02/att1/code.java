public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneGenerator(this.itemLabelGenerator, "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneGenerator(this.baseItemLabelGenerator, "ItemLabelGenerator not cloneable.");
    
    clone.toolTipGenerator = cloneGenerator(this.toolTipGenerator, "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneGenerator(this.baseToolTipGenerator, "Base tool tip generator not cloneable.");
    
    clone.itemURLGenerator = cloneGenerator(this.itemURLGenerator, "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneGenerator(this.baseItemURLGenerator, "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator = cloneLegendGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendGenerator(this.legendItemURLGenerator);

    return clone;
}

private <T> T cloneGenerator(T generator, String errorMessage) throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (T) pc.clone();
        } else {
            throw new CloneNotSupportedException(errorMessage);
        }
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    if (list != null) {
        return (ObjectList) list.clone();
    }
    return null;
}

private CategorySeriesLabelGenerator cloneLegendGenerator(CategorySeriesLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        return (CategorySeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return generator;
}