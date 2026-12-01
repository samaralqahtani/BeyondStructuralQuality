private Object cloneGenerator(Object generator, String message)
        throws CloneNotSupportedException {
    if (generator == null) {
        return null;
    }
    if (!(generator instanceof PublicCloneable)) {
        throw new CloneNotSupportedException(message);
    }
    return ((PublicCloneable) generator).clone();
}

private Object cloneLegendGenerator(Object generator)
        throws CloneNotSupportedException {
    if (generator instanceof PublicCloneable) {
        return ObjectUtilities.clone(generator);
    }
    return generator;
}

public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone
            = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = (CategoryItemLabelGenerator) cloneGenerator(
            this.itemLabelGenerator,
            "ItemLabelGenerator not cloneable.");
    clone.itemLabelGeneratorList = cloneObjectList(
            this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = (CategoryItemLabelGenerator) cloneGenerator(
            this.baseItemLabelGenerator,
            "ItemLabelGenerator not cloneable.");

    clone.toolTipGenerator = (CategoryToolTipGenerator) cloneGenerator(
            this.toolTipGenerator,
            "Tool tip generator not cloneable.");
    clone.toolTipGeneratorList = cloneObjectList(
            this.toolTipGeneratorList);
    clone.baseToolTipGenerator = (CategoryToolTipGenerator) cloneGenerator(
            this.baseToolTipGenerator,
            "Base tool tip generator not cloneable.");

    clone.itemURLGenerator = (CategoryURLGenerator) cloneGenerator(
            this.itemURLGenerator,
            "Item URL generator not cloneable.");
    clone.itemURLGeneratorList = cloneObjectList(
            this.itemURLGeneratorList);
    clone.baseItemURLGenerator = (CategoryURLGenerator) cloneGenerator(
            this.baseItemURLGenerator,
            "Base item URL generator not cloneable.");

    clone.legendItemLabelGenerator
            = (CategorySeriesLabelGenerator) cloneLegendGenerator(
                    this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator
            = (CategorySeriesLabelGenerator) cloneLegendGenerator(
                    this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator
            = (CategorySeriesLabelGenerator) cloneLegendGenerator(
                    this.legendItemURLGenerator);

    return clone;
}

private ObjectList cloneObjectList(ObjectList list)
        throws CloneNotSupportedException {
    return list != null ? (ObjectList) list.clone() : null;
}