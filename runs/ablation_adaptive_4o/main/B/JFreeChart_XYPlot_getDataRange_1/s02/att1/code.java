public Range getDataRange(ValueAxis axis) {
    Range result = null;
    boolean isDomainAxis = isDomainAxis(axis);
    List mappedDatasets = getMappedDatasets(axis, isDomainAxis);
    List includedAnnotations = getIncludedAnnotations(axis, isDomainAxis);

    result = combineDatasetRanges(mappedDatasets, isDomainAxis, result, includedAnnotations);
    result = combineAnnotationRanges(includedAnnotations, isDomainAxis, result);

    return result;
}

private boolean isDomainAxis(ValueAxis axis) {
    return getDomainAxisIndex(axis) >= 0;
}

private List getMappedDatasets(ValueAxis axis, boolean isDomainAxis) {
    List mappedDatasets = new ArrayList();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);

    if (axisIndex >= 0) {
        if (isDomainAxis) {
            mappedDatasets.addAll(getDatasetsMappedToDomainAxis(axisIndex));
        } else {
            mappedDatasets.addAll(getDatasetsMappedToRangeAxis(axisIndex));
        }
    }

    return mappedDatasets;
}

private List getIncludedAnnotations(ValueAxis axis, boolean isDomainAxis) {
    List includedAnnotations = new ArrayList();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);

    if (axisIndex == 0) {
        for (Object obj : this.annotations) {
            if (obj instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(obj);
            }
        }
    }

    return includedAnnotations;
}

private Range combineDatasetRanges(List mappedDatasets, boolean isDomainAxis, Range result, List includedAnnotations) {
    for (Object obj : mappedDatasets) {
        XYDataset dataset = (XYDataset) obj;
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = combineDatasetRange(dataset, renderer, isDomainAxis, result);
            addRendererAnnotations(renderer, includedAnnotations);
        }
    }
    return result;
}

private Range combineDatasetRange(XYDataset dataset, XYItemRenderer renderer, boolean isDomainAxis, Range result) {
    if (isDomainAxis) {
        return Range.combine(result, renderer != null ? renderer.findDomainBounds(dataset) : DatasetUtilities.findDomainBounds(dataset));
    } else {
        return Range.combine(result, renderer != null ? renderer.findRangeBounds(dataset) : DatasetUtilities.findRangeBounds(dataset));
    }
}

private void addRendererAnnotations(XYItemRenderer renderer, List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer abstractRenderer = (AbstractXYItemRenderer) renderer;
        for (Object annotation : abstractRenderer.getAnnotations()) {
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
}

private Range combineAnnotationRanges(List includedAnnotations, boolean isDomainAxis, Range result) {
    for (Object obj : includedAnnotations) {
        XYAnnotationBoundsInfo annotation = (XYAnnotationBoundsInfo) obj;
        if (annotation.getIncludeInDataBounds()) {
            result = isDomainAxis ? Range.combine(result, annotation.getXRange()) : Range.combine(result, annotation.getYRange());
        }
    }
    return result;
}