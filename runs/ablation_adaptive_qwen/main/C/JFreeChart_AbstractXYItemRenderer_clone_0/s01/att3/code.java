protected Object clone() throws CloneNotSupportedException
{
    AbstractXYItemRenderer clone = (AbstractXYItemRenderer) super.clone();
    // 'plot' : just retain reference, not a deep copy

    if (this.itemLabelGenerator != null
            && this.itemLabelGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.itemLabelGenerator;
        try {
            clone.itemLabelGenerator = (XYItemLabelGenerator) pc.clone();
        }
        catch (CloneNotSupportedException e) {
            // This should not happen as we already checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    clone.itemLabelGeneratorList
            = (ObjectList) this.itemLabelGeneratorList.clone();
    if (this.baseItemLabelGenerator != null
            && this.baseItemLabelGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.baseItemLabelGenerator;
        try {
            clone.baseItemLabelGenerator = (XYItemLabelGenerator) pc.clone();
        }
        catch (CloneNotSupportedException e) {
            // This should not happen as we already checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }

    if (this.toolTipGenerator != null
            && this.toolTipGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.toolTipGenerator;
        try {
            clone.toolTipGenerator = (XYToolTipGenerator) pc.clone();
        }
        catch (CloneNotSupportedException e) {
            // This should not happen as we already checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }
    clone.toolTipGeneratorList
            = (ObjectList) this.toolTipGeneratorList.clone();
    if (this.baseToolTipGenerator != null
            && this.baseToolTipGenerator instanceof PublicCloneable) {
        PublicCloneable pc = (PublicCloneable) this.baseToolTipGenerator;
        try {
            clone.baseToolTipGenerator = (XYToolTipGenerator) pc.clone();
        }
        catch (CloneNotSupportedException e) {
            // This should not happen as we already checked for PublicCloneable
            throw new RuntimeException(e);
        }
    }

    if (this.legendItemLabelGenerator instanceof PublicCloneable) {
        try {
            clone.legendItemLabelGenerator = (XYSeriesLabelGenerator)
                    ObjectUtilities.clone(this.legendItemLabelGenerator);
        }
        catch (CloneNotSupportedException e) {
            // Handle the exception properly
            throw new RuntimeException(e);
        }
    }
    if (this.legendItemToolTipGenerator instanceof PublicCloneable) {
        try {
            clone.legendItemToolTipGenerator = (XYSeriesLabelGenerator)
                    ObjectUtilities.clone(this.legendItemToolTipGenerator);
        }
        catch (CloneNotSupportedException e) {
            // Handle the exception properly
            throw new RuntimeException(e);
        }
    }
    if (this.legendItemURLGenerator instanceof PublicCloneable) {
        try {
            clone.legendItemURLGenerator = (XYSeriesLabelGenerator)
                    ObjectUtilities.clone(this.legendItemURLGenerator);
        }
        catch (CloneNotSupportedException e) {
            // Handle the exception properly
            throw new RuntimeException(e);
        }
    }

    clone.foregroundAnnotations = (List) ObjectUtilities.deepClone(
            this.foregroundAnnotations);
    clone.backgroundAnnotations = (List) ObjectUtilities.deepClone(
            this.backgroundAnnotations);

    return clone;
}