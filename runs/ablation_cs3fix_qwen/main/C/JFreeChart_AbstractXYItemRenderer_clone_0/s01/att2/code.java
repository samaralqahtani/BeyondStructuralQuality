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

    clone.legendItemLabelGenerator = cloneSeriesLabelGenerator(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneSeriesLabelGenerator(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneSeriesLabelGenerator(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private XYItemLabelGenerator cloneItemLabelGenerator(XYItemLabelGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        try {
            return (XYItemLabelGenerator) ((PublicCloneable) generator).clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }
    return null;
}

private XYToolTipGenerator cloneToolTipGenerator(XYToolTipGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        try {
            return (XYToolTipGenerator) ((PublicCloneable) generator).clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }
    return null;
}

private XYSeriesLabelGenerator cloneSeriesLabelGenerator(XYSeriesLabelGenerator generator) {
    if (generator != null && generator instanceof PublicCloneable) {
        try {
            return (XYSeriesLabelGenerator) ((PublicCloneable) generator).clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }
    return null;
}