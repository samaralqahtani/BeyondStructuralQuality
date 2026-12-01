public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateArguments(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval) {
        if (dataset instanceof BoxAndWhiskerCategoryDataset) {
            minimum = findMinMaxValuesForBoxAndWhiskerDataset(dataset, visibleSeriesKeys, minimum, maximum);
        } else if (dataset instanceof IntervalCategoryDataset) {
            minimum = findMinMaxValuesForIntervalCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        } else if (dataset instanceof StatisticalCategoryDataset) {
            minimum = findMinMaxValuesForStatisticalCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        } else {
            minimum = findMinMaxValuesForCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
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

private static double findMinMaxValuesForBoxAndWhiskerDataset(CategoryDataset dataset, List visibleSeriesKeys, double minimum, double maximum) {
    BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();
        for (int item = 0; item < itemCount; item++) {
            Number lvalue = bx.getMinRegularValue(series, item);
            Number uvalue = bx.getMaxRegularValue(series, item);
            minimum = findMinimum(lvalue, bx.getValue(series, item), minimum);
            maximum = findMaximum(uvalue, bx.getValue(series, item), maximum);
        }
    }
    return minimum;
}

private static double findMinMaxValuesForIntervalCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    IntervalCategoryDataset icd = (IntervalCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number lvalue = icd.getStartValue(series, column);
            Number uvalue = icd.getEndValue(series, column);
            minimum = findMinimum(lvalue, minimum);
            maximum = findMaximum(uvalue, maximum);
        }
    }
    return minimum;
}

private static double findMinMaxValuesForStatisticalCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    StatisticalCategoryDataset scd = (StatisticalCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number meanN = scd.getMeanValue(series, column);
            if (meanN != null) {
                double std = 0.0;
                Number stdN = scd.getStdDevValue(series, column);
                if (stdN != null) {
                    std = stdN.doubleValue();
                    if (Double.isNaN(std)) {
                        std = 0.0;
                    }
                }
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

private static double findMinMaxValuesForCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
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

private static double findMinimum(Number value, Number defaultValue, double minimum) {
    if (value == null) {
        value = defaultValue;
    }
    if (value != null) {
        minimum = Math.min(minimum, value.doubleValue());
    }
    return minimum;
}

private static double findMaximum(Number value, Number defaultValue, double maximum) {
    if (value == null) {
        value = defaultValue;
    }
    if (value != null) {
        maximum = Math.max(maximum, value.doubleValue());
    }
    return maximum;
}

private static double findMinimum(Number value, double minimum) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        minimum = Math.min(minimum, value.doubleValue());
    }
    return minimum;
}

private static double findMaximum(Number value, double maximum) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        maximum = Math.max(maximum, value.doubleValue());
    }
    return maximum;
}