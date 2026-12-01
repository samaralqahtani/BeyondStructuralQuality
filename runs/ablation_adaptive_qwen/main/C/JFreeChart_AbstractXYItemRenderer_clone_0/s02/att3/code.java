protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    // 'plot' : just retain reference, not a deep copy

    clone.itemLabelGenerator = cloneItemLabelGenerator(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneItemLabelGenerator(this.baseItemLabelGenerator);

    clone.toolTipGenerator = cloneToolTipGenerator(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneToolTipGenerator(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneLegendGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendGenerator(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private XYItemLabelGenerator cloneItemLabelGenerator(XYItemLabelGenerator generator) 
        throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (XYItemLabelGenerator) pc.clone();
    }
    return null;
}

private XYToolTipGenerator cloneToolTipGenerator(XYToolTipGenerator generator) 
        throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        return (XYToolTipGenerator) pc.clone();
    }
    return null;
}

private XYSeriesLabelGenerator cloneLegendGenerator(XYSeriesLabelGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        try {
            return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
        } catch (CloneNotSupportedException e) {
            // This should not happen as we checked for PublicCloneable
            throw new RuntimeException("Clone failed for PublicCloneable object", e);
        }
    }
    return generator;
}