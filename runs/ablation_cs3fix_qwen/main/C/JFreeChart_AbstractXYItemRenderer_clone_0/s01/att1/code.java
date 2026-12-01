protected Object clone() throws CloneNotSupportedException
{
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    // 'plot' : just retain reference, not a deep copy

    clone.itemLabelGenerator = cloneIfPublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = (ObjectList) this.itemLabelGeneratorList.clone();
    clone.baseItemLabelGenerator = cloneIfPublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = cloneIfPublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = (ObjectList) this.toolTipGeneratorList.clone();
    clone.baseToolTipGenerator = cloneIfPublicCloneable(this.baseToolTipGenerator);

    clone.legendItemLabelGenerator = cloneIfPublicCloneable(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneIfPublicCloneable(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneIfPublicCloneable(this.legendItemURLGenerator);

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(this.backgroundAnnotations);

    return clone;
}

private XYItemLabelGenerator cloneIfPublicCloneable(Object obj) {
    if (obj != null && obj instanceof PublicCloneable) {
        try {
            return (XYItemLabelGenerator) ((PublicCloneable) obj).clone();
        } catch (CloneNotSupportedException e) {
            // This should not happen as we checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    return null;
}