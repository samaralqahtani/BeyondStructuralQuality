protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    // 'plot' : just retain reference, not a deep copy

    clone.itemLabelGenerator = cloneIfNeeded(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneIfNeeded(this.baseItemLabelGenerator);

    clone.toolTipGenerator = cloneIfNeeded(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneIfNeeded(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneLegendGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendGenerator(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private <T> T cloneIfNeeded(Object obj) {
    if (obj != null && obj instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) obj;
        try {
            return (T) pc.clone();
        } catch (CloneNotSupportedException e) {
            // This should not happen as we checked instanceof PublicCloneable
            throw new RuntimeException(e);
        }
    }
    return null;
}

private XYSeriesLabelGenerator cloneLegendGenerator(Object generator) {
    if (generator instanceof PublicCloneable) {
        return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return null;
}