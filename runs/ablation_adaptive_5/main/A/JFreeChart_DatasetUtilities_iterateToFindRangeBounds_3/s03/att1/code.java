public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }

    Bounds bounds = new Bounds();

    if (!includeInterval) {
        findStandardBounds(dataset, visibleSeriesKeys, bounds);
    } else if (dataset instanceof BoxAndWhiskerCategoryDataset) {
        findBoxAndWhiskerBounds(
                (BoxAndWhiskerCategoryDataset) dataset,
                visibleSeriesKeys, bounds);
    } else if (dataset instanceof IntervalCategoryDataset) {
        findIntervalBounds(
                (IntervalCategoryDataset) dataset,
                visibleSeriesKeys, bounds);
    } else if (dataset instanceof StatisticalCategoryDataset) {
        findStatisticalBounds(
                (StatisticalCategoryDataset) dataset,
                visibleSeriesKeys, bounds);
    } else {
        findStandardBounds(dataset, visibleSeriesKeys, bounds);
    }

    return bounds.toRange();
}

private static void findBoxAndWhiskerBounds(
        BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys,
        Bounds bounds) {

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
}

private static void findIntervalBounds(IntervalCategoryDataset dataset,
        List visibleSeriesKeys, Bounds bounds) {

    int columnCount = dataset.getColumnCount();
    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            bounds.includeLower(
                    dataset.getStartValue(series, column), true);
            bounds.includeUpper(
                    dataset.getEndValue(series, column), true);
        }
    }
}

private static void findStatisticalBounds(
        StatisticalCategoryDataset dataset, List visibleSeriesKeys,
        Bounds bounds) {

    int columnCount = dataset.getColumnCount();
    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            includeStatisticalValue(dataset, series, column, bounds);
        }
    }
}

private static void includeStatisticalValue(
        StatisticalCategoryDataset dataset, int series, int column,
        Bounds bounds) {

    Number meanValue = dataset.getMeanValue(series, column);
    if (meanValue == null) {
        return;
    }

    double mean = meanValue.doubleValue();
    if (Double.isNaN(mean)) {
        return;
    }

    double standardDeviation = 0.0;
    Number deviationValue = dataset.getStdDevValue(series, column);
    if (deviationValue != null
            && !Double.isNaN(deviationValue.doubleValue())) {
        standardDeviation = deviationValue.doubleValue();
    }

    bounds.include(mean - standardDeviation, mean + standardDeviation);
}

private static void findStandardBounds(CategoryDataset dataset,
        List visibleSeriesKeys, Bounds bounds) {

    int columnCount = dataset.getColumnCount();
    for (Object key : visibleSeriesKeys) {
        int series = dataset.getRowIndex((Comparable) key);
        for (int column = 0; column < columnCount; column++) {
            bounds.include(dataset.getValue(series, column), true);
        }
    }
}

private static final class Bounds {

    private double minimum = Double.POSITIVE_INFINITY;
    private double maximum = Double.NEGATIVE_INFINITY;

    private void include(Number value, boolean ignoreNaN) {
        if (value == null) {
            return;
        }

        double numericValue = value.doubleValue();
        if (ignoreNaN && Double.isNaN(numericValue)) {
            return;
        }

        include(numericValue, numericValue);
    }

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
        if (this.minimum == Double.POSITIVE_INFINITY) {
            return null;
        }
        return new Range(this.minimum, this.maximum);
    }
}