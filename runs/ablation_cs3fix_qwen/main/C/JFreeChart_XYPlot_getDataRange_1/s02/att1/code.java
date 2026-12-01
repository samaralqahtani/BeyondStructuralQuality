public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    
    // Determine axis type and populate datasets/annotations
    AxisInfo axisInfo = determineAxisTypeAndPopulate(axis, mappedDatasets, includedAnnotations);
    boolean isDomainAxis = axisInfo.isDomainAxis;
    
    // Process datasets
    result = processDatasetsForRange(mappedDatasets, isDomainAxis, result);
    
    // Process annotations
    result = processAnnotationsForRange(includedAnnotations, isDomainAxis, result);
    
    return result;
}

private AxisInfo determineAxisTypeAndPopulate(ValueAxis axis, List mappedDatasets, List includedAnnotations) {
    boolean isDomainAxis = false;
    
    // Check if it's a domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        collectAnnotationsForAxis(domainIndex, includedAnnotations);
    }
    
    // Check if it's a range axis
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        isDomainAxis = false;
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        collectAnnotationsForAxis(rangeIndex, includedAnnotations);
    }
    
    return new AxisInfo(isDomainAxis);
}

private void collectAnnotationsForAxis(int axisIndex, List includedAnnotations) {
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
            result = combineAnnotationBoundsFromRenderer(d, isDomainAxis, result);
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

private Range combineAnnotationBoundsFromRenderer(XYDataset dataset, boolean isDomainAxis, Range currentRange) {
    Range result = currentRange;
    XYItemRenderer renderer = getRendererForDataset(dataset);
    
    // FIXME: the XYItemRenderer interface doesn't specify the
    // getAnnotations() method but it should
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer rr = (AbstractXYItemRenderer) renderer;
        Collection annotations = rr.getAnnotations();
        Iterator i = annotations.iterator();
        while (i.hasNext()) {
            XYAnnotation a = (XYAnnotation) i.next();
            if (a instanceof XYAnnotationBoundsInfo) {
                // Note: These annotations are collected but processed later
            }
        }
    }
    
    return result;
}

private Range processAnnotationsForRange(List includedAnnotations, boolean isDomainAxis, Range currentRange) {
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

private static class AxisInfo {
    public final boolean isDomainAxis;
    
    public AxisInfo(boolean isDomainAxis) {
        this.isDomainAxis = isDomainAxis;
    }
}