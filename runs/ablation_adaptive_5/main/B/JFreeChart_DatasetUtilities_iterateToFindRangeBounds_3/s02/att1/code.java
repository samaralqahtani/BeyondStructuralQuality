public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }

    double[] bounds = createEmptyBounds();

    if (includeInterval
            && dataset instanceof BoxAndWhiskerCategoryDataset) {
        findBoxAndWhiskerBounds(
                dataset, visibleSeriesKeys, bounds);
    }
    else if (includeInterval
            && dataset instanceof IntervalCategoryDataset) {
        findIntervalCategoryBounds(
                dataset, visibleSeriesKeys, bounds);
    }
    else if (includeInterval
            && dataset instanceof StatisticalCategoryDataset) {
        findStatisticalCategoryBounds(
                dataset, visibleSeriesKeys, bounds);
    }
    else {
        findCategoryBounds(dataset, visibleSeriesKeys, bounds);
    }

    return createRange(bounds);
}

private static double[] createEmptyBounds() {
    return new double[] {
        Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY
    };
}

private static void findBoxAndWhiskerBounds(CategoryDataset dataset,
        List visibleSeriesKeys, double[] bounds) {

    BoxAndWhiskerCategoryDataset boxDataset
            = (BoxAndWhiskerCategoryDataset) dataset;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number lower = boxDataset.getMinRegularValue(series, column);
            Number upper = boxDataset.getMaxRegularValue(series, column);

            if (lower == null) {
                lower = boxDataset.getValue(series, column);
            }
            if (upper == null) {
                upper = boxDataset.getValue(series, column);
            }

            updateLowerBound(bounds, lower, false);
            updateUpperBound(bounds, upper, false);
        }
    }
}

private static void findIntervalCategoryBounds(CategoryDataset dataset,
        List visibleSeriesKeys, double[] bounds) {

    IntervalCategoryDataset intervalDataset
            = (IntervalCategoryDataset) dataset;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            updateLowerBound(bounds,
                    intervalDataset.getStartValue(series, column), true);
            updateUpperBound(bounds,
                    intervalDataset.getEndValue(series, column), true);
        }
    }
}

private static void findStatisticalCategoryBounds(CategoryDataset dataset,
        List visibleSeriesKeys, double[] bounds) {

    StatisticalCategoryDataset statisticalDataset
            = (StatisticalCategoryDataset) dataset;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            updateStatisticalBounds(
                    statisticalDataset, series, column, bounds);
        }
    }
}

private static void updateStatisticalBounds(
        StatisticalCategoryDataset dataset, int series, int column,
        double[] bounds) {

    Number meanValue = dataset.getMeanValue(series, column);
    if (meanValue == null) {
        return;
    }

    double mean = meanValue.doubleValue();
    if (Double.isNaN(mean)) {
        return;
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

private static void findCategoryBounds(CategoryDataset dataset,
        List visibleSeriesKeys, double[] bounds) {

    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number value = dataset.getValue(series, column);
            updateLowerBound(bounds, value, true);
            updateUpperBound(bounds, value, true);
        }
    }
}

private static void updateLowerBound(double[] bounds, Number value,
        boolean ignoreNaN) {

    if (value == null) {
        return;
    }

    double number = value.doubleValue();
    if (!ignoreNaN || !Double.isNaN(number)) {
        bounds[0] = Math.min(bounds[0], number);
    }
}

private static void updateUpperBound(double[] bounds, Number value,
        boolean ignoreNaN) {

    if (value == null) {
        return;
    }

    double number = value.doubleValue();
    if (!ignoreNaN || !Double.isNaN(number)) {
        bounds[1] = Math.max(bounds[1], number);
    }
}

private static Range createRange(double[] bounds) {
    if (bounds[0] == Double.POSITIVE_INFINITY) {
        return null;
    }
    return new Range(bounds[0], bounds[1]);
}