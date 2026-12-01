public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateInputs(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval) {
        if (dataset instanceof BoxAndWhiskerCategoryDataset) {
            return calculateBoxAndWhiskerRange((BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys, minimum, maximum);
        } else if (dataset instanceof IntervalCategoryDataset) {
            return calculateIntervalCategoryRange((IntervalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        } else if (dataset instanceof StatisticalCategoryDataset) {
            return calculateStatisticalCategoryRange((StatisticalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        }
    }

    return calculateStandardCategoryRange(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
}

private static void validateInputs(CategoryDataset dataset, List visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static Range calculateBoxAndWhiskerRange(BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys, double minimum, double maximum) {
    for (Object key : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) key;
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();
        for (int item = 0; item < itemCount; item++) {
            minimum = updateMinimum(minimum, dataset.getMinRegularValue(series, item), dataset.getValue(series, item));
            maximum = updateMaximum(maximum, dataset.getMaxRegularValue(series, item), dataset.getValue(series, item));
        }
    }
    return createRange(minimum, maximum);
}

private static Range calculateIntervalCategoryRange(IntervalCategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    for (Object key : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) key;
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            minimum = updateMinimum(minimum, dataset.getStartValue(series, column));
            maximum = updateMaximum(maximum, dataset.getEndValue(series, column));
        }
    }
    return createRange(minimum, maximum);
}

private static Range calculateStatisticalCategoryRange(StatisticalCategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    for (Object key : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) key;
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number meanN = dataset.getMeanValue(series, column);
            if (meanN != null) {
                double mean = meanN.doubleValue();
                double std = getStandardDeviation(dataset.getStdDevValue(series, column));
                if (!Double.isNaN(mean)) {
                    minimum = Math.min(minimum, mean - std);
                    maximum = Math.max(maximum, mean + std);
                }
            }
        }
    }
    return createRange(minimum, maximum);
}

private static Range calculateStandardCategoryRange(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    for (Object key : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) key;
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number value = dataset.getValue(series, column);
            if (value != null) {
                double v = value.doubleValue();
                if (!Double.isNaN(v)) {
                    minimum = Math.min(minimum, v);
                    maximum = Math.max(maximum, v);
                }
            }
        }
    }
    return createRange(minimum, maximum);
}

private static double updateMinimum(double currentMin, Number value, Number fallback) {
    if (value == null) {
        value = fallback;
    }
    return (value != null) ? Math.min(currentMin, value.doubleValue()) : currentMin;
}

private static double updateMaximum(double currentMax, Number value, Number fallback) {
    if (value == null) {
        value = fallback;
    }
    return (value != null) ? Math.max(currentMax, value.doubleValue()) : currentMax;
}

private static double getStandardDeviation(Number stdN) {
    if (stdN != null) {
        double std = stdN.doubleValue();
        return Double.isNaN(std) ? 0.0 : std;
    }
    return 0.0;
}

private static Range createRange(double minimum, double maximum) {
    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}