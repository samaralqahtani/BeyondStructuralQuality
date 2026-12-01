public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    requireNonNull(dataset, "dataset");
    requireNonNull(visibleSeriesKeys, "visibleSeriesKeys");

    Bounds bounds;
    if (!includeInterval) {
        bounds = findStandardBounds(dataset, visibleSeriesKeys);
    } else if (dataset instanceof BoxAndWhiskerCategoryDataset) {
        bounds = findBoxAndWhiskerBounds(
                (BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys);
    } else if (dataset instanceof IntervalCategoryDataset) {
        bounds = findIntervalBounds(
                (IntervalCategoryDataset) dataset, visibleSeriesKeys);
    } else if (dataset instanceof StatisticalCategoryDataset) {
        bounds = findStatisticalBounds(
                (StatisticalCategoryDataset) dataset, visibleSeriesKeys);
    } else {
        bounds = findStandardBounds(dataset, visibleSeriesKeys);
    }
    return bounds.toRange();
}

private static void requireNonNull(Object value, String argumentName) {
    if (value == null) {
        throw new IllegalArgumentException(
                "Null '" + argumentName + "' argument.");
    }
}

private static Bounds findBoxAndWhiskerBounds(
        BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys) {

    Bounds bounds = new Bounds();
    int columnCount = dataset.getColumnCount();

    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            Number value = dataset.getValue(series, column);
            Number lower = dataset.getMinRegularValue(series, column);
            Number upper = dataset.getMaxRegularValue(series, column);

            bounds.includeLower(lower != null ? lower : value, false);
            bounds.includeUpper(upper != null ? upper : value, false);
        }
    }
    return bounds;
}

private static Bounds findIntervalBounds(
        IntervalCategoryDataset dataset, List visibleSeriesKeys) {

    Bounds bounds = new Bounds();
    int columnCount = dataset.getColumnCount();

    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            bounds.includeLower(dataset.getStartValue(series, column), true);
            bounds.includeUpper(dataset.getEndValue(series, column), true);
        }
    }
    return bounds;
}

private static Bounds findStatisticalBounds(
        StatisticalCategoryDataset dataset, List visibleSeriesKeys) {

    Bounds bounds = new Bounds();
    int columnCount = dataset.getColumnCount();

    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            Number meanValue = dataset.getMeanValue(series, column);
            if (meanValue == null) {
                continue;
            }

            double mean = meanValue.doubleValue();
            if (Double.isNaN(mean)) {
                continue;
            }

            double standardDeviation = valueOrZero(
                    dataset.getStdDevValue(series, column));
            bounds.include(mean - standardDeviation, mean + standardDeviation);
        }
    }
    return bounds;
}

private static Bounds findStandardBounds(
        CategoryDataset dataset, List visibleSeriesKeys) {

    Bounds bounds = new Bounds();
    int columnCount = dataset.getColumnCount();

    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            bounds.include(dataset.getValue(series, column), true);
        }
    }
    return bounds;
}

private static double valueOrZero(Number value) {
    if (value == null || Double.isNaN(value.doubleValue())) {
        return 0.0;
    }
    return value.doubleValue();
}

private static final class Bounds {

    private double minimum = Double.POSITIVE_INFINITY;
    private double maximum = Double.NEGATIVE_INFINITY;

    void include(Number value, boolean ignoreNaN) {
        includeLower(value, ignoreNaN);
        includeUpper(value, ignoreNaN);
    }

    void includeLower(Number value, boolean ignoreNaN) {
        if (isUsable(value, ignoreNaN)) {
            minimum = Math.min(minimum, value.doubleValue());
        }
    }

    void includeUpper(Number value, boolean ignoreNaN) {
        if (isUsable(value, ignoreNaN)) {
            maximum = Math.max(maximum, value.doubleValue());
        }
    }

    void include(double lower, double upper) {
        minimum = Math.min(minimum, lower);
        maximum = Math.max(maximum, upper);
    }

    Range toRange() {
        return minimum == Double.POSITIVE_INFINITY
                ? null
                : new Range(minimum, maximum);
    }

    private boolean isUsable(Number value, boolean ignoreNaN) {
        return value != null
                && (!ignoreNaN || !Double.isNaN(value.doubleValue()));
    }
}