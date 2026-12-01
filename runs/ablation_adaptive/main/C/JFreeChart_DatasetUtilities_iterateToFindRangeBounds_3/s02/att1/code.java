public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateInputs(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval) {
        if (dataset instanceof BoxAndWhiskerCategoryDataset) {
            minimum = calculateBoxAndWhiskerMinimum(dataset, visibleSeriesKeys, minimum);
            maximum = calculateBoxAndWhiskerMaximum(dataset, visibleSeriesKeys, maximum);
        } else if (dataset instanceof IntervalCategoryDataset) {
            minimum = calculateIntervalCategoryMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
            maximum = calculateIntervalCategoryMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
        } else if (dataset instanceof StatisticalCategoryDataset) {
            minimum = calculateStatisticalCategoryMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
            maximum = calculateStatisticalCategoryMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
        } else {
            minimum = calculateStandardMinimum(dataset, visibleSeriesKeys, columnCount, minimum);
            maximum = calculateStandardMaximum(dataset, visibleSeriesKeys, columnCount, maximum);
        }
    }

    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}

private static void validateInputs(CategoryDataset dataset, List visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static double calculateBoxAndWhiskerMinimum(CategoryDataset dataset, List visibleSeriesKeys, double minimum) {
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

// Similar methods for calculateBoxAndWhiskerMaximum, calculateIntervalCategoryMinimum, calculateIntervalCategoryMaximum, calculateStatisticalCategoryMinimum, calculateStatisticalCategoryMaximum, calculateStandardMinimum, calculateStandardMaximum