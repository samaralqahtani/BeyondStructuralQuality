public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    validateArguments(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval) {
        if (dataset instanceof BoxAndWhiskerCategoryDataset) {
            return calculateRangeForBoxAndWhiskerDataset(
                    (BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys, minimum, maximum);
        } else if (dataset instanceof IntervalCategoryDataset) {
            return calculateRangeForIntervalCategoryDataset(
                    (IntervalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        } else if (dataset instanceof StatisticalCategoryDataset) {
            return calculateRangeForStatisticalCategoryDataset(
                    (StatisticalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum, maximum);
        }
    }

    return calculateRangeForStandardCategoryDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
}

private static void validateArguments(CategoryDataset dataset, List visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static Range calculateRangeForBoxAndWhiskerDataset(
        BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys, double minimum, double maximum) {

    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        int itemCount = dataset.getColumnCount();

        for (int item = 0; item < itemCount; item++) {
            Number lvalue = dataset.getMinRegularValue(series, item);
            if (lvalue == null) {
                lvalue = dataset.getValue(series, item);
            }
            Number uvalue = dataset.getMaxRegularValue(series, item);
            if (uvalue == null) {
                uvalue = dataset.getValue(series, item);
            }
            minimum = updateMinimum(minimum, lvalue);
            maximum = updateMaximum(maximum, uvalue);
        }
    }
    return createRange(minimum, maximum);
}

private static Range calculateRangeForIntervalCategoryDataset(
        IntervalCategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {

    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            Number lvalue = dataset.getStartValue(series, column);
            Number uvalue = dataset.getEndValue(series, column);
            minimum = updateMinimum(minimum, lvalue);
            maximum = updateMaximum(maximum, uvalue);
        }
    }
    return createRange(minimum, maximum);
}

private static Range calculateRangeForStatisticalCategoryDataset(
        StatisticalCategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {

    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            Number meanN = dataset.getMeanValue(series, column);
            if (meanN != null) {
                double std = getStandardDeviation(dataset, series, column);
                double mean = meanN.doubleValue();
                if (!Double.isNaN(mean)) {
                    minimum = Math.min(minimum, mean - std);
                    maximum = Math.max(maximum, mean + std);
                }
            }
        }
    }
    return createRange(minimum, maximum);
}

private static double getStandardDeviation(StatisticalCategoryDataset dataset, int series, int column) {
    Number stdN = dataset.getStdDevValue(series, column);
    if (stdN != null) {
        double std = stdN.doubleValue();
        return Double.isNaN(std) ? 0.0 : std;
    }
    return 0.0;
}

private static Range calculateRangeForStandardCategoryDataset(
        CategoryDataset dataset, List visibleSeriesKeys, int columnCount, double minimum, double maximum) {

    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            Number value = dataset.getValue(series, column);
            minimum = updateMinimum(minimum, value);
            maximum = updateMaximum(maximum, value);
        }
    }
    return createRange(minimum, maximum);
}

private static double updateMinimum(double currentMinimum, Number value) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        return Math.min(currentMinimum, value.doubleValue());
    }
    return currentMinimum;
}

private static double updateMaximum(double currentMaximum, Number value) {
    if (value != null && !Double.isNaN(value.doubleValue())) {
        return Math.max(currentMaximum, value.doubleValue());
    }
    return currentMaximum;
}

private static Range createRange(double minimum, double maximum) {
    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}