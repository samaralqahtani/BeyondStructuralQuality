public Object clone() throws CloneNotSupportedException {
    AbstractCategoryItemRenderer clone = (AbstractCategoryItemRenderer) super.clone();

    clone.itemLabelGenerator = cloneIfPossible(this.itemLabelGenerator, CategoryItemLabelGenerator.class);
    clone.itemLabelGeneratorList = cloneIfPossible(this.itemLabelGeneratorList, ObjectList.class);
    clone.baseItemLabelGenerator = cloneIfPossible(this.baseItemLabelGenerator, CategoryItemLabelGenerator.class);
    clone.toolTipGenerator = cloneIfPossible(this.toolTipGenerator, CategoryToolTipGenerator.class);
    clone.toolTipGeneratorList = cloneIfPossible(this.toolTipGeneratorList, ObjectList.class);
    clone.baseToolTipGenerator = cloneIfPossible(this.baseToolTipGenerator, CategoryToolTipGenerator.class);
    clone.itemURLGenerator = cloneIfPossible(this.itemURLGenerator, CategoryURLGenerator.class);
    clone.itemURLGeneratorList = cloneIfPossible(this.itemURLGeneratorList, ObjectList.class);
    clone.baseItemURLGenerator = cloneIfPossible(this.baseItemURLGenerator, CategoryURLGenerator.class);
    clone.legendItemLabelGenerator = cloneIfPossible(this.legendItemLabelGenerator, CategorySeriesLabelGenerator.class);
    clone.legendItemToolTipGenerator = cloneIfPossible(this.legendItemToolTipGenerator, CategorySeriesLabelGenerator.class);
    clone.legendItemURLGenerator = cloneIfPossible(this.legendItemURLGenerator, CategorySeriesLabelGenerator.class);

    return clone;
}

private <T> T cloneIfPossible(Object object, Class<T> type) throws CloneNotSupportedException {
    if (object != null && object instanceof PublicCloneable) {
        return type.cast(((PublicCloneable) object).clone());
    } else if (object != null) {
        throw new CloneNotSupportedException(object.getClass().getName() + " not cloneable.");
    } else {
        return null;
    }
}