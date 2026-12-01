public static Range iterateToFindRangeBounds(CategoryDataset dataset,
        List visibleSeriesKeys, boolean includeInterval) {

    if (dataset == null) {
        throw new IllegalArgumentException("Null 'dataset' argument.");
    }
    if (visibleSeriesKeys == null) {
        throw new IllegalArgumentException(
                "Null 'visibleSeriesKeys' argument.");
    }

    double minimum = Double.POSITIVE_INFINITY;
    double maximum = Double.NEGATIVE_INFINITY;
    int columnCount = dataset.getColumnCount();

    if (includeInterval && dataset instanceof BoxAndWhiskerCategoryDataset) {
        minimum = maximum = updateBoundsForBoxAndWhiskerDataset(
                (BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys, 
                minimum, maximum);
    }
    else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        minimum = maximum = updateBoundsForIntervalDataset(
                (IntervalCategoryDataset) dataset, visibleSeriesKeys, 
                columnCount, minimum, maximum);
    }
    else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        minimum = maximum = updateBoundsForStatisticalDataset(
                (StatisticalCategoryDataset) dataset, visibleSeriesKeys, 
                columnCount, minimum, maximum);
    }
    else {
        minimum = maximum = updateBoundsForStandardDataset(
                dataset, visibleSeriesKeys, columnCount, minimum, maximum);
    }

    if (minimum == Double.POSITIVE_INFINITY) {
        return null;
    }
    else {
        return new Range(minimum, maximum);
    }
}

private static double updateBoundsForBoxAndWhiskerDataset(
        BoxAndWhiskerCategoryDataset dataset, List visibleSeriesKeys,
        double minimum, double maximum) {
    
    double min = minimum;
    double max = maximum;
    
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
            if (lvalue != null) {
                min = Math.min(min, lvalue.doubleValue());
            }
            if (uvalue != null) {
                max = Math.max(max, uvalue.doubleValue());
            }
        }
    }
    return min == Double.POSITIVE_INFINITY ? max : min;
}

private static double updateBoundsForIntervalDataset(
        IntervalCategoryDataset dataset, List visibleSeriesKeys,
        int columnCount, double minimum, double maximum) {
    
    double min = minimum;
    double max = maximum;
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number lvalue = dataset.getStartValue(series, column);
            Number uvalue = dataset.getEndValue(series, column);
            if (lvalue != null && !Double.isNaN(lvalue.doubleValue())) {
                min = Math.min(min, lvalue.doubleValue());
            }
            if (uvalue != null && !Double.isNaN(uvalue.doubleValue())) {
                max = Math.max(max, uvalue.doubleValue());
            }
        }
    }
    return min == Double.POSITIVE_INFINITY ? max : min;
}

private static double updateBoundsForStatisticalDataset(
        StatisticalCategoryDataset dataset, List visibleSeriesKeys,
        int columnCount, double minimum, double maximum) {
    
    double min = minimum;
    double max = maximum;
    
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
                    min = Math.min(min, mean - std);
                    max = Math.max(max, mean + std);
                }
            }
        }
    }
    return min == Double.POSITIVE_INFINITY ? max : min;
}

private static double updateBoundsForStandardDataset(
        CategoryDataset dataset, List visibleSeriesKeys,
        int columnCount, double minimum, double maximum) {
    
    double min = minimum;
    double max = maximum;
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number value = dataset.getValue(series, column);
            if (value != null) {
                double v = value.doubleValue();
                if (!Double.isNaN(v)) {
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
            }
        }
    }
    return min == Double.POSITIVE_INFINITY ? max : min;
}