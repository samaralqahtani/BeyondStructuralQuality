public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    validateRangeArguments(dataset, visibleSeriesKeys);

    Bounds bounds;
    if (!includeInterval) {
        bounds = findCategoryBounds(dataset, visibleSeriesKeys);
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
        bounds = findCategoryBounds(dataset, visibleSeriesKeys);
    }
    return bounds.toRange();
}

private static void validateRangeArguments(CategoryDataset dataset,
        List visibleSeriesKeys) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }
}

private static Bounds findBoxAndWhiskerBounds(
        BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys) {

    Bounds bounds = new Bounds();
    int columnCount = dataset.getColumnCount();

    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            Number lower = dataset.getMinRegularValue(series, column);
            if (lower == null) {
                lower = dataset.getValue(series, column);
            }

            Number upper = dataset.getMaxRegularValue(series, column);
            if (upper == null) {
                upper = dataset.getValue(series, column);
            }

            bounds.includeLower(lower, false);
            bounds.includeUpper(upper, false);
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

private static Bounds findCategoryBounds(CategoryDataset dataset,
        List visibleSeriesKeys) {

    Bounds bounds = new Bounds();
    int columnCount = dataset.getColumnCount();

    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            Number value = dataset.getValue(series, column);
            if (value != null) {
                double numericValue = value.doubleValue();
                if (!Double.isNaN(numericValue)) {
                    bounds.include(numericValue, numericValue);
                }
            }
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

    private void includeLower(Number value, boolean ignoreNaN) {
        if (value == null) {
            return;
        }

        double numericValue = value.doubleValue();
        if (!ignoreNaN || !Double.isNaN(numericValue)) {
            this.minimum = Math.min(this.minimum, numericValue);
        }
    }

    private void includeUpper(Number value, boolean ignoreNaN) {
        if (value == null) {
            return;
        }

        double numericValue = value.doubleValue();
        if (!ignoreNaN || !Double.isNaN(numericValue)) {
            this.maximum = Math.max(this.maximum, numericValue);
        }
    }

    private void include(double lower, double upper) {
        this.minimum = Math.min(this.minimum, lower);
        this.maximum = Math.max(this.maximum, upper);
    }

    private Range toRange() {
        return this.minimum == Double.POSITIVE_INFINITY
                ? null
                : new Range(this.minimum, this.maximum);
    }
}