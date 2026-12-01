public static Range iterateToFindRangeBounds(CategoryDataset dataset, List visibleSeriesKeys, boolean includeInterval) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    for (int i = 0; i < visibleSeriesKeys.size(); i++) {
        Comparable seriesKey = (Comparable) visibleSeriesKeys.get(i);
        int series = dataset.getRowIndex(seriesKey);

        if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
            BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
            handleBoxAndWhiskerCategoryDataset(minimum, maximum, series, bx);
        } else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
            IntervalCategoryDataset icd = (IntervalCategoryDataset) dataset;
            handleIntervalCategoryDataset(minimum, maximum, series, columnCount, icd);
        } else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
            StatisticalCategoryDataset scd = (StatisticalCategoryDataset) dataset;
            handleStatisticalCategoryDataset(minimum, maximum, series, columnCount, scd);
        } else {
            handleCategoryDataset(minimum, maximum, series, columnCount, dataset);
        }
    }

    return (minimum == Double.POSITIVE_INFINITY) ? null : new Range(minimum, maximum);
}

private static void handleBoxAndWhiskerCategoryDataset(double minimum, double maximum, int series, BoxAndWhiskerCategoryDataset bx) {
    int itemCount = bx.getColumnCount();
    for (int item = 0; item < itemCount; item++) {
        Number lvalue = bx.getMinRegularValue(series, item);
        if (lvalue == null) {
            lvalue = bx.getValue(series, item);
        }
        Number uvalue = bx.getMaxRegularValue(series, item);
        if (uvalue == null) {
            uvalue = bx.getValue(series, item);
        }
        if (lvalue != null) {
            minimum = Math.min(minimum, lvalue.doubleValue());
        }
        if (uvalue != null) {
            maximum = Math.max(maximum, uvalue.doubleValue());
        }
    }
}

private static void handleIntervalCategoryDataset(double minimum, double maximum, int series, int columnCount, IntervalCategoryDataset icd) {
    for (int column = 0; column < columnCount; column++) {
        Number lvalue = icd.getStartValue(series, column);
        Number uvalue = icd.getEndValue(series, column);
        if (lvalue != null && !Double.isNaN(lvalue.doubleValue())) {
            minimum = Math.min(minimum, lvalue.doubleValue());
        }
        if (uvalue != null && !Double.isNaN(uvalue.doubleValue())) {
            maximum = Math.max(maximum, uvalue.doubleValue());
        }
    }
}

private static void handleStatisticalCategoryDataset(double minimum, double maximum, int series, int columnCount, StatisticalCategoryDataset scd) {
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

private static void handleCategoryDataset(double minimum, double maximum, int series, int columnCount, CategoryDataset dataset) {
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