public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }

    double[] bounds;
    if (includeInterval
            && dataset instanceof BoxAndWhiskerCategoryDataset) {
        bounds = findBoxAndWhiskerBounds(
                dataset, (BoxAndWhiskerCategoryDataset) dataset,
                visibleSeriesKeys);
    }
    else if (includeInterval
            && dataset instanceof IntervalCategoryDataset) {
        bounds = findIntervalBounds(
                dataset, (IntervalCategoryDataset) dataset,
                visibleSeriesKeys);
    }
    else if (includeInterval
            && dataset instanceof StatisticalCategoryDataset) {
        bounds = findStatisticalBounds(
                dataset, (StatisticalCategoryDataset) dataset,
                visibleSeriesKeys);
    }
    else {
        bounds = findCategoryBounds(dataset, visibleSeriesKeys);
    }

    return createRange(bounds);
}

private static double[] findBoxAndWhiskerBounds(
        CategoryDataset dataset, BoxAndWhiskerCategoryDataset boxDataset,
        List visibleSeriesKeys) {

    double[] bounds = createEmptyBounds();
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number lower = boxDataset.getMinRegularValue(series, column);
            if (lower == null) {
                lower = boxDataset.getValue(series, column);
            }

            Number upper = boxDataset.getMaxRegularValue(series, column);
            if (upper == null) {
                upper = boxDataset.getValue(series, column);
            }

            updateBounds(bounds, lower, upper, false);
        }
    }
    return bounds;
}

private static double[] findIntervalBounds(
        CategoryDataset dataset, IntervalCategoryDataset intervalDataset,
        List visibleSeriesKeys) {

    double[] bounds = createEmptyBounds();
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < dataset.getColumnCount(); column++) {
            updateBounds(bounds,
                    intervalDataset.getStartValue(series, column),
                    intervalDataset.getEndValue(series, column), true);
        }
    }
    return bounds;
}

private static double[] findStatisticalBounds(
        CategoryDataset dataset,
        StatisticalCategoryDataset statisticalDataset,
        List visibleSeriesKeys) {

    double[] bounds = createEmptyBounds();
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number meanValue = statisticalDataset.getMeanValue(
                    series, column);
            if (meanValue != null) {
                updateStatisticalBounds(bounds, meanValue,
                        statisticalDataset.getStdDevValue(series, column));
            }
        }
    }
    return bounds;
}

private static double[] findCategoryBounds(CategoryDataset dataset,
        List visibleSeriesKeys) {

    double[] bounds = createEmptyBounds();
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number value = dataset.getValue(series, column);
            updateBounds(bounds, value, value, true);
        }
    }
    return bounds;
}

private static void updateStatisticalBounds(double[] bounds,
        Number meanValue, Number deviationValue) {

    double mean = meanValue.doubleValue();
    if (Double.isNaN(mean)) {
        return;
    }

    double deviation = 0.0;
    if (deviationValue != null) {
        deviation = deviationValue.doubleValue();
        if (Double.isNaN(deviation)) {
            deviation = 0.0;
        }
    }

    bounds[0] = Math.min(bounds[0], mean - deviation);
    bounds[1] = Math.max(bounds[1], mean + deviation);
}

private static void updateBounds(double[] bounds, Number lower,
        Number upper, boolean ignoreNaN) {

    if (lower != null) {
        double value = lower.doubleValue();
        if (!ignoreNaN || !Double.isNaN(value)) {
            bounds[0] = Math.min(bounds[0], value);
        }
    }
    if (upper != null) {
        double value = upper.doubleValue();
        if (!ignoreNaN || !Double.isNaN(value)) {
            bounds[1] = Math.max(bounds[1], value);
        }
    }
}

private static double[] createEmptyBounds() {
    return new double[] {
        Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY
    };
}

private static Range createRange(double[] bounds) {
    if (bounds[0] == Double.POSITIVE_INFINITY) {
        return null;
    }
    return new Range(bounds[0], bounds[1]);
}