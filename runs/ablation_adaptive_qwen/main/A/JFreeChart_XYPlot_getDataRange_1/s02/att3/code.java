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
    
    for (Object obj : axisInfo.mappedDatasets) {
        XYDataset dataset = (XYDataset) obj;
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
        for (Object obj : annotations) {
            XYAnnotation annotation = (XYAnnotation) obj;
            if (annotation instanceof XYAnnotationBoundsInfo) {
                includedAnnotations.add(annotation);
            }
        }
    }
}

private Range combineAnnotationRanges(Range currentRange, AxisInfo axisInfo) {
    Range result = currentRange;
    
    for (XYAnnotation annotation : axisInfo.includedAnnotations) {
        XYAnnotationBoundsInfo boundsInfo = (XYAnnotationBoundsInfo) annotation;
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
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
}