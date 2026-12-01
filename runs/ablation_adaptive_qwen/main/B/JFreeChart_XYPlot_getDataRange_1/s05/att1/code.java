public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    
    // Handle domain axis case
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        handleDomainAxisCase(domainIndex, mappedDatasets, includedAnnotations);
    }
    
    // Handle range axis case
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        handleRangeAxisCase(rangeIndex, mappedDatasets, includedAnnotations);
    }
    
    // Process datasets
    result = processDatasets(mappedDatasets, result, domainIndex >= 0);
    
    // Process annotations
    result = processAnnotations(includedAnnotations, result, domainIndex >= 0);
    
    return result;
}

private void handleDomainAxisCase(int domainIndex, List mappedDatasets, List includedAnnotations) {
    mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
    if (domainIndex == 0) {
        collectAnnotations(includedAnnotations);
    }
}

private void handleRangeAxisCase(int rangeIndex, List mappedDatasets, List includedAnnotations) {
    mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
    if (rangeIndex == 0) {
        collectAnnotations(includedAnnotations);
    }
}

private void collectAnnotations(List includedAnnotations) {
    Iterator iterator = this.annotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(annotation);
        }
    }
}

private Range processDatasets(List mappedDatasets, Range result, boolean isDomainAxis) {
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset d = (XYDataset) iterator.next();
        if (d != null) {
            XYItemRenderer r = getRendererForDataset(d);
            result = combineDatasetBounds(result, d, r, isDomainAxis);
            
            // Handle renderer annotations
            if (r instanceof AbstractXYItemRenderer) {
                AbstractXYItemRenderer rr = (AbstractXYItemRenderer) r;
                Collection c = rr.getAnnotations();
                Iterator i = c.iterator();
                while (i.hasNext()) {
                    XYAnnotation a = (XYAnnotation) i.next();
                    if (a instanceof XYAnnotationBoundsInfo) {
                        ((XYAnnotationBoundsInfo) a).getIncludeInDataBounds(); // This line seems to do nothing
                    }
                }
            }
        }
    }
    return result;
}

private Range combineDatasetBounds(Range result, XYDataset d, XYItemRenderer r, boolean isDomainAxis) {
    if (isDomainAxis) {
        if (r != null) {
            return Range.combine(result, r.findDomainBounds(d));
        } else {
            return Range.combine(result, DatasetUtilities.findDomainBounds(d));
        }
    } else {
        if (r != null) {
            return Range.combine(result, r.findRangeBounds(d));
        } else {
            return Range.combine(result, DatasetUtilities.findRangeBounds(d));
        }
    }
}

private Range processAnnotations(List includedAnnotations, Range result, boolean isDomainAxis) {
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