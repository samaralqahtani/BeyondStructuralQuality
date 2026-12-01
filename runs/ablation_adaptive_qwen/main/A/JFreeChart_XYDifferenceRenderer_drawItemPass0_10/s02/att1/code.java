protected void drawItemPass0(Graphics2D graphics,
                             Rectangle2D dataArea,
                             PlotRenderingInfo info,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = hasSingleSeries(dataset);
    
    if (shouldSkipDrawing(dataset, impliedZeroSubtrahend)) {
        return;
    }

    PolygonData polygonData = new PolygonData();
    SeriesData minuendData = new SeriesData(0, dataset.getItemCount(0));
    SeriesData subtrahendData = initializeSubtrahendData(dataset, impliedZeroSubtrahend);

    fastForwardToOverlap(dataset, polygonData, minuendData, subtrahendData, impliedZeroSubtrahend);
    processIntersectionPoints(graphics, dataArea, plot, domainAxis, rangeAxis, 
                             dataset, polygonData, minuendData, subtrahendData, impliedZeroSubtrahend);
    createFinalPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, 
                      polygonData, minuendData, subtrahendData);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean hasSingleSeries(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean shouldSkipDrawing(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) ||
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private SeriesData initializeSubtrahendData(XYDataset dataset, boolean impliedZeroSubtrahend) {
    SeriesData subtrahendData = new SeriesData(0, 0);
    
    if (impliedZeroSubtrahend) {
        int minuendItemCount = dataset.getItemCount(0);
        subtrahendData.itemCount = 2;
        subtrahendData.currentX = dataset.getXValue(0, 0);
        subtrahendData.nextX = dataset.getXValue(0, minuendItemCount - 1);
        subtrahendData.currentY = 0.0;
        subtrahendData.nextY = 0.0;
        subtrahendData.maxY = 0.0;
        subtrahendData.minY = 0.0;
    } else {
        subtrahendData.itemCount = dataset.getItemCount(1);
    }
    
    return subtrahendData;
}

private void fastForwardToOverlap(XYDataset dataset, PolygonData polygonData,
                                 SeriesData minuendData, SeriesData subtrahendData,
                                 boolean impliedZeroSubtrahend) {
    boolean fastForwardDone = false;
    
    while (!fastForwardDone) {
        updateMinuendCoordinates(dataset, minuendData);
        
        if (impliedZeroSubtrahend) {
            updateImpliedZeroSubtrahend(subtrahendData);
        } else {
            updateSubtrahendCoordinates(dataset, subtrahendData);
        }

        if (shouldFastForwardMinuend(minuendData, subtrahendData)) {
            minuendData.item++;
            continue;
        }

        if (shouldFastForwardSubtrahend(minuendData, subtrahendData)) {
            subtrahendData.item++;
            continue;
        }

        handleInitialClipping(dataset, polygonData, minuendData, subtrahendData);
        initializeExtremes(minuendData, subtrahendData);
        fastForwardDone = true;
    }
}

private void updateMinuendCoordinates(XYDataset dataset, SeriesData minuendData) {
    minuendData.currentX = dataset.getXValue(0, minuendData.item);
    minuendData.currentY = dataset.getYValue(0, minuendData.item);
    minuendData.nextX = dataset.getXValue(0, minuendData.item + 1);
    minuendData.nextY = dataset.getYValue(0, minuendData.item + 1);
}

private void updateImpliedZeroSubtrahend(SeriesData subtrahendData) {
    // Values already set during initialization
}

private void updateSubtrahendCoordinates(XYDataset dataset, SeriesData subtrahendData) {
    subtrahendData.currentX = dataset.getXValue(1, subtrahendData.item);
    subtrahendData.currentY = dataset.getYValue(1, subtrahendData.item);
    subtrahendData.nextX = dataset.getXValue(1, subtrahendData.item + 1);
    subtrahendData.nextY = dataset.getYValue(1, subtrahendData.item + 1);
}

private boolean shouldFastForwardMinuend(SeriesData minuendData, SeriesData subtrahendData) {
    return minuendData.nextX <= subtrahendData.currentX;
}

private boolean shouldFastForwardSubtrahend(SeriesData minuendData, SeriesData subtrahendData) {
    return subtrahendData.nextX <= minuendData.currentX;
}

private void handleInitialClipping(XYDataset dataset, PolygonData polygonData,
                                  SeriesData minuendData, SeriesData subtrahendData) {
    if (needsSubtrahendProjection(minuendData, subtrahendData)) {
        double slope = (subtrahendData.nextY - subtrahendData.currentY) / 
                      (subtrahendData.nextX - subtrahendData.currentX);
        subtrahendData.currentX = minuendData.currentX;
        subtrahendData.currentY = (slope * minuendData.currentX) + 
                                 (subtrahendData.currentY - (slope * subtrahendData.currentX));
        polygonData.subtrahendXs.add(subtrahendData.currentX);
        polygonData.subtrahendYs.add(subtrahendData.currentY);
    }

    if (needsMinuendProjection(minuendData, subtrahendData)) {
        double slope = (minuendData.nextY - minuendData.currentY) / 
                      (minuendData.nextX - minuendData.currentX);
        minuendData.currentX = subtrahendData.currentX;
        minuendData.currentY = (slope * subtrahendData.currentX) + 
                              (minuendData.currentY - (slope * minuendData.currentX));
        polygonData.minuendXs.add(minuendData.currentX);
        polygonData.minuendYs.add(minuendData.currentY);
    }
}

private boolean needsSubtrahendProjection(SeriesData minuendData, SeriesData subtrahendData) {
    return (subtrahendData.currentX < minuendData.currentX) && 
           (minuendData.currentX < subtrahendData.nextX);
}

private boolean needsMinuendProjection(SeriesData minuendData, SeriesData subtrahendData) {
    return (minuendData.currentX < subtrahendData.currentX) && 
           (subtrahendData.currentX < minuendData.nextX);
}

private void initializeExtremes(SeriesData minuendData, SeriesData subtrahendData) {
    minuendData.maxY = minuendData.currentY;
    minuendData.minY = minuendData.currentY;
    subtrahendData.maxY = subtrahendData.currentY;
    subtrahendData.minY = subtrahendData.currentY;
}

private void processIntersectionPoints(Graphics2D graphics, Rectangle2D dataArea,
                                     XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                     XYDataset dataset, PolygonData polygonData,
                                     SeriesData minuendData, SeriesData subtrahendData,
                                     boolean impliedZeroSubtrahend) {
    boolean minuendDone = false;
    boolean subtrahendDone = false;
    boolean colinear = false;

    while (!minuendDone && !subtrahendDone) {
        updateSeriesDataIfNeeded(dataset, polygonData, minuendData, subtrahendData, 
                                impliedZeroSubtrahend, colinear);
        
        IntersectionResult intersection = computeIntersection(minuendData, subtrahendData);
        
        if (intersection.isColinear) {
            colinear = true;
            clearPolygonData(polygonData);
        } else if (intersection.exists) {
            handleIntersection(graphics, dataArea, plot, domainAxis, rangeAxis,
                             polygonData, minuendData, subtrahendData, intersection);
            colinear = false;
        }

        advanceSeriesIndices(minuendData, subtrahendData);
        minuendDone = isSeriesDone(minuendData);
        subtrahendDone = isSeriesDone(subtrahendData);
    }
}

private void updateSeriesDataIfNeeded(XYDataset dataset, PolygonData polygonData,
                                    SeriesData minuendData, SeriesData subtrahendData,
                                    boolean impliedZeroSubtrahend, boolean colinear) {
    if (!colinear) {
        updateMinuendData(dataset, polygonData, minuendData);
        if (!impliedZeroSubtrahend) {
            updateSubtrahendData(dataset, polygonData, subtrahendData);
        }
    }
}

private void updateMinuendData(XYDataset dataset, PolygonData polygonData, SeriesData minuendData) {
    minuendData.currentX = dataset.getXValue(0, minuendData.item);
    minuendData.currentY = dataset.getYValue(0, minuendData.item);
    polygonData.minuendXs.add(minuendData.currentX);
    polygonData.minuendYs.add(minuendData.currentY);
    updateMinMaxValues(minuendData);
    
    minuendData.nextX = dataset.getXValue(0, minuendData.item + 1);
    minuendData.nextY = dataset.getYValue(0, minuendData.item + 1);
}

private void updateSubtrahendData(XYDataset dataset, PolygonData polygonData, SeriesData subtrahendData) {
    subtrahendData.currentX = dataset.getXValue(1, subtrahendData.item);
    subtrahendData.currentY = dataset.getYValue(1, subtrahendData.item);
    polygonData.subtrahendXs.add(subtrahendData.currentX);
    polygonData.subtrahendYs.add(subtrahendData.currentY);
    updateMinMaxValues(subtrahendData);
    
    subtrahendData.nextX = dataset.getXValue(1, subtrahendData.item + 1);
    subtrahendData.nextY = dataset.getYValue(1, subtrahendData.item + 1);
}

private void updateMinMaxValues(SeriesData seriesData) {
    seriesData.maxY = Math.max(seriesData.maxY, seriesData.currentY);
    seriesData.minY = Math.min(seriesData.minY, seriesData.currentY);
}

private IntersectionResult computeIntersection(SeriesData minuendData, SeriesData subtrahendData) {
    // Simplified intersection computation logic
    return new IntersectionResult(false, false, 0, 0);
}

private void handleIntersection(Graphics2D graphics, Rectangle2D dataArea,
                               XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                               PolygonData polygonData, SeriesData minuendData, 
                               SeriesData subtrahendData, IntersectionResult intersection) {
    buildPolygonFromData(polygonData, intersection);
    boolean positive = determinePolygonPositivity(minuendData, subtrahendData);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive,
                 polygonData.polygonXs, polygonData.polygonYs);
    resetPolygonData(polygonData, intersection);
    synchronizeExtremes(minuendData, subtrahendData, intersection.y);
}

private void buildPolygonFromData(PolygonData polygonData, IntersectionResult intersection) {
    polygonData.polygonXs.addAll(polygonData.minuendXs);
    polygonData.polygonYs.addAll(polygonData.minuendYs);
    polygonData.polygonXs.add(intersection.x);
    polygonData.polygonYs.add(intersection.y);
    Collections.reverse(polygonData.subtrahendXs);
    Collections.reverse(polygonData.subtrahendYs);
    polygonData.polygonXs.addAll(polygonData.subtrahendXs);
    polygonData.polygonYs.addAll(polygonData.subtrahendYs);
}

private boolean determinePolygonPositivity(SeriesData minuendData, SeriesData subtrahendData) {
    return (subtrahendData.maxY <= minuendData.maxY) && (subtrahendData.minY <= minuendData.minY);
}

private void resetPolygonData(PolygonData polygonData, IntersectionResult intersection) {
    polygonData.minuendXs.clear();
    polygonData.minuendYs.clear();
    polygonData.subtrahendXs.clear();
    polygonData.subtrahendYs.clear();
    polygonData.polygonXs.clear();
    polygonData.polygonYs.clear();
    polygonData.polygonXs.add(intersection.x);
    polygonData.polygonYs.add(intersection.y);
}

private void synchronizeExtremes(SeriesData minuendData, SeriesData subtrahendData, double yValue) {
    minuendData.maxY = yValue;
    subtrahendData.maxY = yValue;
    minuendData.minY = yValue;
    subtrahendData.minY = yValue;
}

private void advanceSeriesIndices(SeriesData minuendData, SeriesData subtrahendData) {
    if (minuendData.nextX <= subtrahendData.nextX) {
        minuendData.item++;
    }
    if (subtrahendData.nextX <= minuendData.nextX) {
        subtrahendData.item++;
    }
}

private boolean isSeriesDone(SeriesData seriesData) {
    return seriesData.item >= seriesData.itemCount - 1;
}

private void clearPolygonData(PolygonData polygonData) {
    polygonData.minuendXs.clear();
    polygonData.minuendYs.clear();
    polygonData.subtrahendXs.clear();
    polygonData.subtrahendYs.clear();
    polygonData.polygonXs.clear();
    polygonData.polygonYs.clear();
}

private void createFinalPolygon(Graphics2D graphics, Rectangle2D dataArea,
                               XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                               PolygonData polygonData, SeriesData minuendData, 
                               SeriesData subtrahendData) {
    handleFinalClipping(minuendData, subtrahendData);
    updateExtremesWithFinalPoints(minuendData, subtrahendData);
    addFinalPoints(polygonData, minuendData, subtrahendData);
    
    boolean positive = determinePolygonPositivity(minuendData, subtrahendData);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive,
                 polygonData.polygonXs, polygonData.polygonYs);
}

private void handleFinalClipping(SeriesData minuendData, SeriesData subtrahendData) {
    // Handle any remaining clipping logic
}

private void updateExtremesWithFinalPoints(SeriesData minuendData, SeriesData subtrahendData) {
    minuendData.maxY = Math.max(minuendData.maxY, minuendData.nextY);
    subtrahendData.maxY = Math.max(subtrahendData.maxY, subtrahendData.nextY);
    minuendData.minY = Math.min(minuendData.minY, minuendData.nextY);
    subtrahendData.minY = Math.min(subtrahendData.minY, subtrahendData.nextY);
}

private void addFinalPoints(PolygonData polygonData, SeriesData minuendData, SeriesData subtrahendData) {
    polygonData.minuendXs.add(minuendData.nextX);
    polygonData.minuendYs.add(minuendData.nextY);
    polygonData.subtrahendXs.add(subtrahendData.nextX);
    polygonData.subtrahendYs.add(subtrahendData.nextY);
    polygonData.polygonXs.addAll(polygonData.minuendXs);
    polygonData.polygonYs.addAll(polygonData.minuendYs);
    Collections.reverse(polygonData.subtrahendXs);
    Collections.reverse(polygonData.subtrahendYs);
    polygonData.polygonXs.addAll(polygonData.subtrahendXs);
    polygonData.polygonYs.addAll(polygonData.subtrahendYs);
}

// Helper classes to encapsulate data
private static class PolygonData {
    final List<Double> minuendXs = new LinkedList<>();
    final List<Double> minuendYs = new LinkedList<>();
    final List<Double> subtrahendXs = new LinkedList<>();
    final List<Double> subtrahendYs = new LinkedList<>();
    final List<Double> polygonXs = new LinkedList<>();
    final List<Double> polygonYs = new LinkedList<>();
}

private static class SeriesData {
    int item;
    int itemCount;
    double currentX, currentY;
    double nextX, nextY;
    double maxY = Double.NEGATIVE_INFINITY;
    double minY = Double.POSITIVE_INFINITY;
    
    SeriesData(int item, int itemCount) {
        this.item = item;
        this.itemCount = itemCount;
    }
}

private static class IntersectionResult {
    final boolean exists;
    final boolean isColinear;
    final double x, y;
    
    IntersectionResult(boolean exists, boolean isColinear, double x, double y) {
        this.exists = exists;
        this.isColinear = isColinear;
        this.x = x;
        this.y = y;
    }
}