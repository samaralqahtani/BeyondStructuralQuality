public Range getDataRange(ValueAxis axis) {
    List mappedDatasets = new ArrayList();
    List includedAnnotations = new ArrayList();

    boolean domainAxis = collectDomainAxisData(
            axis, mappedDatasets, includedAnnotations);
    domainAxis = collectRangeAxisData(
            axis, mappedDatasets, includedAnnotations, domainAxis);

    Range result = findBounds(mappedDatasets, includedAnnotations, domainAxis);
    return result;
}

private boolean collectDomainAxisData(ValueAxis axis,
                                      List mappedDatasets,
                                      List includedAnnotations) {
    int axisIndex = getDomainAxisIndex(axis);
    if (axisIndex < 0) {
        return true;
    }

    mappedDatasets.addAll(getDatasetsMappedToDomainAxis(
            new Integer(axisIndex)));
    addPlotAnnotations(axisIndex, includedAnnotations);
    return true;
}

private boolean collectRangeAxisData(ValueAxis axis,
                                     List mappedDatasets,
                                     List includedAnnotations,
                                     boolean domainAxis) {
    int axisIndex = getRangeAxisIndex(axis);
    if (axisIndex < 0) {
        return domainAxis;
    }

    mappedDatasets.addAll(getDatasetsMappedToRangeAxis(
            new Integer(axisIndex)));
    addPlotAnnotations(axisIndex, includedAnnotations);
    return false;
}

private void addPlotAnnotations(int axisIndex, List includedAnnotations) {
    if (axisIndex == 0) {
        addBoundsAnnotations(this.annotations, includedAnnotations);
    }
}

private Range findBounds(List mappedDatasets,
                         List includedAnnotations,
                         boolean domainAxis) {
    Range result = findDatasetBounds(
            mappedDatasets, includedAnnotations, domainAxis);
    return addAnnotationBounds(result, includedAnnotations, domainAxis);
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
            Range bounds = findDatasetBounds(
                    dataset, renderer, domainAxis);
            result = Range.combine(result, bounds);
            addRendererAnnotations(renderer, includedAnnotations);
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

private void addRendererAnnotations(XYItemRenderer renderer,
                                    List includedAnnotations) {
    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer itemRenderer
                = (AbstractXYItemRenderer) renderer;
        addBoundsAnnotations(
                itemRenderer.getAnnotations(), includedAnnotations);
    }
}

private void addBoundsAnnotations(Collection annotations,
                                  List includedAnnotations) {
    Iterator iterator = annotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotation annotation = (XYAnnotation) iterator.next();
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add(annotation);
        }
    }
}

private Range addAnnotationBounds(Range result,
                                  List includedAnnotations,
                                  boolean domainAxis) {
    Iterator iterator = includedAnnotations.iterator();
    while (iterator.hasNext()) {
        XYAnnotationBoundsInfo annotation
                = (XYAnnotationBoundsInfo) iterator.next();
        if (annotation.getIncludeInDataBounds()) {
            Range bounds = domainAxis
                    ? annotation.getXRange()
                    : annotation.getYRange();
            result = Range.combine(result, bounds);
        }
    }
    return result;
}