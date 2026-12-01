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

    clone.legendItemLabelGenerator = cloneSeriesGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneSeriesGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneSeriesGenerator(this.legendItemURLGenerator);

    return clone;
}

private CategoryItemLabelGenerator cloneGenerator(CategoryItemLabelGenerator generator, String errorMessage) 
        throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (CategoryItemLabelGenerator) pc.clone();
        } else {
            throw new CloneNotSupportedException(errorMessage);
        }
    }
    return null;
}

private CategoryToolTipGenerator cloneGenerator(CategoryToolTipGenerator generator, String errorMessage) 
        throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (CategoryToolTipGenerator) pc.clone();
        } else {
            throw new CloneNotSupportedException(errorMessage);
        }
    }
    return null;
}

private CategoryURLGenerator cloneGenerator(CategoryURLGenerator generator, String errorMessage) 
        throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (CategoryURLGenerator) pc.clone();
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

private CategorySeriesLabelGenerator cloneSeriesGenerator(CategorySeriesLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        return (CategorySeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return generator;
}