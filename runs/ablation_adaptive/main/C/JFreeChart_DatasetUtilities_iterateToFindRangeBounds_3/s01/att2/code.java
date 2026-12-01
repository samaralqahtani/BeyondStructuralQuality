public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateDatasetAndVisibleSeriesKeys(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
        minimum = calculateMinimum((BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys, minimum);
        maximum = calculateMaximum((BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys, maximum);
    } else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        minimum = calculateMinimum((IntervalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum);
        maximum = calculateMaximum((IntervalCategoryDataset) dataset, visibleSeriesKeys, columnCount, maximum);
    } else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        minimum = calculateMinimum((StatisticalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum);
        maximum = calculateMaximum((StatisticalCategoryDataset) dataset, visibleSeriesKeys, columnCount, maximum);
    } else {
        minimum = calculateMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
        maximum = calculateMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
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

private static double calculateMinimum(BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys, double minimum) {
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();
        for (int item = 0; item < itemCount; item++) {
            Number lvalue = dataset.getMinRegularValue(series, item);
            if (lvalue == null) {
                lvalue = dataset.getValue(series, item);
            }
            if (lvalue != null) {
                minimum = Math.min(minimum, lvalue.doubleValue());
            }
        }
    }
    return minimum;
}

// Similar methods for calculateMaximum(BoxAndWhiskerCategoryDataset, List, double), calculateMinimum(IntervalCategoryDataset, List, int, double), calculateMaximum(IntervalCategoryDataset, List, int, double), calculateMinimum(StatisticalCategoryDataset, List, int, double), calculateMaximum(StatisticalCategoryDataset, List, int, double), calculateMinimum(CategoryDataset, List, int, double), calculateMaximum(CategoryDataset, List, int, double)