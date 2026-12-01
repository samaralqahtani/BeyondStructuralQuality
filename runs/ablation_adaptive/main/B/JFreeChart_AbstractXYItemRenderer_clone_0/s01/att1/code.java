@Override
protected Object clone() throws CloneNotSupportedException {
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    cloneItemLabelGenerator(clone);
    cloneToolTipGenerator(clone);
    cloneLegendItemGenerators(clone);
    cloneAnnotations(clone);
    return clone;
}

private void cloneItemLabelGenerator(AbstractXYItemRenderer clone) throws CloneNotSupportedException {
    if (this.itemLabelGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.itemLabelGenerator;
        clone.itemLabelGenerator = (XYItemLabelGenerator) pc.clone();
    }
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    if (this.baseItemLabelGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.baseItemLabelGenerator;
        clone.baseItemLabelGenerator = (XYItemLabelGenerator) pc.clone();
    }
}

private void cloneToolTipGenerator(AbstractXYItemRenderer clone) throws CloneNotSupportedException {
    if (this.toolTipGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.toolTipGenerator;
        clone.toolTipGenerator = (XYToolTipGenerator) pc.clone();
    }
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    if (this.baseToolTipGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.baseToolTipGenerator;
        clone.baseToolTipGenerator = (XYToolTipGenerator) pc.clone();
    }
}

private void cloneLegendItemGenerators(AbstractXYItemRenderer clone) {
    if (clone.legendItemLabelGenerator instanceof PublicCloneable) {
        clone.legendItemLabelGenerator = (XYSeriesLabelGenerator)
                ObjectUtilities.clone(this.legendItemLabelGenerator);
    }
    if (clone.legendItemToolTipGenerator instanceof PublicCloneable) {
        clone.legendItemToolTipGenerator = (XYSeriesLabelGenerator)
                ObjectUtilities.clone(this.legendItemToolTipGenerator);
    }
    if (clone.legendItemURLGenerator instanceof PublicCloneable) {
        clone.legendItemURLGenerator = (XYSeriesLabelGenerator)
                ObjectUtilities.clone(this.legendItemURLGenerator);
    }
}

private void cloneAnnotations(AbstractXYItemRenderer clone) {
    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);
}