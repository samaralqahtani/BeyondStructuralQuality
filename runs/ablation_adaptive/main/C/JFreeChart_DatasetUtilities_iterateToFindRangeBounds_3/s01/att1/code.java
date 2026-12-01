public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateDatasetAndVisibleSeriesKeys(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
        minimum = calculateBoxAndWhiskerCategoryDatasetMinimum(dataset, visibleSeriesKeys, minimum);
        maximum = calculateBoxAndWhiskerCategoryDatasetMaximum(dataset, visibleSeriesKeys, maximum);
    } else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        minimum = calculateIntervalCategoryDatasetMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
        maximum = calculateIntervalCategoryDatasetMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
    } else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        minimum = calculateStatisticalCategoryDatasetMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
        maximum = calculateStatisticalCategoryDatasetMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
    } else {
        minimum = calculateCategoryDatasetMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
        maximum = calculateCategoryDatasetMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
    }

    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}

private static void validateDatasetAndVisibleSeriesKeys(CategoryDataset dataset, List visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static double calculateBoxAndWhiskerCategoryDatasetMinimum(CategoryDataset dataset, List visibleSeriesKeys, double minimum) {
    BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();
        for (int item = 0; item < itemCount; item++) {
            Number lvalue = bx.getMinRegularValue(series, item);
            if (lvalue == null) {
                lvalue = bx.getValue(series, item);
            }
            if (lvalue != null) {
                minimum = Math.min(minimum, lvalue.doubleValue());
            }
        }
    }
    return minimum;
}

// Similar methods for calculateBoxAndWhiskerCategoryDatasetMaximum, calculateIntervalCategoryDatasetMinimum, calculateIntervalCategoryDatasetMaximum, calculateStatisticalCategoryDatasetMinimum, calculateStatisticalCategoryDatasetMaximum, calculateCategoryDatasetMinimum, calculateCategoryDatasetMaximum