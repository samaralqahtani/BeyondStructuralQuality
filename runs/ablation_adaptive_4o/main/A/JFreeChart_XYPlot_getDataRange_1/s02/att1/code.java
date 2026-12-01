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

    for (XYAnnotationBoundsInfo annotation : includedAnnotations) {
        if (annotation.getIncludeInDataBounds()) {
            result = combineAnnotationRange(result, annotation, isDomainAxis);
        }
    }

    return result;
}

private boolean isDomainAxis(ValueAxis axis) {
    return getDomainAxisIndex(axis) >= 0;
}

private List<XYDataset> getMappedDatasets(ValueAxis axis, boolean isDomainAxis) {
    List<XYDataset> mappedDatasets = new ArrayList<>();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);

    if (axisIndex >= 0) {
        mappedDatasets.addAll(isDomainAxis
                ? getDatasetsMappedToDomainAxis(axisIndex)
                : getDatasetsMappedToRangeAxis(axisIndex));
    }

    return mappedDatasets;
}

private List<XYAnnotationBoundsInfo> getIncludedAnnotations(ValueAxis axis, boolean isDomainAxis) {
    List<XYAnnotationBoundsInfo> includedAnnotations = new ArrayList<>();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);

    if (axisIndex == 0) {
        for (XYAnnotation annotation : this.annotations) {
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add((XYAnnotationBoundsInfo) annotation);
            }
        }
    }

    return includedAnnotations;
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
        for (XYAnnotation annotation : abstractRenderer.getAnnotations()) {
            if (annotation instanceof XYAnnotationBoundsInfo) {
                annotations.add((XYAnnotationBoundsInfo) annotation);
            }
        }
    }
    return annotations;
}

private Range combineAnnotationRange(Range currentRange, XYAnnotationBoundsInfo annotation, boolean isDomainAxis) {
    return isDomainAxis
            ? Range.combine(currentRange, annotation.getXRange())
            : Range.combine(currentRange, annotation.getYRange());
}