public Range getDataRange(ValueAxis axis) {
    List<XYDataset> mappedDatasets = new ArrayList<XYDataset>();
    List<XYAnnotationBoundsInfo> includedAnnotations =
            new ArrayList<XYAnnotationBoundsInfo>();

    boolean domainAxis = collectMappedDatasets(
            axis, mappedDatasets, includedAnnotations);

    Range result = null;
    for (XYDataset dataset : mappedDatasets) {
        if (dataset == null) {
            continue;
        }

        XYItemRenderer renderer = getRendererForDataset(dataset);
        result = Range.combine(
                result, findDatasetBounds(dataset, renderer, domainAxis));
        collectRendererAnnotations(renderer, includedAnnotations);
    }

    return combineAnnotationBounds(
            result, includedAnnotations, domainAxis);
}

private boolean collectMappedDatasets(
        ValueAxis axis,
        List<XYDataset> mappedDatasets,
        List<XYAnnotationBoundsInfo> includedAnnotations) {

    boolean domainAxis = true;

    int domainIndex = getDomainAxisIndex(axis);
    if (domainIndex >= 0) {
        mappedDatasets.addAll(
                getDatasetsMappedToDomainAxis(Integer.valueOf(domainIndex)));
        if (domainIndex == 0) {
            collectBoundsAnnotations(this.annotations, includedAnnotations);
        }
    }

    int rangeIndex = getRangeAxisIndex(axis);
    if (rangeIndex >= 0) {
        domainAxis = false;
        mappedDatasets.addAll(
                getDatasetsMappedToRangeAxis(Integer.valueOf(rangeIndex)));
        if (rangeIndex == 0) {
            collectBoundsAnnotations(this.annotations, includedAnnotations);
        }
    }

    return domainAxis;
}

private Range findDatasetBounds(
        XYDataset dataset,
        XYItemRenderer renderer,
        boolean domainAxis) {

    if (renderer == null) {
        return domainAxis
                ? DatasetUtilities.findDomainBounds(dataset)
                : DatasetUtilities.findRangeBounds(dataset);
    }

    return domainAxis
            ? renderer.findDomainBounds(dataset)
            : renderer.findRangeBounds(dataset);
}

private void collectRendererAnnotations(
        XYItemRenderer renderer,
        List<XYAnnotationBoundsInfo> includedAnnotations) {

    if (renderer instanceof AbstractXYItemRenderer) {
        AbstractXYItemRenderer itemRenderer =
                (AbstractXYItemRenderer) renderer;
        collectBoundsAnnotations(
                itemRenderer.getAnnotations(), includedAnnotations);
    }
}

private void collectBoundsAnnotations(
        Collection<?> annotations,
        List<XYAnnotationBoundsInfo> includedAnnotations) {

    for (Object annotation : annotations) {
        if (annotation instanceof XYAnnotationBoundsInfo) {
            includedAnnotations.add((XYAnnotationBoundsInfo) annotation);
        }
    }
}

private Range combineAnnotationBounds(
        Range result,
        List<XYAnnotationBoundsInfo> annotations,
        boolean domainAxis) {

    for (XYAnnotationBoundsInfo annotation : annotations) {
        if (annotation.getIncludeInDataBounds()) {
            Range annotationRange = domainAxis
                    ? annotation.getXRange()
                    : annotation.getYRange();
            result = Range.combine(result, annotationRange);
        }
    }

    return result;
}