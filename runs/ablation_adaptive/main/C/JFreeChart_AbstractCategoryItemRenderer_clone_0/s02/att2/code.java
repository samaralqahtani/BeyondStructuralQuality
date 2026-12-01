public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPossible(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = cloneIfPossible(this.itemLabelGeneratorList);
    clone.baseItemLabelGenerator = cloneIfPossible(this.baseItemLabelGenerator);
    clone.toolTipGenerator = cloneIfPossible(this.toolTipGenerator);
    clone.toolTipGeneratorList = cloneIfPossible(this.toolTipGeneratorList);
    clone.baseToolTipGenerator = cloneIfPossible(this.baseToolTipGenerator);
    clone.itemURLGenerator = cloneIfPossible(this.itemURLGenerator);
    clone.itemURLGeneratorList = cloneIfPossible(this.itemURLGeneratorList);
    clone.baseItemURLGenerator = cloneIfPossible(this.baseItemURLGenerator);
    clone.legendItemLabelGenerator = cloneIfPossible(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = cloneIfPossible(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = cloneIfPossible(this.legendItemURLGenerator);

    return clone;
}

private Object cloneIfPossible(Object object) throws CloneNotSupportedException {
    if (object != null && object instanceof PublicCloneable) {
        return ((PublicCloneable) object).clone();
    } else if (object != null) {
        throw new CloneNotSupportedException(object.getClass().getName() + " not cloneable.");
    } else {
        return null;
    }
}