public static Range iterateToFindRangeBounds(CategoryDataset dataset, List<Comparable> visibleSeriesKeys, boolean includeInterval) {
    validateDatasetAndVisibleSeriesKeys(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
                BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
                minimum = calculateMinimum(minimum, bx.getMinRegularValue(series, column), bx.getValue(series, column));
                maximum = calculateMaximum(maximum, bx.getMaxRegularValue(series, column), bx.getValue(series, column));
            } else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
                IntervalCategoryDataset icd = (IntervalCategoryDataset) dataset;
                minimum = calculateMinimum(minimum, icd.getStartValue(series, column));
                maximum = calculateMaximum(maximum, icd.getEndValue(series, column));
            } else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
                StatisticalCategoryDataset scd = (StatisticalCategoryDataset) dataset;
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
            } else {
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
    }

    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}

private static void validateDatasetAndVisibleSeriesKeys(CategoryDataset dataset, List<Comparable> visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static double calculateMinimum(double minimum, Number... values) {
    for (Number value : values) {
        if (value != null) {
            minimum = Math.min(minimum, value.doubleValue());
        }
    }
    return minimum;
}

private static double calculateMaximum(double maximum, Number... values) {
    for (Number value : values) {
        if (value != null) {
            maximum = Math.max(maximum, value.doubleValue());
        }
    }
    return maximum;
}