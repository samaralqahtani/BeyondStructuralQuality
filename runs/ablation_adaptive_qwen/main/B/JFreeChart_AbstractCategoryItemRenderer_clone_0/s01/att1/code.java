public Object clone() throws CloneNotSupportedException
{
    AbstractCategoryItemRenderer clone
        = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneGenerator(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    
    if (this.baseItemLabelGenerator != null) {
        clone.baseItemLabelGenerator = cloneGenerator(this.baseItemLabelGenerator);
    }

    clone.toolTipGenerator = cloneGenerator(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    
    if (this.baseToolTipGenerator != null) {
        clone.baseToolTipGenerator = cloneGenerator(this.baseToolTipGenerator);
    }

    clone.itemURLGenerator = cloneGenerator(this.itemURLGenerator);
    clone.itemURLGeneratorList = cloneObjectList(this.itemURLGeneratorList);
    
    if (this.baseItemURLGenerator != null) {
        clone.baseItemURLGenerator = cloneGenerator(this.baseItemURLGenerator);
    }

    clone.legendItemLabelGenerator = cloneLegendGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendGenerator(this.legendItemURLGenerator);
    
    return clone;
}

private CategoryItemLabelGenerator cloneGenerator(CategoryItemLabelGenerator generator) 
    throws CloneNotSupportedException {
    if (generator == null) {
        return null;
    }
    if (generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (CategoryItemLabelGenerator) pc.clone();
    } else {
        throw new CloneNotSupportedException("ItemLabelGenerator not cloneable.");
    }
}

private CategoryToolTipGenerator cloneGenerator(CategoryToolTipGenerator generator) 
    throws CloneNotSupportedException {
    if (generator == null) {
        return null;
    }
    if (generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (CategoryToolTipGenerator) pc.clone();
    } else {
        throw new CloneNotSupportedException("Tool tip generator not cloneable.");
    }
}

private CategoryURLGenerator cloneGenerator(CategoryURLGenerator generator) 
    throws CloneNotSupportedException {
    if (generator == null) {
        return null;
    }
    if (generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (CategoryURLGenerator) pc.clone();
    } else {
        throw new CloneNotSupportedException("Item URL generator not cloneable.");
    }
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    if (list == null) {
        return null;
    }
    return (ObjectList) list.clone();
}

private CategorySeriesLabelGenerator cloneLegendGenerator(CategorySeriesLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        return (CategorySeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return generator;
}