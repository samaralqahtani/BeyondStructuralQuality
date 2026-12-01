public Range getDataRange(ValueAxis axis) {
    AxisInfo axisInfo = determineAxisType(axis);
    Range result = calculateDatasetRanges(axisInfo);
    result = includeAnnotationBounds(axisInfo, result);
    return result;
}

private AxisInfo determineAxisType(ValueAxis axis) {
    AxisInfo axisInfo = new AxisInfo();
    
    // Check if it's a domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        axisInfo.isDomainAxis = true;
        axisInfo.index = domainIndex;
        axisInfo.mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        collectAnnotationsIfNeeded(domainIndex, axisInfo.includedAnnotations);
    }

    // Check if it's a range axis
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        axisInfo.isDomainAxis = false;
        axisInfo.index = rangeIndex;
        axisInfo.mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        collectAnnotationsIfNeeded(rangeIndex, axisInfo.includedAnnotations);
    }
    
    return axisInfo;
}

private void collectAnnotationsIfNeeded(int axisIndex, List<XYAnnotation> targetList) {
    if (axisIndex == 0) {
        Iterator iterator = this.annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                targetList.add(annotation);
            }
        }
    }
}

private Range calculateDatasetRanges(AxisInfo axisInfo) {
    Range result = null;
    
    Iterator iterator = axisInfo.mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = combineDatasetRange(result, dataset, renderer, axisInfo.isDomainAxis);
            collectRendererAnnotations(renderer, axisInfo.includedAnnotations);
        }
    }
    
    return result;
}

private Range combineDatasetRange(Range currentRange, XYDataset dataset, 
                                  XYItemRenderer renderer, boolean isDomainAxis) {
    Range datasetRange = null;
    
    if (isDomainAxis) {
        if (renderer != null) {
            datasetRange = renderer.findDomainBounds(dataset);
        } else {
            datasetRange = DatasetUtilities.findDomainBounds(dataset);
        }
    } else {
        if (renderer != null) {
            datasetRange = renderer.findRangeBounds(dataset);
        } else {
            datasetRange = DatasetUtilities.findRangeBounds(dataset);
        }
    }
    
    return Range.combine(currentRange, datasetRange);
}

private void collectRendererAnnotations(XYItemRenderer renderer, 
                                       List<XYAnnotation> includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer xyRenderer = (AbstractXYItemRenderer) renderer;
        Collection annotations = xyRenderer.getAnnotations();
        Iterator iterator = annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
}

private Range includeAnnotationBounds(AxisInfo axisInfo, Range result) {
    Iterator iterator = axisInfo.includedAnnotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo boundsInfo = (XYAnnotationBoundsInfo) iterator.next();
        if (boundsInfo.getIncludeInDataBounds()) {
            Range annotationRange = axisInfo.isDomainAxis ? 
                boundsInfo.getXRange() : boundsInfo.getYRange();
            result = Range.combine(result, annotationRange);
        }
    }
    return result;
}

private static class AxisInfo {
    boolean isDomainAxis = true;
    int index = -1;
    List<XYDataset> mappedDatasets = new ArrayList<>();
    List<XYAnnotation> includedAnnotations = new ArrayList<>();
}