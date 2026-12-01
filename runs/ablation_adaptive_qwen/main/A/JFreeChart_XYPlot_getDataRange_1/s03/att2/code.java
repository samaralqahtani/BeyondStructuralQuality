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

private List getValidAnnotations() {
    List validAnnotations = new ArrayList();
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
            result = combineDatasetRange(result, dataset, axisInfo);
            result = combineRendererAnnotationRanges(result, dataset, axisInfo);
        }
    }
    
    return result;
}

private Range combineDatasetRange(Range currentRange, XYDataset dataset, AxisInfo axisInfo) {
    XYItemRenderer renderer = getRendererForDataset(dataset);
    Range datasetRange = null;
    
    if (axisInfo.isDomainAxis) {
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

private Range combineRendererAnnotationRanges(Range currentRange, XYDataset dataset, AxisInfo axisInfo) {
    Range result = currentRange;
    XYItemRenderer renderer = getRendererForDataset(dataset);
    
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer xyRenderer = (AbstractXYItemRenderer) renderer;
        Collection annotations = xyRenderer.getAnnotations();
        Iterator iterator = annotations.iterator();
        
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                axisInfo.includedAnnotations.add(annotation);
            }
        }
    }
    
    return result;
}

private Range combineAnnotationRanges(Range currentRange, AxisInfo axisInfo) {
    Range result = currentRange;
    
    Iterator iterator = axisInfo.includedAnnotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo boundsInfo = (XYAnnotationBoundsInfo) iterator.next();
        if (boundsInfo.getIncludeInDataBounds()) {
            if (axisInfo.isDomainAxis) {
                result = Range.combine(result, boundsInfo.getXRange());
            } else {
                result = Range.combine(result, boundsInfo.getYRange());
            }
        }
    }
    
    return result;
}

private static class AxisInfo {
    boolean isDomainAxis = true;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
}