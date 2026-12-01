@Override
protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneItemLabelGenerator(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneItemLabelGenerator(this.baseItemLabelGenerator);

    clone.toolTipGenerator = cloneToolTipGenerator(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneToolTipGenerator(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneLegendItemGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendItemGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendItemGenerator(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private XYItemLabelGenerator cloneItemLabelGenerator(XYItemLabelGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (XYItemLabelGenerator) pc.clone();
    }
    return null;
}

private XYToolTipGenerator cloneToolTipGenerator(XYToolTipGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (XYToolTipGenerator) pc.clone();
    }
    return null;
}

private XYSeriesLabelGenerator cloneLegendItemGenerator(XYSeriesLabelGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return null;
}