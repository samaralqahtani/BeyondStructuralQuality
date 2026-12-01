public Range getDataRange(ValueAxis axis) {
    List<XYDataset> mappedDatasets = new ArrayList<>();
    List<XYAnnotation> includedAnnotations = new ArrayList<>();
    boolean isDomainAxis = isDomainAxis(axis, mappedDatasets, includedAnnotations);
    if (!isDomainAxis) {
        isRangeAxis(axis, mappedDatasets, includedAnnotations);
    }
    calculateRange(mappedDatasets, includedAnnotations, isDomainAxis);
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

private void calculateRange(List<XYDataset> mappedDatasets, List<XYAnnotation> includedAnnotations, boolean isDomainAxis) {
    for (XYDataset d : mappedDatasets) {
        if (d != null) {
            XYItemRenderer r = getRendererForDataset(d);
            result = calculateResult(d, r, isDomainAxis);
            if (r instanceof AbstractXYItemRenderer) {
                addAnnotationsFromRenderer(includedAnnotations, r);
            }
        }
    }
    for (XYAnnotationBoundsInfo xyabi : includedAnnotations) {
        if (xyabi.getIncludeInDataBounds()) {
            result = Range.combine(result, isDomainAxis ? xyabi.getXRange() : xyabi.getYRange());
        }
    }
}

private Range calculateResult(XYDataset d, XYItemRenderer r, boolean isDomainAxis) {
    if (r != null) {
        return Range.combine(result, isDomainAxis ? r.findDomainBounds(d) : r.findRangeBounds(d));
    } else {
        return Range.combine(result, isDomainAxis ? DatasetUtilities.findDomainBounds(d) : DatasetUtilities.findRangeBounds(d));
    }
}

private void addAnnotationsFromRenderer(List<XYAnnotation> includedAnnotations, XYItemRenderer r) {
    AbstractXYItemRenderer rr = (AbstractXYItemRenderer) r;
    Collection<XYAnnotation> c = rr.getAnnotations();
    for (XYAnnotation a : c) {
        if (a instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(a);
        }
    }
}