public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean isDomainAxis = false;

    // Handle domain axis case
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        collectAnnotationsIfPrimaryAxis(0, includedAnnotations);
    }

    // Handle range axis case
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        isDomainAxis = false;
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        collectAnnotationsIfPrimaryAxis(0, includedAnnotations);
    }

    // Process datasets for range calculation
    result = processDatasetsForRangeBounds(mappedDatasets, isDomainAxis, includedAnnotations, result);

    // Process annotations for range calculation
    result = processAnnotationsForRangeBounds(includedAnnotations, isDomainAxis, result);

    return result;
}

private void collectAnnotationsIfPrimaryAxis(int axisIndex, List includedAnnotations) {
    if (axisIndex == 0) {
        Iterator iterator = this.annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
}

private Range processDatasetsForRangeBounds(List mappedDatasets, boolean isDomainAxis, List includedAnnotations, Range currentRange) {
    Range result = currentRange;
    
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            result = combineDatasetBounds(dataset, isDomainAxis, result);
            result = collectRendererAnnotations(dataset, includedAnnotations, isDomainAxis, result);
        }
    }
    
    return result;
}

private Range combineDatasetBounds(XYDataset dataset, boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    XYItemRenderer renderer = getRendererForDataset(dataset);
    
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

private Range collectRendererAnnotations(XYDataset dataset, List includedAnnotations, 
                                          boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    XYItemRenderer renderer = getRendererForDataset(dataset);
    
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer rr = (AbstractXYItemRenderer) renderer;
        Collection annotations = rr.getAnnotations();
        Iterator i = annotations.iterator();
        while (i.hasNext()) {
            XYAnnotation a = (XYAnnotation) i.next();
            if (a instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(a);
            }
        }
    }
    
    return result;
}

private Range processAnnotationsForRangeBounds(List includedAnnotations, boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    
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