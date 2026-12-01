public Range getDataRange(ValueAxis axis) {
    Range result = null;
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();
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

    Iterator iterator = mappedDatasets.iterator();
    while (iterator.hasNext()) {
        XYDataset dataset = (XYDataset) iterator.next();
        if (dataset != null) {
            XYItemRenderer renderer = getRendererForDataset(dataset);
            result = Range.combine(result,
                    findDataBounds(dataset, renderer, domainAxis));
            addRendererAnnotations(renderer, includedAnnotations);
        }
    }

    return addAnnotationBounds(result, includedAnnotations, domainAxis);
}

private void addPlotAnnotations(int axisIndex, List includedAnnotations) {
    if (axisIndex == 0) {
        addBoundsAnnotations(this.annotations, includedAnnotations);
    }
}

private void addRendererAnnotations(XYItemRenderer renderer,
                                    List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer itemRenderer
                = (AbstractXYItemRenderer) renderer;
        addBoundsAnnotations(itemRenderer.getAnnotations(),
                includedAnnotations);
    }
}

private void addBoundsAnnotations(Collection source, List destination) {
    Iterator iterator = source.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            destination.add(annotation);
        }
    }
}

private Range findDataBounds(XYDataset dataset,
                             XYItemRenderer renderer,
                             boolean domainAxis) {
    if (domainAxis) {
        return renderer != null
                ? renderer.findDomainBounds(dataset)
                : DatasetUtilities.findDomainBounds(dataset);
    }
    return renderer != null
            ? renderer.findRangeBounds(dataset)
            : DatasetUtilities.findRangeBounds(dataset);
}

private Range addAnnotationBounds(Range result,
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