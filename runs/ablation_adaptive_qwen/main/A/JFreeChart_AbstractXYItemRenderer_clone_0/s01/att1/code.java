protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    // 'plot' : just retain reference, not a deep copy

    clone.itemLabelGenerator = cloneGenerator(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneGenerator(this.baseItemLabelGenerator);

    clone.toolTipGenerator = cloneGenerator(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneGenerator(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneLegendGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendGenerator(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private <T> T cloneGenerator(T generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (T) pc.clone();
    }
    return generator;
}

private XYSeriesLabelGenerator cloneLegendGenerator(XYSeriesLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return generator;
}