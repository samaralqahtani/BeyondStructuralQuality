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
    boolean isDomainAxis = false;
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        includedAnnotations.addAll(getAnnotationsForAxis(domainIndex));
    }

    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        isDomainAxis = false;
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
            result = getCombinedRangeForDataset(isDomainAxis, d, result);
        }
    }
    return result;
}

private Range getCombinedRangeForDataset(boolean isDomainAxis, XYDataset d, Range result) {
    XYItemRenderer r = getRendererForDataset(d);
    if (isDomainAxis) {
        result = getCombinedDomainRange(d, result, r);
    } else {
        result = getCombinedRangeRange(d, result, r);
    }
    if (r instanceof AbstractXYItemRenderer) {
        result = getCombinedAnnotationRangeForRenderer(isDomainAxis, result, r);
    }
    return result;
}

private Range getCombinedDomainRange(XYDataset d, Range result, XYItemRenderer r) {
    if (r != null) {
        result = Range.combine(result, r.findDomainBounds(d));
    } else {
        result = Range.combine(result, DatasetUtilities.findDomainBounds(d));
    }
    return result;
}

private Range getCombinedRangeRange(XYDataset d, Range result, XYItemRenderer r) {
    if (r != null) {
        result = Range.combine(result, r.findRangeBounds(d));
    } else {
        result = Range.combine(result, DatasetUtilities.findRangeBounds(d));
    }
    return result;
}

private Range getCombinedAnnotationRangeForRenderer(boolean isDomainAxis, Range result, XYItemRenderer r) {
    AbstractXYItemRenderer rr = (AbstractXYItemRenderer) r;
    Collection c = rr.getAnnotations();
    Iterator i = c.iterator();
    while (i.hasNext()) {
        XYAnnotation a = (XYAnnotation) i.next();
        if (a instanceof XYAnnotationBoundsInfo) {
            if (isDomainAxis) {
                result = Range.combine(result, ((XYAnnotationBoundsInfo) a).getXRange());
            } else {
                result = Range.combine(result, ((XYAnnotationBoundsInfo) a).getYRange());
            }
        }
    }
    return result;
}

private Range getCombinedAnnotationRange(boolean isDomainAxis, List includedAnnotations, Range result) {
    Iterator it = includedAnnotations.iterator();
    while (it.hasNext()) {
        XYAnnotationBoundsInfo xyabi = (XYAnnotationBoundsInfo) it.next();
        if (xyabi.getIncludeInDataBounds()) {
            if (isDomainAxis) {
                result = Range.combine(result, xyabi.getXRange());
            } else {
                result = Range.combine(result, xyabi.getYRange());
            }
        }
    }
    return result;
}