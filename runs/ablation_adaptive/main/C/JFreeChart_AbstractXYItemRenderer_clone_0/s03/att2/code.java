protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();

    clone.itemLabelGenerator = clonePublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = clonePublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = clonePublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = clonePublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = clonePublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = clonePublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = clonePublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private XYItemLabelGenerator clonePublicCloneable(XYItemLabelGenerator object) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) object;
        return (XYItemLabelGenerator) pc.clone();
    }
    return object;
}

private XYToolTipGenerator clonePublicCloneable(XYToolTipGenerator object) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) object;
        return (XYToolTipGenerator) pc.clone();
    }
    return object;
}

private XYSeriesLabelGenerator clonePublicCloneable(XYSeriesLabelGenerator object) throws CloneNotSupportedException {
    if (object instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) object;
        return (XYSeriesLabelGenerator) pc.clone();
    }
    return object;
}