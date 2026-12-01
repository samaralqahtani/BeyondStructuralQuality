public Range getDataRange(ValueAxis axis) {
    Range result = null;
    boolean isDomainAxis = isDomainAxis(axis);
    List<XYDataset> mappedDatasets = getMappedDatasets(axis, isDomainAxis);
    List<XYAnnotationBoundsInfo> includedAnnotations = getIncludedAnnotations(axis, isDomainAxis);

    for (XYDataset dataset : mappedDatasets) {
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = combineDatasetRange(result, dataset, renderer, isDomainAxis);
            includedAnnotations.addAll(getRendererAnnotations(renderer));
        }
    }

    result = combineAnnotationRanges(result, includedAnnotations, isDomainAxis);
    return result;
}

private boolean isDomainAxis(ValueAxis axis) {
    return getDomainAxisIndex(axis) >= 0;
}

private List<XYDataset> getMappedDatasets(ValueAxis axis, boolean isDomainAxis) {
    List<XYDataset> datasets = new ArrayList<>();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);
    if (axisIndex >= 0) {
        datasets.addAll(isDomainAxis
                ? getDatasetsMappedToDomainAxis(axisIndex)
                : getDatasetsMappedToRangeAxis(axisIndex));
    }
    return datasets;
}

private List<XYAnnotationBoundsInfo> getIncludedAnnotations(ValueAxis axis, boolean isDomainAxis) {
    List<XYAnnotationBoundsInfo> annotations = new ArrayList<>();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);
    if (axisIndex == 0) {
        for (Object obj : this.annotations) {
            if (obj instanceof XYAnnotationBoundsInfo) {
                annotations.add((XYAnnotationBoundsInfo) obj);
            }
        }
    }
    return annotations;
}

private Range combineDatasetRange(Range currentRange, XYDataset dataset, XYItemRenderer renderer, boolean isDomainAxis) {
    if (renderer != null) {
        return isDomainAxis
                ? Range.combine(currentRange, renderer.findDomainBounds(dataset))
                : Range.combine(currentRange, renderer.findRangeBounds(dataset));
    } else {
        return isDomainAxis
                ? Range.combine(currentRange, DatasetUtilities.findDomainBounds(dataset))
                : Range.combine(currentRange, DatasetUtilities.findRangeBounds(dataset));
    }
}

private List<XYAnnotationBoundsInfo> getRendererAnnotations(XYItemRenderer renderer) {
    List<XYAnnotationBoundsInfo> annotations = new ArrayList<>();
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer abstractRenderer = (AbstractXYItemRenderer) renderer;
        for (Object obj : abstractRenderer.getAnnotations()) {
            if (obj instanceof XYAnnotationBoundsInfo) {
                annotations.add((XYAnnotationBoundsInfo) obj);
            }
        }
    }
    return annotations;
}

private Range combineAnnotationRanges(Range currentRange, List<XYAnnotationBoundsInfo> annotations, boolean isDomainAxis) {
    for (XYAnnotationBoundsInfo annotation : annotations) {
        if (annotation.getIncludeInDataBounds()) {
            currentRange = isDomainAxis
                    ? Range.combine(currentRange, annotation.getXRange())
                    : Range.combine(currentRange, annotation.getYRange());
        }
    }
    return currentRange;
}