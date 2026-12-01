public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException("Null 'visibleSeriesKeys' argument.");
    }

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
        minimum = findBoxAndWhiskerMinimum((BoxAndWhiskerCategoryDataset) dataset, 
                                          visibleSeriesKeys, columnCount, minimum, maximum).getMin();
        maximum = findBoxAndWhiskerMaximum((BoxAndWhiskerCategoryDataset) dataset, 
                                          visibleSeriesKeys, columnCount, minimum, maximum).getMax();
    }
    else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        Range range = findIntervalCategoryRange((IntervalCategoryDataset) dataset, 
                                               visibleSeriesKeys, columnCount);
        minimum = Math.min(minimum, range.getMin());
        maximum = Math.max(maximum, range.getMax());
    }
    else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        Range range = findStatisticalCategoryRange((StatisticalCategoryDataset) dataset, 
                                                 visibleSeriesKeys, columnCount);
        minimum = Math.min(minimum, range.getMin());
        maximum = Math.max(maximum, range.getMax());
    }
    else {
        Range range = findStandardCategoryRange(dataset, visibleSeriesKeys, columnCount);
        minimum = Math.min(minimum, range.getMin());
        maximum = Math.max(maximum, range.getMax());
    }

    if (minimum == Double.POSITIVE_INFINITY) {
        return null;
    }
    else {
        return new Range(minimum, maximum);
    }
}

private static Range findBoxAndWhiskerMinimum(BoxAndWhiskerCategoryDataset dataset,
                                             List visibleSeriesKeys, int columnCount,
                                             double currentMin, double currentMax) {
    double minimum = currentMin;
    double maximum = currentMax;
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int item = 0; item < columnCount; item++) {
            Number lvalue = dataset.getMinRegularValue(series, item);
            if (lvalue == null) {
                lvalue = dataset.getValue(series, item);
            }
            if (lvalue != null) {
                minimum = Math.min(minimum, lvalue.doubleValue());
            }
        }
    }
    return new Range(minimum, maximum);
}

private static Range findBoxAndWhiskerMaximum(BoxAndWhiskerCategoryDataset dataset,
                                             List visibleSeriesKeys, int columnCount,
                                             double currentMin, double currentMax) {
    double minimum = currentMin;
    double maximum = currentMax;
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int item = 0; item < columnCount; item++) {
            Number uvalue = dataset.getMaxRegularValue(series, item);
            if (uvalue == null) {
                uvalue = dataset.getValue(series, item);
            }
            if (uvalue != null) {
                maximum = Math.max(maximum, uvalue.doubleValue());
            }
        }
    }
    return new Range(minimum, maximum);
}

private static Range findIntervalCategoryRange(IntervalCategoryDataset dataset,
                                              List visibleSeriesKeys, int columnCount) {
    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    
    Number lvalue, uvalue;
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            lvalue = dataset.getStartValue(series, column);
            uvalue = dataset.getEndValue(series, column);
            if (lvalue != null && !Double.isNaN(lvalue.doubleValue())) {
                minimum = Math.min(minimum, lvalue.doubleValue());
            }
            if (uvalue != null && !Double.isNaN(uvalue.doubleValue())) {
                maximum = Math.max(maximum, uvalue.doubleValue());
            }
        }
    }
    return new Range(minimum, maximum);
}

private static Range findStatisticalCategoryRange(StatisticalCategoryDataset dataset,
                                                 List visibleSeriesKeys, int columnCount) {
    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number meanN = dataset.getMeanValue(series, column);
            if (meanN != null) {
                double std = 0.0;
                Number stdN = dataset.getStdDevValue(series, column);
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
    return new Range(minimum, maximum);
}

private static Range findStandardCategoryRange(CategoryDataset dataset,
                                              List visibleSeriesKeys, int columnCount) {
    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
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
    return new Range(minimum, maximum);
}

private static class Range {
    private final double min;
    private final double max;
    
    public Range(double min, double max) {
        this.min = min;
        this.max = max;
    }
    
    public double getMin() { return min; }
    public double getMax() { return max; }
}