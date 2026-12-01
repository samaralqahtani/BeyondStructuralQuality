public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    validateArguments(dataset, visibleSeriesKeys);

    RangeBounds bounds;
    if (includeInterval
            && dataset instanceof BoxAndWhiskerCategoryDataset) {
        bounds = findBoxAndWhiskerBounds(
                dataset,
                (BoxAndWhiskerCategoryDataset) dataset,
                visibleSeriesKeys);
    } else if (includeInterval
            && dataset instanceof IntervalCategoryDataset) {
        bounds = findIntervalBounds(
                dataset,
                (IntervalCategoryDataset) dataset,
                visibleSeriesKeys);
    } else if (includeInterval
            && dataset instanceof StatisticalCategoryDataset) {
        bounds = findStatisticalBounds(
                dataset,
                (StatisticalCategoryDataset) dataset,
                visibleSeriesKeys);
    } else {
        bounds = findStandardBounds(dataset, visibleSeriesKeys);
    }

    return bounds.toRange();
}

private static void validateArguments(CategoryDataset dataset,
        List visibleSeriesKeys) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }
}

private static RangeBounds findBoxAndWhiskerBounds(
        CategoryDataset dataset,
        BoxAndWhiskerCategoryDataset boxDataset,
        List visibleSeriesKeys) {

    RangeBounds bounds = new RangeBounds();
    int columnCount = dataset.getColumnCount();

    for (Iterator iterator = visibleSeriesKeys.iterator();
            iterator.hasNext();) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            Number value = boxDataset.getValue(series, column);
            Number lower = boxDataset.getMinRegularValue(series, column);
            Number upper = boxDataset.getMaxRegularValue(series, column);

            bounds.includeMinimum(lower != null ? lower : value, false);
            bounds.includeMaximum(upper != null ? upper : value, false);
        }
    }
    return bounds;
}

private static RangeBounds findIntervalBounds(
        CategoryDataset dataset,
        IntervalCategoryDataset intervalDataset,
        List visibleSeriesKeys) {

    RangeBounds bounds = new RangeBounds();
    int columnCount = dataset.getColumnCount();

    for (Iterator iterator = visibleSeriesKeys.iterator();
            iterator.hasNext();) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            bounds.includeMinimum(
                    intervalDataset.getStartValue(series, column), true);
            bounds.includeMaximum(
                    intervalDataset.getEndValue(series, column), true);
        }
    }
    return bounds;
}

private static RangeBounds findStatisticalBounds(
        CategoryDataset dataset,
        StatisticalCategoryDataset statisticalDataset,
        List visibleSeriesKeys) {

    RangeBounds bounds = new RangeBounds();
    int columnCount = dataset.getColumnCount();

    for (Iterator iterator = visibleSeriesKeys.iterator();
            iterator.hasNext();) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            Number meanValue = statisticalDataset.getMeanValue(
                    series, column);
            if (meanValue == null) {
                continue;
            }

            double mean = meanValue.doubleValue();
            if (Double.isNaN(mean)) {
                continue;
            }

            double standardDeviation = getStandardDeviation(
                    statisticalDataset, series, column);
            bounds.include(
                    mean - standardDeviation,
                    mean + standardDeviation);
        }
    }
    return bounds;
}

private static double getStandardDeviation(
        StatisticalCategoryDataset dataset, int series, int column) {

    Number value = dataset.getStdDevValue(series, column);
    if (value == null || Double.isNaN(value.doubleValue())) {
        return 0.0;
    }
    return value.doubleValue();
}

private static RangeBounds findStandardBounds(
        CategoryDataset dataset, List visibleSeriesKeys) {

    RangeBounds bounds = new RangeBounds();
    int columnCount = dataset.getColumnCount();

    for (Iterator iterator = visibleSeriesKeys.iterator();
            iterator.hasNext();) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < columnCount; column++) {
            bounds.include(dataset.getValue(series, column));
        }
    }
    return bounds;
}

private static final class RangeBounds {

    private double minimum = Double.POSITIVE_INFINITY;
    private double maximum = Double.NEGATIVE_INFINITY;

    void include(Number value) {
        if (value == null) {
            return;
        }

        double number = value.doubleValue();
        if (!Double.isNaN(number)) {
            include(number, number);
        }
    }

    void include(double lower, double upper) {
        this.minimum = Math.min(this.minimum, lower);
        this.maximum = Math.max(this.maximum, upper);
    }

    void includeMinimum(Number value, boolean ignoreNaN) {
        if (value == null) {
            return;
        }

        double number = value.doubleValue();
        if (!ignoreNaN || !Double.isNaN(number)) {
            this.minimum = Math.min(this.minimum, number);
        }
    }

    void includeMaximum(Number value, boolean ignoreNaN) {
        if (value == null) {
            return;
        }

        double number = value.doubleValue();
        if (!ignoreNaN || !Double.isNaN(number)) {
            this.maximum = Math.max(this.maximum, number);
        }
    }

    Range toRange() {
        return this.minimum == Double.POSITIVE_INFINITY
                ? null
                : new Range(this.minimum, this.maximum);
    }
}