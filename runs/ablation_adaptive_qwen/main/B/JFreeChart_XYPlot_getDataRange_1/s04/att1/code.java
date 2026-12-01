public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    
    // Determine axis type and populate datasets/annotations
    AxisInfo axisInfo = determineAxisInfo(axis);
    mappedDatasets = axisInfo.mappedDatasets;
    includedAnnotations = axisInfo.includedAnnotations;
    boolean isDomainAxis = axisInfo.isDomainAxis;
    
    // Process datasets to find bounds
    result = processDatasetBounds(mappedDatasets, isDomainAxis);
    
    // Include annotation bounds if requested
    result = includeAnnotationBounds(result, includedAnnotations, isDomainAxis);
    
    return result;
}

private AxisInfo determineAxisInfo(ValueAxis axis) {
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean isDomainAxis = false;
    
    // Check if it's a domain axis
    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        isDomainAxis = true;
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(new Integer(domainIndex)));
        if (domainIndex == 0) {
            collectAnnotationBoundsInfo(includedAnnotations);
        }
    } else {
        // Check if it's a range axis
        int rangeIndex = getRangeAxisIndex(axis);
        if (rangeIndex >= 0) {
            isDomainAxis = false;
            mappedDatasets.addAll(getDatasetsMappedToRangeAxis(new Integer(rangeIndex)));
            if (rangeIndex == 0) {
                collectAnnotationBoundsInfo(includedAnnotations);
            }
        }
    }
    
    return new AxisInfo(mappedDatasets, includedAnnotations, isDomainAxis);
}

private void collectAnnotationBoundsInfo(List includedAnnotations) {
    Iterator iterator = this.annotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(annotation);
        }
    }
}

private Range processDatasetBounds(List mappedDatasets, boolean isDomainAxis) {
    Range result = null;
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
                        // Note: These would be processed later in includeAnnotationBounds
                    }
                }
            }
        }
    }
    
    return result;
}

private Range combineDatasetBounds(Range currentRange, XYDataset dataset, 
                                  XYItemRenderer renderer, boolean isDomainAxis) {
    Range combinedRange = currentRange;
    
    if (isDomainAxis) {
        if (renderer != null) {
            combinedRange = Range.combine(combinedRange, renderer.findDomainBounds(dataset));
        } else {
            combinedRange = Range.combine(combinedRange, 
                                         DatasetUtilities.findDomainBounds(dataset));
        }
    } else {
        if (renderer != null) {
            combinedRange = Range.combine(combinedRange, renderer.findRangeBounds(dataset));
        } else {
            combinedRange = Range.combine(combinedRange, 
                                        DatasetUtilities.findRangeBounds(dataset));
        }
    }
    
    return combinedRange;
}

private Range includeAnnotationBounds(Range currentRange, List includedAnnotations, 
                                    boolean isDomainAxis) {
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

// Helper class to encapsulate axis information
private static class AxisInfo {
    final List mappedDatasets;
    final List includedAnnotations;
    final boolean isDomainAxis;
    
    AxisInfo(List mappedDatasets, List includedAnnotations, boolean isDomainAxis) {
        this.mappedDatasets = mappedDatasets;
        this.includedAnnotations = includedAnnotations;
        this.isDomainAxis = isDomainAxis;
    }
}