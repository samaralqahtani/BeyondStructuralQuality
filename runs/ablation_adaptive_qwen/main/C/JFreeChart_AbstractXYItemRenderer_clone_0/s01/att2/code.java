protected Object clone() throws CloneNotSupportedException
{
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

private XYItemLabelGenerator cloneItemLabelGenerator(XYItemLabelGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        try {
            return (XYItemLabelGenerator) pc.clone();
        } catch (CloneNotSupportedException e) {
            // This should not happen as we already checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    return null;
}

private XYToolTipGenerator cloneToolTipGenerator(XYToolTipGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) generator;
        try {
            return (XYToolTipGenerator) pc.clone();
        } catch (CloneNotSupportedException e) {
            // This should not happen as we already checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    return null;
}

private XYSeriesLabelGenerator cloneLegendGenerator(XYSeriesLabelGenerator generator) {
    if (generator instanceof PublicCloneable) {
        return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return generator;
}