public Object clone() {
    AbstractCategoryItemRenderer clone;
    try {
        clone = (AbstractCategoryItemRenderer) super.clone();
    } catch (CloneNotSupportedException e) {
        throw new RuntimeException("Failed to clone AbstractCategoryItemRenderer", e);
    }

    clone.itemLabelGenerator = safelyClonePublicCloneable(this.itemLabelGenerator);
    clone.itemLabelGeneratorList = safelyCloneObjectList(this.itemLabelGeneratorList);

    clone.baseItemLabelGenerator = safelyClonePublicCloneable(this.baseItemLabelGenerator);

    clone.toolTipGenerator = safelyClonePublicCloneable(this.toolTipGenerator);
    clone.toolTipGeneratorList = safelyCloneObjectList(this.toolTipGeneratorList);

    clone.baseToolTipGenerator = safelyClonePublicCloneable(this.baseToolTipGenerator);

    clone.itemURLGenerator = safelyClonePublicCloneable(this.itemURLGenerator);
    clone.itemURLGeneratorList = safelyCloneObjectList(this.itemURLGeneratorList);

    clone.baseItemURLGenerator = safelyClonePublicCloneable(this.baseItemURLGenerator);

    clone.legendItemLabelGenerator = safelyClonePublicCloneableWithoutException(this.legendItemLabelGenerator);
    clone.legendItemToolTipGenerator = safelyClonePublicCloneableWithoutException(this.legendItemToolTipGenerator);
    clone.legendItemURLGenerator = safelyClonePublicCloneableWithoutException(this.legendItemURLGenerator);

    return clone;
}

private <T> T safelyClonePublicCloneable(T object) {
    if (object instanceof PublicCloneable) {
        try {
            return (T) ((PublicCloneable) object).clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException("Failed to clone PublicCloneable object", e);
        }
    }
    return null;
}

private ObjectList safelyCloneObjectList(ObjectList list) {
    try {
        return (list != null) ? (ObjectList) list.clone() : null;
    } catch (CloneNotSupportedException e) {
        throw new RuntimeException("Failed to clone ObjectList", e);
    }
}

private <T> T safelyClonePublicCloneableWithoutException(T object) {
    return (object instanceof PublicCloneable) ? (T) ObjectUtilities.clone(object) : null;
}