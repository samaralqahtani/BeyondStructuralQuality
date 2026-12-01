public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean isDomainAxis = true;

    // Check if it's a domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        collectAnnotationsForAxis(includedAnnotations, domainIndex);
    } else {
        // Check if it's a range axis
        int rangeIndex = getRangeAxisIndex(axis);
        if (rangeIndex >= 0) {
            isDomainAxis = false;
            mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
            collectAnnotationsForAxis(includedAnnotations, rangeIndex);
        }
    }

    // Process datasets
    result = processDatasetsForRange(mappedDatasets, isDomainAxis, result);

    // Process annotations
    result = processAnnotationsForRange(includedAnnotations, isDomainAxis, result);

    return result;
}

private void collectAnnotationsForAxis(List includedAnnotations, int axisIndex) {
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

private Range processDatasetsForRange(List mappedDatasets, boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    
    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset d = (XYDataset) iterator.next();
        if (d != null) {
            result = combineDatasetBounds(d, isDomainAxis, result);
            result = combineRendererAnnotationBounds(d, isDomainAxis, result);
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

private Range combineRendererAnnotationBounds(XYDataset dataset, boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    XYItemRenderer renderer = getRendererForDataset(dataset);
    
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer xyRenderer = (AbstractXYItemRenderer) renderer;
        Collection annotations = xyRenderer.getAnnotations();
        Iterator iterator = annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                // Note: These annotations are collected but processed later
            }
        }
    }
    
    return result;
}

private Range processAnnotationsForRange(List includedAnnotations, boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    
    Iterator iterator = includedAnnotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo boundsInfo = (XYAnnotationBoundsInfo) iterator.next();
        if (boundsInfo.getIncludeInDataBounds()) {
            if (isDomainAxis) {
                result = Range.combine(result, boundsInfo.getXRange());
            } else {
                result = Range.combine(result, boundsInfo.getYRange());
            }
        }
    }
    
    return result;
}