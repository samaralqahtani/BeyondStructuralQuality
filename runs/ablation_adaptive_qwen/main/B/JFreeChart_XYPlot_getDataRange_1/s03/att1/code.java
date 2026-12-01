public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    
    // Determine axis type and populate datasets/annotations
    boolean isDomainAxis = processAxisAndPopulateCollections(axis, mappedDatasets, includedAnnotations);
    
    // Process datasets to calculate bounds
    result = processDatasetsForBounds(mappedDatasets, isDomainAxis, result);
    
    // Include annotation bounds if needed
    result = includeAnnotationBounds(includedAnnotations, isDomainAxis, result);
    
    return result;
}

private boolean processAxisAndPopulateCollections(ValueAxis axis, List mappedDatasets, List includedAnnotations) {
    boolean isDomainAxis = false;
    
    // Check if it's a domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        collectAnnotationsForAxis(0, domainIndex, includedAnnotations);
    }
    
    // Check if it's a range axis
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        isDomainAxis = false;
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        collectAnnotationsForAxis(0, rangeIndex, includedAnnotations);
    }
    
    return isDomainAxis;
}

private void collectAnnotationsForAxis(int expectedIndex, int actualIndex, List includedAnnotations) {
    if (actualIndex == expectedIndex) {
        Iterator iterator = this.annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
}

private Range processDatasetsForBounds(List mappedDatasets, boolean isDomainAxis, Range currentResult) {
    Range result = currentResult;
    
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset d = (XYDataset) iterator.next();
        if (d != null) {
            XYItemRenderer r = getRendererForDataset(d);
            result = combineDatasetBounds(result, d, r, isDomainAxis);
            collectRendererAnnotations(r, includedAnnotations);
        }
    }
    
    return result;
}

private Range combineDatasetBounds(Range currentResult, XYDataset dataset, XYItemRenderer renderer, boolean isDomainAxis) {
    Range result = currentResult;
    
    if (isDomainAxis) {
        if (renderer != null) {
            result = Range.combine(result, renderer.findDomainBounds(dataset));
        } else {
            result = Range.combine(result, DatasetUtilities.findDomainBounds(dataset));
        }
    } else {
        if (renderer != null) {
            result = Range.combine(result, renderer.findRangeBounds(dataset));
        } else {
            result = Range.combine(result, DatasetUtilities.findRangeBounds(dataset));
        }
    }
    
    return result;
}

private void collectRendererAnnotations(XYItemRenderer renderer, List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer rr = (AbstractXYItemRenderer) renderer;
        Collection c = rr.getAnnotations();
        Iterator i = c.iterator();
        while (i.hasNext()) {
            XYAnnotation a = (XYAnnotation) i.next();
            if (a instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(a);
            }
        }
    }
}

private Range includeAnnotationBounds(List includedAnnotations, boolean isDomainAxis, Range currentResult) {
    Range result = currentResult;
    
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