public Range getDataRange(ValueAxis axis) {
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
    boolean domainAxis = collectMappedDatasets(
            axis, mappedDatasets, includedAnnotations);

    Range result = findDatasetBounds(
            mappedDatasets, includedAnnotations, domainAxis);

    return includeAnnotationBounds(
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
        collectPlotAnnotations(domainIndex, includedAnnotations);
    }

    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        domainAxis = false;
        mappedDatasets.addAll(getDatasetsMappedToRangeAxis(
                new Integer(rangeIndex)));
        collectPlotAnnotations(rangeIndex, includedAnnotations);
    }

    return domainAxis;
}

private void collectPlotAnnotations(int axisIndex,
                                    List includedAnnotations) {
    if (axisIndex == 0) {
        collectBoundsAnnotations(this.annotations, includedAnnotations);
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
            result = Range.combine(result, findDatasetBounds(
                    dataset, renderer, domainAxis));
            collectRendererAnnotations(renderer, includedAnnotations);
        }
    }

    return result;
}

private Range findDatasetBounds(XYDataset dataset,
                                XYItemRenderer renderer,
                                boolean domainAxis) {
    if (renderer != null) {
        return domainAxis
                ? renderer.findDomainBounds(dataset)
                : renderer.findRangeBounds(dataset);
    }

    return domainAxis
            ? DatasetUtilities.findDomainBounds(dataset)
            : DatasetUtilities.findRangeBounds(dataset);
}

private void collectRendererAnnotations(XYItemRenderer renderer,
                                        List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer xyRenderer
                = (AbstractXYItemRenderer) renderer;
        collectBoundsAnnotations(
                xyRenderer.getAnnotations(), includedAnnotations);
    }
}

private void collectBoundsAnnotations(Collection source,
                                      List destination) {
    Iterator iterator = source.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            destination.add(annotation);
        }
    }
}

private Range includeAnnotationBounds(Range result,
                                      List includedAnnotations,
                                      boolean domainAxis) {
    Iterator iterator = includedAnnotations.iterator();

    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo annotation
                = (XYAnnotationBoundsInfo) iterator.next();
        if (annotation.getIncludeInDataBounds()) {
            Range annotationRange = domainAxis
                    ? annotation.getXRange()
                    : annotation.getYRange();
            result = Range.combine(result, annotationRange);
        }
    }

    return result;
}