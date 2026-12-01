public Range getDataRange(ValueAxis axis) {
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean domainAxis = collectMappedDatasets(
            axis, mappedDatasets, includedAnnotations);

    Range result = findDatasetBounds(
            mappedDatasets, includedAnnotations, domainAxis);

    return combineAnnotationBounds(
            result, includedAnnotations, domainAxis);
}

private boolean collectMappedDatasets(ValueAxis axis,
                                      List mappedDatasets,
                                      List includedAnnotations) {
    boolean domainAxis = true;

    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        mappedDatasets.addAll(getDatasetsMappedToDomainAxis(
                new Integer(domainIndex)));
        addPlotAnnotations(domainIndex, includedAnnotations);
    }

    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        domainAxis = false;
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(
                new Integer(rangeIndex)));
        addPlotAnnotations(rangeIndex, includedAnnotations);
    }

    return domainAxis;
}

private void addPlotAnnotations(int axisIndex, List includedAnnotations) {
    if (axisIndex == 0) {
        addBoundsAnnotations(this.annotations, includedAnnotations);
    }
}

private Range findDatasetBounds(List mappedDatasets,
                                List includedAnnotations,
                                boolean domainAxis) {
    Range result = null;
    Iterator iterator = mappedDatasets.iterator();

    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = Range.combine(
                    result, findDatasetBounds(dataset, renderer, domainAxis));
            addRendererAnnotations(renderer, includedAnnotations);
        }
    }

    return result;
}

private Range findDatasetBounds(XYDataset dataset,
                                XYItemRenderer renderer,
                                boolean domainAxis) {
    if (domainAxis) {
        if (renderer != null) {
            return renderer.findDomainBounds(dataset);
        }
        return DatasetUtilities.findDomainBounds(dataset);
    }

    if (renderer != null) {
        return renderer.findRangeBounds(dataset);
    }
    return DatasetUtilities.findRangeBounds(dataset);
}

private void addRendererAnnotations(XYItemRenderer renderer,
                                    List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer itemRenderer
                = (AbstractXYItemRenderer) renderer;
        addBoundsAnnotations(
                itemRenderer.getAnnotations(), includedAnnotations);
    }
}

private void addBoundsAnnotations(Collection source,
                                  List includedAnnotations) {
    Iterator iterator = source.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(annotation);
        }
    }
}

private Range combineAnnotationBounds(Range result,
                                      List includedAnnotations,
                                      boolean domainAxis) {
    Iterator iterator = includedAnnotations.iterator();

    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo annotation
                = (XYAnnotationBoundsInfo) iterator.next();
        if (annotation.getIncludeInDataBounds()) {
            Range annotationRange = domainAxis
                    ? annotation.getXRange() : annotation.getYRange();
            result = Range.combine(result, annotationRange);
        }
    }

    return result;
}