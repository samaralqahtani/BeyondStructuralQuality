protected void drawItemPass0(Graphics2D x_graphics,
                             Rectangle2D x_dataArea,
                             PlotRenderingInfo x_info,
                             XYPlot x_plot,
                             ValueAxis x_domainAxis,
                             ValueAxis x_rangeAxis,
                             XYDataset x_dataset,
                             int x_series,
                             int x_item,
                             CrosshairState x_crosshairState) {

    if (!((0 == x_series) && (0 == x_item))) {
        return;
    }

    boolean b_impliedZeroSubtrahend = (1 == x_dataset.getSeriesCount());

    // check if either series is a degenerate case (i.e. less than 2 points)
    if (isEitherSeriesDegenerate(x_dataset, b_impliedZeroSubtrahend)) {
        return;
    }

    // check if series are disjoint (i.e. domain-spans do not overlap)
    if (!b_impliedZeroSubtrahend && areSeriesDisjoint(x_dataset)) {
        return;
    }

    PolygonData polygonData = new PolygonData();
    SeriesData minuendData = new SeriesData(0, x_dataset);
    SeriesData subtrahendData = initializeSubtrahendData(b_impliedZeroSubtrahend, x_dataset);

    performFastForward(polygonData, minuendData, subtrahendData, x_dataset, b_impliedZeroSubtrahend);

    processIntersectionAlgorithm(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                               polygonData, minuendData, subtrahendData, x_dataset, b_impliedZeroSubtrahend);

    handleFinalPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                      polygonData, minuendData, subtrahendData, x_dataset);
}

private SeriesData initializeSubtrahendData(boolean b_impliedZeroSubtrahend, XYDataset x_dataset) {
    SeriesData subtrahendData = new SeriesData(1, x_dataset);
    if (b_impliedZeroSubtrahend) {
        subtrahendData.itemCount = 2;
        subtrahendData.curX = new Double(x_dataset.getXValue(0, 0));
        subtrahendData.nextX = new Double(x_dataset.getXValue(0, 
                (x_dataset.getItemCount(0) - 1)));
        subtrahendData.curY = new Double(0.0);
        subtrahendData.nextY = new Double(0.0);
        subtrahendData.maxY = 0.0;
        subtrahendData.minY = 0.0;
    }
    return subtrahendData;
}

private void performFastForward(PolygonData polygonData, SeriesData minuendData, 
                               SeriesData subtrahendData, XYDataset x_dataset, 
                               boolean b_impliedZeroSubtrahend) {
    
    boolean b_fastForwardDone = false;
    while (!b_fastForwardDone) {
        updateSeriesCoordinates(minuendData, x_dataset, 0);
        
        if (b_impliedZeroSubtrahend) {
            updateImpliedZeroSubtrahend(subtrahendData);
        } else {
            updateSeriesCoordinates(subtrahendData, x_dataset, 1);
        }

        if (minuendData.nextX.doubleValue() <= subtrahendData.curX.doubleValue()) {
            minuendData.item++;
            minuendData.fastForward = true;
            continue;
        }

        if (subtrahendData.nextX.doubleValue() <= minuendData.curX.doubleValue()) {
            subtrahendData.item++;
            subtrahendData.fastForward = true;
            continue;
        }

        handleInitialClipping(polygonData, minuendData, subtrahendData, 
                             x_dataset, b_impliedZeroSubtrahend);

        minuendData.maxY = minuendData.curY.doubleValue();
        minuendData.minY = minuendData.curY.doubleValue();
        subtrahendData.maxY = subtrahendData.curY.doubleValue();
        subtrahendData.minY = subtrahendData.curY.doubleValue();

        b_fastForwardDone = true;
    }
}

private void updateSeriesCoordinates(SeriesData seriesData, XYDataset dataset, int seriesIndex) {
    seriesData.x1 = dataset.getXValue(seriesIndex, seriesData.item);
    seriesData.y1 = dataset.getYValue(seriesIndex, seriesData.item);
    seriesData.x2 = dataset.getXValue(seriesIndex, seriesData.item + 1);
    seriesData.y2 = dataset.getYValue(seriesIndex, seriesData.item + 1);
    
    seriesData.curX = new Double(seriesData.x1);
    seriesData.curY = new Double(seriesData.y1);
    seriesData.nextX = new Double(seriesData.x2);
    seriesData.nextY = new Double(seriesData.y2);
}

private void updateImpliedZeroSubtrahend(SeriesData subtrahendData) {
    subtrahendData.x3 = subtrahendData.curX.doubleValue();
    subtrahendData.y3 = subtrahendData.curY.doubleValue();
    subtrahendData.x4 = subtrahendData.nextX.doubleValue();
    subtrahendData.y4 = subtrahendData.nextY.doubleValue();
}

private void handleInitialClipping(PolygonData polygonData, SeriesData minuendData,
                                  SeriesData subtrahendData, XYDataset x_dataset,
                                  boolean b_impliedZeroSubtrahend) {
    
    if ((subtrahendData.curX.doubleValue() < minuendData.curX.doubleValue()) && 
        (minuendData.curX.doubleValue() < subtrahendData.nextX.doubleValue())) {
        
        double slope = (subtrahendData.y4 - subtrahendData.y3) / 
                      (subtrahendData.x4 - subtrahendData.x3);
        subtrahendData.curX = minuendData.curX;
        subtrahendData.curY = new Double((slope * minuendData.x1) +
                (subtrahendData.y3 - (slope * subtrahendData.x3)));
        
        polygonData.subtrahendXs.add(subtrahendData.curX);
        polygonData.subtrahendYs.add(subtrahendData.curY);
    }

    if ((minuendData.curX.doubleValue() < subtrahendData.curX.doubleValue()) && 
        (subtrahendData.curX.doubleValue() < minuendData.nextX.doubleValue())) {
        
        double slope = (minuendData.y2 - minuendData.y1) / (minuendData.x2 - minuendData.x1);
        minuendData.curX = subtrahendData.curX;
        minuendData.curY = new Double((slope * subtrahendData.x3) +
                (minuendData.y1 - (slope * minuendData.x1)));
        
        polygonData.minuendXs.add(minuendData.curX);
        polygonData.minuendYs.add(minuendData.curY);
    }
}

private void processIntersectionAlgorithm(Graphics2D x_graphics, Rectangle2D x_dataArea,
                                         PlotRenderingInfo x_info, XYPlot x_plot,
                                         ValueAxis x_domainAxis, ValueAxis x_rangeAxis,
                                         PolygonData polygonData, SeriesData minuendData,
                                         SeriesData subtrahendData, XYDataset x_dataset,
                                         boolean b_impliedZeroSubtrahend) {
    
    while (!minuendData.done && !subtrahendData.done) {
        updateCurrentPointsIfNeeded(minuendData, subtrahendData, x_dataset, b_impliedZeroSubtrahend);
        
        minuendData.fastForward = false;
        subtrahendData.fastForward = false;

        IntersectionResult intersectionResult = checkForIntersection(minuendData, subtrahendData);
        
        if (intersectionResult.intersect) {
            handleIntersection(polygonData, minuendData, subtrahendData, intersectionResult);
        }

        advanceSeries(minuendData, subtrahendData);
        updateCompletionStatus(minuendData, subtrahendData, x_dataset);
    }
}

private void updateCurrentPointsIfNeeded(SeriesData minuendData, SeriesData subtrahendData,
                                        XYDataset x_dataset, boolean b_impliedZeroSubtrahend) {
    
    if (!minuendData.done && !minuendData.fastForward && minuendData.advanced) {
        updateCurrentPoint(minuendData, x_dataset, 0, polygonData.minuendXs, polygonData.minuendYs);
    }

    if (!b_impliedZeroSubtrahend && !subtrahendData.done 
            && !subtrahendData.fastForward && subtrahendData.advanced) {
        updateCurrentPoint(subtrahendData, x_dataset, 1, polygonData.subtrahendXs, polygonData.subtrahendYs);
    }
}

private void updateCurrentPoint(SeriesData seriesData, XYDataset dataset, int seriesIndex,
                               LinkedList xsList, LinkedList ysList) {
    
    double xVal = dataset.getXValue(seriesIndex, seriesData.item);
    double yVal = dataset.getYValue(seriesIndex, seriesData.item);
    
    seriesData.curX = new Double(xVal);
    seriesData.curY = new Double(yVal);

    if (!seriesData.atIntersect) {
        xsList.add(seriesData.curX);
        ysList.add(seriesData.curY);
    }

    seriesData.maxY = Math.max(seriesData.maxY, yVal);
    seriesData.minY = Math.min(seriesData.minY, yVal);
    
    seriesData.nextX = new Double(dataset.getXValue(seriesIndex, seriesData.item + 1));
    seriesData.nextY = new Double(dataset.getYValue(seriesIndex, seriesData.item + 1));
}

private IntersectionResult checkForIntersection(SeriesData minuendData, SeriesData subtrahendData) {
    IntersectionResult result = new IntersectionResult();
    
    if ((minuendData.x2 == subtrahendData.x4) && (minuendData.y2 == subtrahendData.y4)) {
        handleEndPointIntersection(minuendData, subtrahendData, result);
    } else {
        computeGeneralIntersection(minuendData, subtrahendData, result);
    }
    
    return result;
}

private void handleEndPointIntersection(SeriesData minuendData, SeriesData subtrahendData,
                                       IntersectionResult result) {
    if ((minuendData.x1 == subtrahendData.x3) && (minuendData.y1 == subtrahendData.y3)) {
        result.colinear = true;
    } else {
        result.intersectX = new Double(minuendData.x2);
        result.intersectY = new Double(minuendData.y2);
        result.intersect = true;
        result.minuendAtIntersect = true;
        result.subtrahendAtIntersect = true;
    }
}

private void computeGeneralIntersection(SeriesData minuendData, SeriesData subtrahendData,
                                       IntersectionResult result) {
    
    double denominator = ((subtrahendData.y4 - subtrahendData.y3) * (minuendData.x2 - minuendData.x1))
                       - ((subtrahendData.x4 - subtrahendData.x3) * (minuendData.y2 - minuendData.y1));

    double deltaY = minuendData.y1 - subtrahendData.y3;
    double deltaX = minuendData.x1 - subtrahendData.x3;

    double numeratorA = ((subtrahendData.x4 - subtrahendData.x3) * deltaY)
                       - ((subtrahendData.y4 - subtrahendData.y3) * deltaX);
    double numeratorB = ((minuendData.x2 - minuendData.x1) * deltaY)
                       - ((minuendData.y2 - minuendData.y1) * deltaX);

    if ((0 == numeratorA) && (0 == numeratorB) && (0 == denominator)) {
        result.colinear = true;
    } else {
        handleNonColinearCase(minuendData, subtrahendData, result, numeratorA, numeratorB, denominator);
    }
}

private void handleNonColinearCase(SeriesData minuendData, SeriesData subtrahendData,
                                  IntersectionResult result, double numeratorA,
                                  double numeratorB, double denominator) {
    
    if (result.colinear) {
        clearPolygonData();
        result.colinear = false;
        addStartingPointToPolygon(minuendData, subtrahendData, result);
    }

    double slopeA = numeratorA / denominator;
    double slopeB = numeratorB / denominator;

    if ((0 < slopeA) && (slopeA <= 1) && (0 < slopeB) && (slopeB <= 1)) {
        computeIntersectionPoint(minuendData, subtrahendData, result, slopeA);
    }
}

private void computeIntersectionPoint(SeriesData minuendData, SeriesData subtrahendData,
                                     IntersectionResult result, double slopeA) {
    
    double xi = minuendData.x1 + (slopeA * (minuendData.x2 - minuendData.x1));
    double yi = minuendData.y1 + (slopeA * (minuendData.y2 - minuendData.y1));

    result.intersectX = new Double(xi);
    result.intersectY = new Double(yi);
    result.intersect = true;
    result.minuendAtIntersect = ((xi == minuendData.x2) && (yi == minuendData.y2));
    result.subtrahendAtIntersect = ((xi == subtrahendData.x4) && (yi == subtrahendData.y4));

    minuendData.curX = result.intersectX;
    minuendData.curY = result.intersectY;
    subtrahendData.curX = result.intersectX;
    subtrahendData.curY = result.intersectY;
}

private void handleIntersection(PolygonData polygonData, SeriesData minuendData,
                              SeriesData subtrahendData, IntersectionResult result) {
    
    polygonData.polygonXs.addAll(polygonData.minuendXs);
    polygonData.polygonYs.addAll(polygonData.minuendYs);

    polygonData.polygonXs.add(result.intersectX);
    polygonData.polygonYs.add(result.intersectY);

    Collections.reverse(polygonData.subtrahendXs);
    Collections.reverse(polygonData.subtrahendYs);
    polygonData.polygonXs.addAll(polygonData.subtrahendXs);
    polygonData.polygonYs.addAll(polygonData.subtrahendYs);

    boolean b_positive = (subtrahendData.maxY <= minuendData.maxY)
                        && (subtrahendData.minY <= minuendData.minY);
    
    createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis,
                  x_rangeAxis, b_positive, polygonData.polygonXs, polygonData.polygonYs);

    clearPolygonLists(polygonData);

    double y = result.intersectY.doubleValue();
    minuendData.maxY = y;
    subtrahendData.maxY = y;
    minuendData.minY = y;
    subtrahendData.minY = y;

    polygonData.polygonXs.add(result.intersectX);
    polygonData.polygonYs.add(result.intersectY);
}

private void advanceSeries(SeriesData minuendData, SeriesData subtrahendData) {
    if (minuendData.x2 <= subtrahendData.x4) {
        minuendData.item++;
        minuendData.advanced = true;
    } else {
        minuendData.advanced = false;
    }

    if (subtrahendData.x4 <= minuendData.x2) {
        subtrahendData.item++;
        subtrahendData.advanced = true;
    } else {
        subtrahendData.advanced = false;
    }
}

private void updateCompletionStatus(SeriesData minuendData, SeriesData subtrahendData,
                                   XYDataset x_dataset) {
    minuendData.done = (minuendData.item == (x_dataset.getItemCount(0) - 1));
    subtrahendData.done = (subtrahendData.item == (subtrahendData.itemCount - 1));
}

private void handleFinalPolygon(Graphics2D x_graphics, Rectangle2D x_dataArea,
                               PlotRenderingInfo x_info, XYPlot x_plot,
                               ValueAxis x_domainAxis, ValueAxis x_rangeAxis,
                               PolygonData polygonData, SeriesData minuendData,
                               SeriesData subtrahendData, XYDataset x_dataset) {
    
    handleFinalClipping(minuendData, subtrahendData, x_dataset);
    updateMinMaxValues(minuendData, subtrahendData);
    addFinalPoints(polygonData, minuendData, subtrahendData);
    createFinalPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                      polygonData, minuendData, subtrahendData);
}

private void handleFinalClipping(SeriesData minuendData, SeriesData subtrahendData,
                                XYDataset x_dataset) {
    
    if (minuendData.done && (subtrahendData.curX.doubleValue() < minuendData.x2) 
            && (minuendData.x2 < subtrahendData.nextX.doubleValue())) {
        
        double slope = (subtrahendData.y4 - subtrahendData.y3) / (subtrahendData.x4 - subtrahendData.x3);
        subtrahendData.nextX = minuendData.nextX;
        subtrahendData.nextY = new Double((slope * minuendData.x2)
                + (subtrahendData.y3 - (slope * subtrahendData.x3)));
    }

    if (subtrahendData.done && (minuendData.curX.doubleValue() < subtrahendData.x4) 
            && (subtrahendData.x4 < minuendData.nextX.doubleValue())) {
        
        double slope = (minuendData.y2 - minuendData.y1) / (minuendData.x2 - minuendData.x1);
        minuendData.nextX = subtrahendData.nextX;
        minuendData.nextY = new Double((slope * subtrahendData.x4)
                + (minuendData.y1 - (slope * minuendData.x1)));
    }
}

private void updateMinMaxValues(SeriesData minuendData, SeriesData subtrahendData) {
    minuendData.maxY = Math.max(minuendData.maxY, minuendData.nextY.doubleValue());
    subtrahendData.maxY = Math.max(subtrahendData.maxY, subtrahendData.nextY.doubleValue());
    minuendData.minY = Math.min(minuendData.minY, minuendData.nextY.doubleValue());
    subtrahendData.minY = Math.min(subtrahendData.minY, subtrahendData.nextY.doubleValue());
}

private void addFinalPoints(PolygonData polygonData, SeriesData minuendData,
                           SeriesData subtrahendData) {
    polygonData.minuendXs.add(minuendData.nextX);
    polygonData.minuendYs.add(minuendData.nextY);
    polygonData.subtrahendXs.add(subtrahendData.nextX);
    polygonData.subtrahendYs.add(subtrahendData.nextY);
}

private void createFinalPolygon(Graphics2D x_graphics, Rectangle2D x_dataArea,
                               XYPlot x_plot, ValueAxis x_domainAxis,
                               ValueAxis x_rangeAxis, PolygonData polygonData,
                               SeriesData minuendData, SeriesData subtrahendData) {
    
    polygonData.polygonXs.addAll(polygonData.minuendXs);
    polygonData.polygonYs.addAll(polygonData.minuendYs);

    Collections.reverse(polygonData.subtrahendXs);
    Collections.reverse(polygonData.subtrahendYs);
    polygonData.polygonXs.addAll(polygonData.subtrahendXs);
    polygonData.polygonYs.addAll(polygonData.subtrahendYs);

    boolean b_positive = (subtrahendData.maxY <= minuendData.maxY)
                         && (subtrahendData.minY <= minuendData.minY);
                         
    createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis,
                  x_rangeAxis, b_positive, polygonData.polygonXs, polygonData.polygonYs);
}

// Helper classes to encapsulate data
private static class PolygonData {
    LinkedList minuendXs = new LinkedList();
    LinkedList minuendYs = new LinkedList();
    LinkedList subtrahendXs = new LinkedList();
    LinkedList subtrahendYs = new LinkedList();
    LinkedList polygonXs = new LinkedList();
    LinkedList polygonYs = new LinkedList();
}

private static class SeriesData {
    int item = 0;
    int itemCount;
    Double curX = null;
    Double nextX = null;
    Double curY = null;
    Double nextY = null;
    double maxY = Double.NEGATIVE_INFINITY;
    double minY = Double.POSITIVE_INFINITY;
    
    // State flags
    boolean done = false;
    boolean advanced = true;
    boolean atIntersect = false;
    boolean fastForward = false;
    
    // Coordinate pairs
    double x1 = 0.0, y1 = 0.0;
    double x2 = 0.0, y2 = 0.0;
    double x3 = 0.0, y3 = 0.0;
    double x4 = 0.0, y4 = 0.0;
    
    SeriesData(int seriesIndex, XYDataset dataset) {
        this.itemCount = dataset.getItemCount(seriesIndex);
    }
}

private static class IntersectionResult {
    Double intersectX = null;
    Double intersectY = null;
    boolean intersect = false;
    boolean minuendAtIntersect = false;
    boolean subtrahendAtIntersect = false;
    boolean colinear = false;
}