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
                (BoxAndWhiskerCategoryDataset) dataset, visibleSeriesKeys, minimum, maximum);
    }
    else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        minimum = maximum = updateBoundsForIntervalDataset(
                (IntervalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum, maximum);
    }
    else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        minimum = maximum = updateBoundsForStatisticalDataset(
                (StatisticalCategoryDataset) dataset, visibleSeriesKeys, columnCount, minimum, maximum);
    }
    else {
        minimum = maximum = updateBoundsForStandardDataset(dataset, visibleSeriesKeys, columnCount, minimum, maximum);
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
                minimum = Math.min(minimum, lvalue.doubleValue());
            }
            if (uvalue != null) {
                maximum = Math.max(maximum, uvalue.doubleValue());
            }
        }
    }
    return combineMinMax(minimum, maximum);
}

private static double updateBoundsForIntervalDataset(
        IntervalCategoryDataset dataset, List visibleSeriesKeys, 
        int columnCount, double minimum, double maximum) {
    
    Iterator iterator = visibleSeriesKeys.iterator();
    while (iterator.hasNext()) {
        Comparable seriesKey = (Comparable) iterator.next();
        int series = dataset.getRowIndex(seriesKey);
        for (int column = 0; column < columnCount; column++) {
            Number lvalue = dataset.getStartValue(series, column);
            Number uvalue = dataset.getEndValue(series, column);
            if (lvalue != null && !Double.isNaN(lvalue.doubleValue())) {
                minimum = Math.min(minimum, lvalue.doubleValue());
            }
            if (uvalue != null && !Double.isNaN(uvalue.doubleValue())) {
                maximum = Math.max(maximum, uvalue.doubleValue());
            }
        }
    }
    return combineMinMax(minimum, maximum);
}

private static double updateBoundsForStatisticalDataset(
        StatisticalCategoryDataset dataset, List visibleSeriesKeys, 
        int columnCount, double minimum, double maximum) {
    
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
    return combineMinMax(minimum, maximum);
}

private static double updateBoundsForStandardDataset(
        CategoryDataset dataset, List visibleSeriesKeys, 
        int columnCount, double minimum, double maximum) {
    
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
    return combineMinMax(minimum, maximum);
}

private static double combineMinMax(double min, double max) {
    return min == Double.POSITIVE_INFINITY ? max : max;
}