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
        mappedDatasets.addAll(isDomainAxis ? 
            getDatasetsMappedToDomainAxis(new Integer(axisIndex)) : 
            getDatasetsMappedToRangeAxis(new Integer(axisIndex)));
    }

    return mappedDatasets;
}

private List getIncludedAnnotations(ValueAxis axis, boolean isDomainAxis) {
    List includedAnnotations = new ArrayList();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);

    if (axisIndex == 0) {
        Iterator iterator = this.annotations.iterator();
        while (iterator.hasNext()) {
            Object annotation = iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }

    return includedAnnotations;
}

private Range combineDatasetRanges(List mappedDatasets, boolean isDomainAxis, Range result, List includedAnnotations) {
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = combineDatasetRange(dataset, renderer, isDomainAxis, result);

            if (renderer instanceof AbstractXYItemRenderer) {
                addRendererAnnotations((AbstractXYItemRenderer) renderer, includedAnnotations);
            }
        }
    }
    return result;
}

private Range combineDatasetRange(XYDataset dataset, XYItemRenderer renderer, boolean isDomainAxis, Range result) {
    if (isDomainAxis) {
        return Range.combine(result, renderer != null ? 
            renderer.findDomainBounds(dataset) : 
            DatasetUtilities.findDomainBounds(dataset));
    } else {
        return Range.combine(result, renderer != null ? 
            renderer.findRangeBounds(dataset) : 
            DatasetUtilities.findRangeBounds(dataset));
    }
}

private void addRendererAnnotations(AbstractXYItemRenderer renderer, List includedAnnotations) {
    Collection annotations = renderer.getAnnotations();
    Iterator iterator = annotations.iterator();
    while (iterator.hasNext()) {
        Object annotation = iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(annotation);
        }
    }
}

private Range combineAnnotationRanges(List includedAnnotations, boolean isDomainAxis, Range result) {
    Iterator iterator = includedAnnotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo boundsInfo = (XYAnnotationBoundsInfo) iterator.next();
        if (boundsInfo.getIncludeInDataBounds()) {
            result = isDomainAxis ? 
                Range.combine(result, boundsInfo.getXRange()) : 
                Range.combine(result, boundsInfo.getYRange());
        }
    }
    return result;
}