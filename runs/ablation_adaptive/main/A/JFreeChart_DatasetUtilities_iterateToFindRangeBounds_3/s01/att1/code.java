public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateArguments(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval) {
        if (dataset instanceof BoxAndWhiskerCategoryDataset) {
            minimum = findMinMaxForBoxAndWhiskerDataset(dataset, visibleSeriesKeys, minimum, maximum);
        } else if (dataset instanceof IntervalCategoryDataset) {
            minimum = findMinMaxForIntervalCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        } else if (dataset instanceof StatisticalCategoryDataset) {
            minimum = findMinMaxForStatisticalCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        } else {
            minimum = findMinMaxForCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        }
    }

    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}

private static void validateArguments(CategoryDataset dataset, List visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static double findMinMaxForBoxAndWhiskerDataset(CategoryDataset dataset, List visibleSeriesKeys, double minimum, double maximum) {
    BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();
        for (int item = 0; item < itemCount; item++) {
            minimum = calculateMinimum(bx.getMinRegularValue(series, item), bx.getValue(series, item), minimum);
            maximum = calculateMaximum(bx.getMaxRegularValue(series, item), bx.getValue(series, item), maximum);
        }
    }
    return minimum;
}

private static double findMinMaxForIntervalCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    IntervalCategoryDataset icd = (IntervalCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            minimum = calculateMinimum(icd.getStartValue(series, column), minimum);
            maximum = calculateMaximum(icd.getEndValue(series, column), maximum);
        }
    }
    return minimum;
}

private static double findMinMaxForStatisticalCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    StatisticalCategoryDataset scd = (StatisticalCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number meanN = scd.getMeanValue(series, column);
            if (meanN != null) {
                double std = getStdDevValue(scd, series, column);
                double mean = meanN.doubleValue();
                if (!Double.isNaN(mean)) {
                    minimum = Math.min(minimum, mean - std);
                    maximum = Math.max(maximum, mean + std);
                }
            }
        }
    }
    return minimum;
}

private static double findMinMaxForCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    for (Comparable seriesKey : visibleSeriesKeys) {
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
    return minimum;
}

private static double calculateMinimum(Number value1, Number value2, double minimum) {
    if (value1 == null) {
        value1 = value2;
    }
    if (value1 != null) {
        minimum = Math.min(minimum, value1.doubleValue());
    }
    return minimum;
}

private static double calculateMaximum(Number value1, Number value2, double maximum) {
    if (value1 == null) {
        value1 = value2;
    }
    if (value1 != null) {
        maximum = Math.max(maximum, value1.doubleValue());
    }
    return maximum;
}

private static double calculateMinimum(Number value, double minimum) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        minimum = Math.min(minimum, value.doubleValue());
    }
    return minimum;
}

private static double calculateMaximum(Number value, double maximum) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        maximum = Math.max(maximum, value.doubleValue());
    }
    return maximum;
}

private static double getStdDevValue(StatisticalCategoryDataset scd, int series, int column) {
    double std = 0.0;
    Number stdN = scd.getStdDevValue(series, column);
    if (stdN != null) {
        std = stdN.doubleValue();
        if (Double.isNaN(std)) {
            std = 0.0;
        }
    }
    return std;
}