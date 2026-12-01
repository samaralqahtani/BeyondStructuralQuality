public Range getDataRange(ValueAxis axis) {
    AxisInfo axisInfo = determineAxisInfo(axis);
    Range result = calculateDatasetRanges(axisInfo);
    result = combineAnnotationRanges(result, axisInfo);
    return result;
}

private AxisInfo determineAxisInfo(ValueAxis axis) {
    AxisInfo info = new AxisInfo();
    
    // Check domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        info.isDomainAxis = true;
        info.mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        if (domainIndex == 0) {
            info.includedAnnotations.addAll(getValidAnnotations());
        }
        return info;
    }
    
    // Check range axis
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        info.isDomainAxis = false;
        info.mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
        if (rangeIndex == 0) {
            info.includedAnnotations.addAll(getValidAnnotations());
        }
    }
    
    return info;
}

private List<XYAnnotation> getValidAnnotations() {
    List<XYAnnotation> validAnnotations = new ArrayList<>();
    Iterator iterator = this.annotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            validAnnotations.add(annotation);
        }
    }
    return validAnnotations;
}

private Range calculateDatasetRanges(AxisInfo axisInfo) {
    Range result = null;
    Iterator iterator = axisInfo.mappedDatasets.iterator();
    
    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            result = combineDatasetRange(result, dataset, axisInfo.isDomainAxis);
            collectRendererAnnotations(dataset, axisInfo.includedAnnotations);
        }
    }
    
    return result;
}

private Range combineDatasetRange(Range currentRange, XYDataset dataset, boolean isDomainAxis) {
    XYItemRenderer renderer = getRendererForDataset(dataset);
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

private void collectRendererAnnotations(XYDataset dataset, List<XYAnnotation> includedAnnotations) {
    XYItemRenderer renderer = getRendererForDataset(dataset);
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

private Range combineAnnotationRanges(Range currentRange, AxisInfo axisInfo) {
    Range result = currentRange;
    Iterator iterator = axisInfo.includedAnnotations.iterator();
    
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo annotationBounds = (XYAnnotationBoundsInfo) iterator.next();
        if (annotationBounds.getIncludeInDataBounds()) {
            Range annotationRange = axisInfo.isDomainAxis ? 
                annotationBounds.getXRange() : annotationBounds.getYRange();
            result = Range.combine(result, annotationRange);
        }
    }
    
    return result;
}

private static class AxisInfo {
    boolean isDomainAxis = true;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
}