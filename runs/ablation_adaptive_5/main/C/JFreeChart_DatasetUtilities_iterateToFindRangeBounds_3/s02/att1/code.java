public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }

    if (!includeInterval) {
        return findCategoryValueBounds(dataset, visibleSeriesKeys);
    }
    if (dataset instanceof BoxAndWhiskerCategoryDataset) {
        return findBoxAndWhiskerBounds(
                (BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys);
    }
    if (dataset instanceof IntervalCategoryDataset) {
        return findIntervalCategoryBounds(
                (IntervalCategoryDataset) dataset, visibleSeriesKeys);
    }
    if (dataset instanceof StatisticalCategoryDataset) {
        return findStatisticalCategoryBounds(
                (StatisticalCategoryDataset) dataset, visibleSeriesKeys);
    }
    return findCategoryValueBounds(dataset, visibleSeriesKeys);
}

private static Range findBoxAndWhiskerBounds(
        BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys) {

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int item = 0; item < dataset.getColumnCount(); item++) {
            Number value = dataset.getValue(series, item);
            Number lower = dataset.getMinRegularValue(series, item);
            Number upper = dataset.getMaxRegularValue(series, item);

            if (lower == null) {
                lower = value;
            }
            if (upper == null) {
                upper = value;
            }
            if (lower != null) {
                minimum = Math.min(minimum, lower.doubleValue());
            }
            if (upper != null) {
                maximum = Math.max(maximum, upper.doubleValue());
            }
        }
    }
    return createRange(minimum, maximum);
}

private static Range findIntervalCategoryBounds(
        IntervalCategoryDataset dataset, List visibleSeriesKeys) {

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number lower = dataset.getStartValue(series, column);
            Number upper = dataset.getEndValue(series, column);

            if (isValidNumber(lower)) {
                minimum = Math.min(minimum, lower.doubleValue());
            }
            if (isValidNumber(upper)) {
                maximum = Math.max(maximum, upper.doubleValue());
            }
        }
    }
    return createRange(minimum, maximum);
}

private static Range findStatisticalCategoryBounds(
        StatisticalCategoryDataset dataset, List visibleSeriesKeys) {

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number meanValue = dataset.getMeanValue(series, column);
            if (meanValue == null) {
                continue;
            }

            double mean = meanValue.doubleValue();
            if (Double.isNaN(mean)) {
                continue;
            }

            double standardDeviation = getStandardDeviation(
                    dataset.getStdDevValue(series, column));
            minimum = Math.min(minimum, mean - standardDeviation);
            maximum = Math.max(maximum, mean + standardDeviation);
        }
    }
    return createRange(minimum, maximum);
}

private static Range findCategoryValueBounds(CategoryDataset dataset,
        List visibleSeriesKeys) {

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    Iterator iterator = visibleSeriesKeys.iterator();

    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);

        for (int column = 0; column < dataset.getColumnCount(); column++) {
            Number value = dataset.getValue(series, column);
            if (isValidNumber(value)) {
                double numericValue = value.doubleValue();
                minimum = Math.min(minimum, numericValue);
                maximum = Math.max(maximum, numericValue);
            }
        }
    }
    return createRange(minimum, maximum);
}

private static boolean isValidNumber(Number value) {
    return value != null && !Double.isNaN(value.doubleValue());
}

private static double getStandardDeviation(Number value) {
    if (value == null || Double.isNaN(value.doubleValue())) {
        return 0.0;
    }
    return value.doubleValue();
}

private static Range createRange(double minimum, double maximum) {
    if (minimum == Double.POSITIVE_INFINITY) {
        return null;
    }
    return new Range(minimum, maximum);
}