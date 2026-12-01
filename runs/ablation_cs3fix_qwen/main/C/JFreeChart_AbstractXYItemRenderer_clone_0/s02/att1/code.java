protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    // 'plot' : just retain reference, not a deep copy

    clone.itemLabelGenerator = cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    
    clone.baseItemLabelGenerator = cloneIfPublicCloneable(this.baseItemLabelGenerator);
    clone.toolTipGenerator = cloneIfPublicCloneable(this.toolTipGenerator);
    
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneLegendGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendGenerator(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private XYItemLabelGenerator cloneIfPublicCloneable(XYItemLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        try {
            PublicCloneable pc = (PublicCloneable) generator;
            return (XYItemLabelGenerator) pc.clone();
        } catch (CloneNotSupportedException e) {
            // Should not happen as we checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    return generator;
}

private XYToolTipGenerator cloneIfPublicCloneable(XYToolTipGenerator generator) {
    if (generator instanceof PublicCloneable) {
        try {
            PublicCloneable pc = (PublicCloneable) generator;
            return (XYToolTipGenerator) pc.clone();
        } catch (CloneNotSupportedException e) {
            // Should not happen as we checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    return generator;
}

private XYSeriesLabelGenerator cloneLegendGenerator(XYSeriesLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return generator;
}