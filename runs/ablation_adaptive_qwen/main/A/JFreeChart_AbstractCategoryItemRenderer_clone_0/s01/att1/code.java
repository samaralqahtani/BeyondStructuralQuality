public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    // Clone item label generators
    clone.itemLabelGenerator = cloneItemLabelGenerator(this.itemLabelGenerator);
    if (this.itemLabelGeneratorList != null) {
        clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    }
    clone.baseItemLabelGenerator = cloneItemLabelGenerator(this.baseItemLabelGenerator);

    // Clone tool tip generators
    clone.toolTipGenerator = cloneToolTipGenerator(this.toolTipGenerator);
    if (this.toolTipGeneratorList != null) {
        clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    }
    clone.baseToolTipGenerator = cloneToolTipGenerator(this.baseToolTipGenerator);

    // Clone URL generators
    clone.itemURLGenerator = cloneURLGenerator(this.itemURLGenerator);
    if (this.itemURLGeneratorList != null) {
        clone.itemURLGeneratorList = (ObjectList) this.itemURLGeneratorList.clone();
    }
    clone.baseItemURLGenerator = cloneURLGenerator(this.baseItemURLGenerator);

    // Clone legend generators
    cloneLegendGenerators(clone);

    return clone;
}

private CategoryItemLabelGenerator cloneItemLabelGenerator(CategoryItemLabelGenerator generator) 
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

private CategoryToolTipGenerator cloneToolTipGenerator(CategoryToolTipGenerator generator) 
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

private CategoryURLGenerator cloneURLGenerator(CategoryURLGenerator generator) 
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

private void cloneLegendGenerators(AbstractCategoryItemRenderer clone) {
    if (this.legendItemLabelGenerator instanceof PublicCloneable) {
        clone.legendItemLabelGenerator = (CategorySeriesLabelGenerator)
                ObjectUtilities.clone(this.legendItemLabelGenerator);
    }
    if (this.legendItemToolTipGenerator instanceof PublicCloneable) {
        clone.legendItemToolTipGenerator = (CategorySeriesLabelGenerator)
                ObjectUtilities.clone(this.legendItemToolTipGenerator);
    }
    if (this.legendItemURLGenerator instanceof PublicCloneable) {
        clone.legendItemURLGenerator = (CategorySeriesLabelGenerator)
                ObjectUtilities.clone(this.legendItemURLGenerator);
    }
}