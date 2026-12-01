public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List<XYDataset> mappedDatasets = new ArrayList<>();
    List<XYAnnotation> includedAnnotations = new ArrayList<>();
    boolean isDomainAxis = isDomainAxis(axis, mappedDatasets, includedAnnotations);
    if (!isDomainAxis) {
        isRangeAxis(axis, mappedDatasets, includedAnnotations);
    }
    result = getCombinedRange(mappedDatasets, isDomainAxis, includedAnnotations, result);
    result = getCombinedAnnotationRange(includedAnnotations, isDomainAxis, result);
    return result;
}

private boolean isDomainAxis(ValueAxis axis, List<XYDataset> mappedDatasets, List<XYAnnotation> includedAnnotations) {
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(domainIndex));
        if (domainIndex == 0) {
            addAnnotations(includedAnnotations);
        }
        return true;
    }
    return false;
}

private void isRangeAxis(ValueAxis axis, List<XYDataset> mappedDatasets, List<XYAnnotation> includedAnnotations) {
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(rangeIndex));
        if (rangeIndex == 0) {
            addAnnotations(includedAnnotations);
        }
    }
}

private void addAnnotations(List<XYAnnotation> includedAnnotations) {
    for (XYAnnotation annotation : this.annotations) {
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(annotation);
        }
    }
}

private Range getCombinedRange(List<XYDataset> mappedDatasets, boolean isDomainAxis, List<XYAnnotation> includedAnnotations, Range result) {
    for (XYDataset d : mappedDatasets) {
        if (d != null) {
            result = getDatasetRange(isDomainAxis, result, d);
            result = getAnnotationRange(includedAnnotations, d, result);
        }
    }
    return result;
}

private Range getDatasetRange(boolean isDomainAxis, Range result, XYDataset d) {
    XYItemRenderer r = getRendererForDataset(d);
    if (isDomainAxis) {
        result = getDomainRange(result, d, r);
    } else {
        result = getRangeBounds(result, d, r);
    }
    return result;
}

private Range getDomainRange(Range result, XYDataset d, XYItemRenderer r) {
    if (r != null) {
        result = Range.combine(result, r.findDomainBounds(d));
    } else {
        result = Range.combine(result, DatasetUtilities.findDomainBounds(d));
    }
    return result;
}

private Range getRangeBounds(Range result, XYDataset d, XYItemRenderer r) {
    if (r != null) {
        result = Range.combine(result, r.findRangeBounds(d));
    } else {
        result = Range.combine(result, DatasetUtilities.findRangeBounds(d));
    }
    return result;
}

private Range getAnnotationRange(List<XYAnnotation> includedAnnotations, XYDataset d, Range result) {
    XYItemRenderer r = getRendererForDataset(d);
    if (r instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer rr = (AbstractXYItemRenderer) r;
        for (XYAnnotation a : rr.getAnnotations()) {
            if (a instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(a);
            }
        }
    }
    return result;
}

private Range getCombinedAnnotationRange(List<XYAnnotation> includedAnnotations, boolean isDomainAxis, Range result) {
    for (XYAnnotationBoundsInfo xyabi : includedAnnotations) {
        if (xyabi.getIncludeInDataBounds()) {
            result = isDomainAxis ? Range.combine(result, xyabi.getXRange()) : Range.combine(result, xyabi.getYRange());
        }
    }
    return result;
}