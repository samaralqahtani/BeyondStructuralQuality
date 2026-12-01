public Range getDataRange(ValueAxis axis) {

    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean isDomainAxis = true;

    isDomainAxis = checkIfDomainAxis(axis, mappedDatasets, includedAnnotations, isDomainAxis);

    isDomainAxis = checkIfRangeAxis(axis, mappedDatasets, includedAnnotations, isDomainAxis);

    result = iterateThroughDatasets(mappedDatasets, isDomainAxis, result);

    result = iterateThroughAnnotations(includedAnnotations, isDomainAxis, result);

    return result;

}

private boolean checkIfDomainAxis(ValueAxis axis, List mappedDatasets, List includedAnnotations, boolean isDomainAxis) {
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        if (domainIndex == 0) {
            includedAnnotations.addAll(getPlotAnnotations());
        }
    }
    return isDomainAxis;
}

private boolean checkIfRangeAxis(ValueAxis axis, List mappedDatasets, List includedAnnotations, boolean isDomainAxis) {
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        isDomainAxis = false;
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        if (rangeIndex == 0) {
            includedAnnotations.addAll(getPlotAnnotations());
        }
    }
    return isDomainAxis;
}

private List getPlotAnnotations() {
    List plotAnnotations = new ArrayList();
    Iterator iterator = this.annotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            plotAnnotations.add(annotation);
        }
    }
    return plotAnnotations;
}

private Range iterateThroughDatasets(List mappedDatasets, boolean isDomainAxis, Range result) {
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset d = (XYDataset) iterator.next();
        if (d != null) {
            result = calculateRange(isDomainAxis, result, d);
        }
    }
    return result;
}

private Range calculateRange(boolean isDomainAxis, Range result, XYDataset d) {
    XYItemRenderer r = getRendererForDataset(d);
    if (isDomainAxis) {
        result = calculateDomainRange(result, d, r);
    } else {
        result = calculateRangeBounds(result, d, r);
    }
    return result;
}

private Range calculateDomainRange(Range result, XYDataset d, XYItemRenderer r) {
    if (r != null) {
        result = Range.combine(result, r.findDomainBounds(d));
    } else {
        result = Range.combine(result, DatasetUtilities.findDomainBounds(d));
    }
    return result;
}

private Range calculateRangeBounds(Range result, XYDataset d, XYItemRenderer r) {
    if (r != null) {
        result = Range.combine(result, r.findRangeBounds(d));
    } else {
        result = Range.combine(result, DatasetUtilities.findRangeBounds(d));
    }
    return result;
}

private Range iterateThroughAnnotations(List includedAnnotations, boolean isDomainAxis, Range result) {
    Iterator it = includedAnnotations.iterator();
    while (it.hasNext()) {
        XYAnnotationBoundsInfo xyabi = (XYAnnotationBoundsInfo) it.next();
        if (xyabi.getIncludeInDataBounds()) {
            result = calculateAnnotationRange(isDomainAxis, result, xyabi);
        }
    }
    return result;
}

private Range calculateAnnotationRange(boolean isDomainAxis, Range result, XYAnnotationBoundsInfo xyabi) {
    if (isDomainAxis) {
        result = Range.combine(result, xyabi.getXRange());
    } else {
        result = Range.combine(result, xyabi.getYRange());
    }
    return result;
}