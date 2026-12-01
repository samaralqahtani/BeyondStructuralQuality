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
        maximum = findBoxAndWhiskerMinimum((BoxAndWhiskerCategoryDataset) dataset, 
                                          visibleSeriesKeys, columnCount, minimum, maximum).getMax();
    }
    else if (includeInterval && dataset instanceof IntervalCategoryDataset) {
        minimum = findIntervalMinimum((IntervalCategoryDataset) dataset, 
                                     visibleSeriesKeys, columnCount, minimum, maximum).getMin();
        maximum = findIntervalMinimum((IntervalCategoryDataset) dataset, 
                                    visibleSeriesKeys, columnCount, minimum, maximum).getMax();
    }
    else if (includeInterval && dataset instanceof StatisticalCategoryDataset) {
        minimum = findStatisticalMinimum((StatisticalCategoryDataset) dataset, 
                                        visibleSeriesKeys, columnCount, minimum, maximum).getMin();
        maximum = findStatisticalMinimum((StatisticalCategoryDataset) dataset, 
                                       visibleSeriesKeys, columnCount, minimum, maximum).getMax();
    }
    else {
        minimum = findStandardMinimum(dataset, visibleSeriesKeys, columnCount, minimum, maximum).getMin();
        maximum = findStandardMinimum(dataset, visibleSeriesKeys, columnCount, minimum, maximum).getMax();
    }

    if (minimum == Double.POSITIVE_INFINITY) {
        return null;
    } else {
        return new Range(minimum, maximum);
    }
}

private static Range findBoxAndWhiskerMinimum(BoxAndWhiskerCategoryDataset dataset,
        List visibleSeriesKeys, int columnCount, double initialMin, double initialMax) {
    double minimum = initialMin;
    double maximum = initialMax;
    
    for (Object seriesKeyObj : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) seriesKeyObj;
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
    return new Range(minimum, maximum);
}

private static Range findIntervalMinimum(IntervalCategoryDataset dataset,
        List visibleSeriesKeys, int columnCount, double initialMin, double initialMax) {
    double minimum = initialMin;
    double maximum = initialMax;
    
    for (Object seriesKeyObj : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) seriesKeyObj;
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
    return new Range(minimum, maximum);
}

private static Range findStatisticalMinimum(StatisticalCategoryDataset dataset,
        List visibleSeriesKeys, int columnCount, double initialMin, double initialMax) {
    double minimum = initialMin;
    double maximum = initialMax;
    
    for (Object seriesKeyObj : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) seriesKeyObj;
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

private static Range findStandardMinimum(CategoryDataset dataset,
        List visibleSeriesKeys, int columnCount, double initialMin, double initialMax) {
    double minimum = initialMin;
    double maximum = initialMax;
    
    for (Object seriesKeyObj : visibleSeriesKeys) {
        Comparable seriesKey = (Comparable) seriesKeyObj;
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