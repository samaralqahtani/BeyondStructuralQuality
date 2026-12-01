public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    validateArguments(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
        minimum = findRangeBoundsForBoxAndWhiskerDataset(dataset, visibleSeriesKeys, minimum, maximum);
    } else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        minimum = findRangeBoundsForIntervalCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
    } else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        minimum = findRangeBoundsForStatisticalCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
    } else {
        minimum = findRangeBoundsForCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
    }

    return minimum == Double.POSITIVE_INFINITY ? null : new Range(minimum, maximum);
}

private static void validateArguments(CategoryDataset dataset, List visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static double findRangeBoundsForBoxAndWhiskerDataset(CategoryDataset dataset, List visibleSeriesKeys, double minimum, double maximum) {
    BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();
        for (int item = 0; item < itemCount; item++) {
            Number lvalue = getMinRegularValue(bx, series, item);
            Number uvalue = getMaxRegularValue(bx, series, item);
            minimum = updateMinimum(minimum, lvalue);
            maximum = updateMaximum(maximum, uvalue);
        }
    }
    return minimum;
}

private static Number getMinRegularValue(BoxAndWhiskerCategoryDataset bx, int series, int item) {
    Number lvalue = bx.getMinRegularValue(series, item);
    return lvalue == null ? bx.getValue(series, item) : lvalue;
}

private static Number getMaxRegularValue(BoxAndWhiskerCategoryDataset bx, int series, int item) {
    Number uvalue = bx.getMaxRegularValue(series, item);
    return uvalue == null ? bx.getValue(series, item) : uvalue;
}

private static double findRangeBoundsForIntervalCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
    IntervalCategoryDataset icd = (IntervalCategoryDataset) dataset;
    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number lvalue = icd.getStartValue(series, column);
            Number uvalue = icd.getEndValue(series, column);
            minimum = updateMinimum(minimum, lvalue);
            maximum = updateMaximum(maximum, uvalue);
        }
    }
    return minimum;
}

private static double findRangeBoundsForStatisticalCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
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

private static double getStdDevValue(StatisticalCategoryDataset scd, int series, int column) {
    Number stdN = scd.getStdDevValue(series, column);
    double std = 0.0;
    if (stdN != null) {
        std = stdN.doubleValue();
        if (Double.isNaN(std)) {
            std = 0.0;
        }
    }
    return std;
}

private static double findRangeBoundsForCategoryDataset(CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {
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

private static double updateMinimum(double minimum, Number value) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        minimum = Math.min(minimum, value.doubleValue());
    }
    return minimum;
}

private static double updateMaximum(double maximum, Number value) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        maximum = Math.max(maximum, value.doubleValue());
    }
    return maximum;
}