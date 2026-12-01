public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean isDomainAxis = isDomainAxis(axis, mappedDatasets, includedAnnotations);

    result = getCombinedRange(isDomainAxis, mappedDatasets, result);

    result = getCombinedAnnotationRange(isDomainAxis, includedAnnotations, result);

    return result;
}

private boolean isDomainAxis(ValueAxis axis, List mappedDatasets, List includedAnnotations) {
    boolean isDomainAxis = true;
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        includedAnnotations.addAll(getAnnotationsForAxis(domainIndex));
    } else {
        isDomainAxis = false;
        int rangeIndex = getRangeAxisIndex(axis);
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        includedAnnotations.addAll(getAnnotationsForAxis(rangeIndex));
    }
    return isDomainAxis;
}

private List getAnnotationsForAxis(int axisIndex) {
    List includedAnnotations = new ArrayList();
    if (axisIndex == 0) {
        Iterator iterator = this.annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
    return includedAnnotations;
}

private Range getCombinedRange(boolean isDomainAxis, List mappedDatasets, Range result) {
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset d = (XYDataset) iterator.next();
        if (d != null) {
            XYItemRenderer r = getRendererForDataset(d);
            result = isDomainAxis ? getCombinedDomainRange(d, r, result) : getCombinedRangeRange(d, r, result);
            if (r instanceof AbstractXYItemRenderer) {
                AbstractXYItemRenderer rr = (AbstractXYItemRenderer) r;
                Collection c = rr.getAnnotations();
                Iterator i = c.iterator();
                while (i.hasNext()) {
                    XYAnnotation a = (XYAnnotation) i.next();
                    if (a instanceof XYAnnotationBoundsInfo) {
                        result = isDomainAxis ? Range.combine(result, ((XYAnnotationBoundsInfo) a).getXRange()) : Range.combine(result, ((XYAnnotationBoundsInfo) a).getYRange());
                    }
                }
            }
        }
    }
    return result;
}

private Range getCombinedDomainRange(XYDataset d, XYItemRenderer r, Range result) {
    return r != null ? Range.combine(result, r.findDomainBounds(d)) : Range.combine(result, DatasetUtilities.findDomainBounds(d));
}

private Range getCombinedRangeRange(XYDataset d, XYItemRenderer r, Range result) {
    return r != null ? Range.combine(result, r.findRangeBounds(d)) : Range.combine(result, DatasetUtilities.findRangeBounds(d));
}

private Range getCombinedAnnotationRange(boolean isDomainAxis, List includedAnnotations, Range result) {
    Iterator it = includedAnnotations.iterator();
    while (it.hasNext()) {
        XYAnnotationBoundsInfo xyabi = (XYAnnotationBoundsInfo) it.next();
        if (xyabi.getIncludeInDataBounds()) {
            result = isDomainAxis ? Range.combine(result, xyabi.getXRange()) : Range.combine(result, xyabi.getYRange());
        }
    }
    return result;
}