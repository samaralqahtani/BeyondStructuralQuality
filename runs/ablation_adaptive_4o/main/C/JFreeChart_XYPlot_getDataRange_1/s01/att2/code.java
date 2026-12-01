public Range getDataRange(ValueAxis axis) {
    Range result = null;
    boolean isDomainAxis = isDomainAxis(axis);
    List mappedDatasets = getMappedDatasets(axis, isDomainAxis);
    List includedAnnotations = getIncludedAnnotations(axis, isDomainAxis);

    result = calculateDatasetRange(mappedDatasets, isDomainAxis, result, includedAnnotations);
    result = calculateAnnotationRange(includedAnnotations, isDomainAxis, result);

    return result;
}

private boolean isDomainAxis(ValueAxis axis) {
    return getDomainAxisIndex(axis) >= 0;
}

private List getMappedDatasets(ValueAxis axis, boolean isDomainAxis) {
    List mappedDatasets = new ArrayList();
    int axisIndex = isDomainAxis ? getDomainAxisIndex(axis) : getRangeAxisIndex(axis);

    if (axisIndex >= 0) {
        mappedDatasets.addAll(isDomainAxis
                ? getDatasetsMappedToDomainAxis(new Integer(axisIndex))
                : getDatasetsMappedToRangeAxis(new Integer(axisIndex)));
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

private Range calculateDatasetRange(List mappedDatasets, boolean isDomainAxis, Range result, List includedAnnotations) {
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = combineDatasetRange(dataset, renderer, isDomainAxis, result);
            addRendererAnnotations(renderer, includedAnnotations);
        }
    }
    return result;
}

private Range combineDatasetRange(XYDataset dataset, XYItemRenderer renderer, boolean isDomainAxis, Range result) {
    if (renderer != null) {
        return isDomainAxis
                ? Range.combine(result, renderer.findDomainBounds(dataset))
                : Range.combine(result, renderer.findRangeBounds(dataset));
    } else {
        return isDomainAxis
                ? Range.combine(result, DatasetUtilities.findDomainBounds(dataset))
                : Range.combine(result, DatasetUtilities.findRangeBounds(dataset));
    }
}

private void addRendererAnnotations(XYItemRenderer renderer, List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer rr = (AbstractXYItemRenderer) renderer;
        Collection annotations = rr.getAnnotations();
        Iterator iterator = annotations.iterator();
        while (iterator.hasNext()) {
            Object annotation = iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
}

private Range calculateAnnotationRange(List includedAnnotations, boolean isDomainAxis, Range result) {
    Iterator iterator = includedAnnotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo xyabi = (XYAnnotationBoundsInfo) iterator.next();
        if (xyabi.getIncludeInDataBounds()) {
            result = isDomainAxis
                    ? Range.combine(result, xyabi.getXRange())
                    : Range.combine(result, xyabi.getYRange());
        }
    }
    return result;
}