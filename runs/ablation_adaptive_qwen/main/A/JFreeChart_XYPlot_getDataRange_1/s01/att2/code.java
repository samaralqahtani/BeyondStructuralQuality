public Range getDataRange(ValueAxis axis) {
    AxisInfo axisInfo = determineAxisType(axis);
    collectMappedDatasets(axisInfo);
    collectIncludedAnnotations(axisInfo);
    return calculateCombinedRange(axisInfo);
}

private class AxisInfo {
    boolean isDomainAxis;
    int axisIndex;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
}

private AxisInfo determineAxisType(ValueAxis axis) {
    AxisInfo info = new AxisInfo();
    
    // Check if it's a domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        info.isDomainAxis = true;
        info.axisIndex = domainIndex;
        return info;
    }
    
    // Check if it's a range axis
    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        info.isDomainAxis = false;
        info.axisIndex = rangeIndex;
    }
    
    return info;
}

private void collectMappedDatasets(AxisInfo axisInfo) {
    if (axisInfo.isDomainAxis) {
        axisInfo.mappedDatasets.addAll(getDatasetsMappedToDomainAxis(
                new Integer(axisInfo.axisIndex)));
    } else {
        axisInfo.mappedDatasets.addAll(getDatasetsMappedToRangeAxis(
                new Integer(axisInfo.axisIndex)));
    }
}

private void collectIncludedAnnotations(AxisInfo axisInfo) {
    if (axisInfo.axisIndex == 0) {
        Iterator iterator = this.annotations.iterator();
        while (iterator.hasNext()) {
            XYAnnotation annotation = (XYAnnotation) iterator.next();
            if (annotation instanceof XYAnnotationBoundsInfo) {
                axisInfo.includedAnnotations.add(annotation);
            }
        }
    }
}

private Range calculateCombinedRange(AxisInfo axisInfo) {
    Range result = processDatasetRanges(axisInfo);
    result = processAnnotationRanges(axisInfo, result);
    return result;
}

private Range processDatasetRanges(AxisInfo axisInfo) {
    Range result = null;
    Iterator iterator = axisInfo.mappedDatasets.iterator();
    
    while (iterator.hasNext()) {
        XYDataset d = (XYDataset) iterator.next();
        if (d != null) {
            XYItemRenderer r = getRendererForDataset(d);
            result = combineDatasetBounds(result, d, r, axisInfo.isDomainAxis);
            collectRendererAnnotations(r, axisInfo.includedAnnotations);
        }
    }
    
    return result;
}

private Range combineDatasetBounds(Range currentRange, XYDataset dataset, 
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

private Range processAnnotationRanges(AxisInfo axisInfo, Range currentRange) {
    Range result = currentRange;
    Iterator it = axisInfo.includedAnnotations.iterator();
    
    while (it.hasNext()) {
        XYAnnotationBoundsInfo xyabi = (XYAnnotationBoundsInfo) it.next();
        if (xyabi.getIncludeInDataBounds()) {
            if (axisInfo.isDomainAxis) {
                result = Range.combine(result, xyabi.getXRange());
            } else {
                result = Range.combine(result, xyabi.getYRange());
            }
        }
    }
    
    return result;
}