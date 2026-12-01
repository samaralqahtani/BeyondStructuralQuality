public static Range iterateToFindRangeBounds(CategoryDataset dataset, List<Comparable> visibleSeriesKeys, boolean includeInterval) {
    validateArguments(dataset, visibleSeriesKeys);

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    for (Comparable seriesKey : visibleSeriesKeys) {
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
                BoxAndWhiskerCategoryDataset bx = (BoxAndWhiskerCategoryDataset) dataset;
                minimum = calculateBoxAndWhiskerMinimum(bx, series, column, minimum);
                maximum = calculateBoxAndWhiskerMaximum(bx, series, column, maximum);
            } else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
                IntervalCategoryDataset icd = (IntervalCategoryDataset) dataset;
                minimum = calculateIntervalCategoryMinimum(icd, series, column, minimum);
                maximum = calculateIntervalCategoryMaximum(icd, series, column, maximum);
            } else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
                StatisticalCategoryDataset scd = (StatisticalCategoryDataset) dataset;
                minimum = calculateStatisticalCategoryMinimum(scd, series, column, minimum);
                maximum = calculateStatisticalCategoryMaximum(scd, series, column, maximum);
            } else {
                minimum = calculateCategoryMinimum(dataset, series, column, minimum);
                maximum = calculateCategoryMaximum(dataset, series, column, maximum);
            }
        }
    }

    return minimum == Double.POSITIVE_INFINITY ? null : new Range(minimum, maximum);
}

private static void validateArguments(CategoryDataset dataset, List<Comparable> visibleSeriesKeys) {
    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }
}

private static double calculateBoxAndWhiskerMinimum(BoxAndWhiskerCategoryDataset bx, int series, int column, double minimum) {
    Number lvalue = bx.getMinRegularValue(series, column);
    if (lvalue == null) {
        lvalue = bx.getValue(series, column);
    }
    return lvalue != null ? Math.min(minimum, lvalue.doubleValue()) : minimum;
}

private static double calculateBoxAndWhiskerMaximum(BoxAndWhiskerCategoryDataset bx, int series, int column, double maximum) {
    Number uvalue = bx.getMaxRegularValue(series, column);
    if (uvalue == null) {
        uvalue = bx.getValue(series, column);
    }
    return uvalue != null ? Math.max(maximum, uvalue.doubleValue()) : maximum;
}

private static double calculateIntervalCategoryMinimum(IntervalCategoryDataset icd, int series, int column, double minimum) {
    Number lvalue = icd.getStartValue(series, column);
    return lvalue != null && !Double.isNaN(lvalue.doubleValue()) ? Math.min(minimum, lvalue.doubleValue()) : minimum;
}

private static double calculateIntervalCategoryMaximum(IntervalCategoryDataset icd, int series, int column, double maximum) {
    Number uvalue = icd.getEndValue(series, column);
    return uvalue != null && !Double.isNaN(uvalue.doubleValue()) ? Math.max(maximum, uvalue.doubleValue()) : maximum;
}

private static double calculateStatisticalCategoryMinimum(StatisticalCategoryDataset scd, int series, int column, double minimum) {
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
        }
    }
    return minimum;
}

private static double calculateStatisticalCategoryMaximum(StatisticalCategoryDataset scd, int series, int column, double maximum) {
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
            maximum = Math.max(maximum, mean + std);
        }
    }
    return maximum;
}

private static double calculateCategoryMinimum(CategoryDataset dataset, int series, int column, double minimum) {
    Number value = dataset.getValue(series, column);
    return value != null && !Double.isNaN(value.doubleValue()) ? Math.min(minimum, value.doubleValue()) : minimum;
}

private static double calculateCategoryMaximum(CategoryDataset dataset, int series, int column, double maximum) {
    Number value = dataset.getValue(series, column);
    return value != null && !Double.isNaN(value.doubleValue()) ? Math.max(maximum, value.doubleValue()) : maximum;
}