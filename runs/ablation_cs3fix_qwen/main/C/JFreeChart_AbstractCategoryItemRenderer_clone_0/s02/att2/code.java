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

    clone.legendItemLabelGenerator = cloneSeriesLabelGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneSeriesLabelGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneSeriesLabelGenerator(this.legendItemURLGenerator);

    return clone;
}

private CategoryItemLabelGenerator cloneItemLabelGenerator(CategoryItemLabelGenerator generator) 
        throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (CategoryItemLabelGenerator) pc.clone();
        } else {
            throw new CloneNotSupportedException("ItemLabelGenerator not cloneable.");
        }
    }
    return null;
}

private CategoryToolTipGenerator cloneToolTipGenerator(CategoryToolTipGenerator generator) 
        throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (CategoryToolTipGenerator) pc.clone();
        } else {
            throw new CloneNotSupportedException("Tool tip generator not cloneable.");
        }
    }
    return null;
}

private CategoryURLGenerator cloneURLGenerator(CategoryURLGenerator generator) 
        throws CloneNotSupportedException {
    if (generator != null) {
        if (generator instanceof PublicCloneable) {
            PublicCloneable pc = (PublicCloneable) generator;
            return (CategoryURLGenerator) pc.clone();
        } else {
            throw new CloneNotSupportedException("Item URL generator not cloneable.");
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

private CategorySeriesLabelGenerator cloneSeriesLabelGenerator(CategorySeriesLabelGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        try {
            return (CategorySeriesLabelGenerator) ObjectUtilities.clone(generator);
        } catch (CloneNotSupportedException e) {
            // This should not happen as we checked for PublicCloneable
            return generator;
        }
    }
    return generator;
}