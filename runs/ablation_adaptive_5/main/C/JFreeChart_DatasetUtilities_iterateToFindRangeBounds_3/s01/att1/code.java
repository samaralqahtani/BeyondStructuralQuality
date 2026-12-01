public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    validateRangeArguments(dataset, visibleSeriesKeys);

    double[] bounds = new double[] {
        Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY
    };

    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        updateCategoryBounds(dataset, series, includeInterval, bounds);
    }

    if (bounds[0] == Double.POSITIVE_INFINITY) {
        return null;
    }
    return new Range(bounds[0], bounds[1]);
}

private static void validateRangeArguments(CategoryDataset dataset,
        List visibleSeriesKeys) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }
}

private static void updateCategoryBounds(CategoryDataset dataset, int series,
        boolean includeInterval, double[] bounds) {

    if (!includeInterval) {
        updateStandardCategoryBounds(dataset, series, bounds);
    }
    else if (dataset instanceof BoxAndWhiskerCategoryDataset) {
        updateBoxAndWhiskerBounds(
                (BoxAndWhiskerCategoryDataset) dataset, series, bounds);
    }
    else if (dataset instanceof IntervalCategoryDataset) {
        updateIntervalCategoryBounds(
                (IntervalCategoryDataset) dataset, series, bounds);
    }
    else if (dataset instanceof StatisticalCategoryDataset) {
        updateStatisticalCategoryBounds(
                (StatisticalCategoryDataset) dataset, series, bounds);
    }
    else {
        updateStandardCategoryBounds(dataset, series, bounds);
    }
}

private static void updateBoxAndWhiskerBounds(
        BoxAndWhiskerCategoryDataset dataset, int series, double[] bounds) {

    int itemCount = dataset.getColumnCount();
    for (int item = 0; item < itemCount; item++) {
        Number lower = dataset.getMinRegularValue(series, item);
        if (lower == null) {
            lower = dataset.getValue(series, item);
        }

        Number upper = dataset.getMaxRegularValue(series, item);
        if (upper == null) {
            upper = dataset.getValue(series, item);
        }

        if (lower != null) {
            bounds[0] = Math.min(bounds[0], lower.doubleValue());
        }
        if (upper != null) {
            bounds[1] = Math.max(bounds[1], upper.doubleValue());
        }
    }
}

private static void updateIntervalCategoryBounds(
        IntervalCategoryDataset dataset, int series, double[] bounds) {

    int columnCount = dataset.getColumnCount();
    for (int column = 0; column < columnCount; column++) {
        updateMinimum(bounds, dataset.getStartValue(series, column));
        updateMaximum(bounds, dataset.getEndValue(series, column));
    }
}

private static void updateStatisticalCategoryBounds(
        StatisticalCategoryDataset dataset, int series, double[] bounds) {

    int columnCount = dataset.getColumnCount();
    for (int column = 0; column < columnCount; column++) {
        Number meanValue = dataset.getMeanValue(series, column);
        if (meanValue == null) {
            continue;
        }

        double mean = meanValue.doubleValue();
        if (Double.isNaN(mean)) {
            continue;
        }

        double standardDeviation = 0.0;
        Number deviationValue = dataset.getStdDevValue(series, column);
        if (deviationValue != null) {
            standardDeviation = deviationValue.doubleValue();
            if (Double.isNaN(standardDeviation)) {
                standardDeviation = 0.0;
            }
        }

        bounds[0] = Math.min(bounds[0], mean - standardDeviation);
        bounds[1] = Math.max(bounds[1], mean + standardDeviation);
    }
}

private static void updateStandardCategoryBounds(CategoryDataset dataset,
        int series, double[] bounds) {

    int columnCount = dataset.getColumnCount();
    for (int column = 0; column < columnCount; column++) {
        Number value = dataset.getValue(series, column);
        updateMinimum(bounds, value);
        updateMaximum(bounds, value);
    }
}

private static void updateMinimum(double[] bounds, Number value) {
    if (value != null) {
        double v = value.doubleValue();
        if (!Double.isNaN(v)) {
            bounds[0] = Math.min(bounds[0], v);
        }
    }
}

private static void updateMaximum(double[] bounds, Number value) {
    if (value != null) {
        double v = value.doubleValue();
        if (!Double.isNaN(v)) {
            bounds[1] = Math.max(bounds[1], v);
        }
    }
}