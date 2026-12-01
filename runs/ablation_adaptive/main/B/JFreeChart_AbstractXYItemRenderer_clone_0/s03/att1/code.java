@Override
protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    clone.itemLabelGenerator = cloneItemLabelGenerator(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneObjectList(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneItemLabelGenerator(this.baseItemLabelGenerator);
    clone.toolTipGenerator = cloneToolTipGenerator(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneObjectList(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneToolTipGenerator(this.baseToolTipGenerator);
    clone.legendItemLabelGenerator = cloneLegendItemLabelGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneLegendItemLabelGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneLegendItemLabelGenerator(this.legendItemURLGenerator);
    clone.foregroundAnnotations = cloneAnnotations(this.foregroundAnnotations);
    clone.backgroundAnnotations = cloneAnnotations(this.backgroundAnnotations);
    return clone;
}

private XYItemLabelGenerator cloneItemLabelGenerator(XYItemLabelGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (XYItemLabelGenerator) ((PublicCloneable) generator).clone();
    }
    return null;
}

private ObjectList cloneObjectList(ObjectList list) throws CloneNotSupportedException {
    return (ObjectList) list.clone();
}

private XYToolTipGenerator cloneToolTipGenerator(XYToolTipGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (XYToolTipGenerator) ((PublicCloneable) generator).clone();
    }
    return null;
}

private XYSeriesLabelGenerator cloneLegendItemLabelGenerator(XYSeriesLabelGenerator generator) throws CloneNotSupportedException {
    if (generator != null && generator instanceof PublicCloneable) {
        return (XYSeriesLabelGenerator) ObjectUtilities.clone(generator);
    }
    return null;
}

private List cloneAnnotations(List annotations) throws CloneNotSupportedException {
    return (List) ObjectUtilities.deepClone(annotations);
}