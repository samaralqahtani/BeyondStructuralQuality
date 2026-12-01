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

    processIntersectionPoints(polygonData, minuendData, subtrahendData, x_dataset, b_impliedZeroSubtrahend);

    finalizePolygon(polygonData, minuendData, subtrahendData, x_dataset, x_graphics, x_dataArea, 
                   x_plot, x_domainAxis, x_rangeAxis);
}

private SeriesData initializeSubtrahendData(boolean b_impliedZeroSubtrahend, XYDataset x_dataset) {
    SeriesData subtrahendData = new SeriesData(1, x_dataset);
    if (b_impliedZeroSubtrahend) {
        subtrahendData.itemCount = 2;
        subtrahendData.curX = new Double(x_dataset.getXValue(0, 0));
        subtrahendData.nextX = new Double(x_dataset.getXValue(0, x_dataset.getItemCount(0) - 1));
        subtrahendData.curY = new Double(0.0);
        subtrahendData.nextY = new Double(0.0);
        subtrahendData.maxY = 0.0;
        subtrahendData.minY = 0.0;
        subtrahendData.xs.add(subtrahendData.curX);
        subtrahendData.ys.add(subtrahendData.curY);
    } else {
        subtrahendData.itemCount = x_dataset.getItemCount(1);
    }
    return subtrahendData;
}

private void performFastForward(PolygonData polygonData, SeriesData minuendData, 
                               SeriesData subtrahendData, XYDataset x_dataset, 
                               boolean b_impliedZeroSubtrahend) {
    
    boolean b_fastForwardDone = false;
    while (!b_fastForwardDone) {
        updateCurrentPoints(minuendData, subtrahendData, x_dataset, b_impliedZeroSubtrahend);
        
        double l_x1 = minuendData.x1, l_y1 = minuendData.y1;
        double l_x2 = minuendData.x2, l_y2 = minuendData.y2;
        double l_x3 = subtrahendData.x3, l_y3 = subtrahendData.y3;
        double l_x4 = subtrahendData.x4, l_y4 = subtrahendData.y4;

        if (l_x2 <= l_x3) {
            minuendData.item++;
            minuendData.fastForward = true;
            continue;
        }

        if (l_x4 <= l_x1) {
            subtrahendData.item++;
            subtrahendData.fastForward = true;
            continue;
        }

        handleInitialClipping(polygonData, minuendData, subtrahendData, l_x1, l_x2, l_x3, l_x4, 
                             l_y1, l_y2, l_y3, l_y4);

        minuendData.maxY = minuendData.curY.doubleValue();
        minuendData.minY = minuendData.curY.doubleValue();
        subtrahendData.maxY = subtrahendData.curY.doubleValue();
        subtrahendData.minY = subtrahendData.curY.doubleValue();

        b_fastForwardDone = true;
    }
}

private void updateCurrentPoints(SeriesData minuendData, SeriesData subtrahendData, 
                                XYDataset x_dataset, boolean b_impliedZeroSubtrahend) {
    minuendData.x1 = x_dataset.getXValue(0, minuendData.item);
    minuendData.y1 = x_dataset.getYValue(0, minuendData.item);
    minuendData.x2 = x_dataset.getXValue(0, minuendData.item + 1);
    minuendData.y2 = x_dataset.getYValue(0, minuendData.item + 1);

    minuendData.curX = new Double(minuendData.x1);
    minuendData.curY = new Double(minuendData.y1);
    minuendData.nextX = new Double(minuendData.x2);
    minuendData.nextY = new Double(minuendData.y2);

    if (b_impliedZeroSubtrahend) {
        subtrahendData.x3 = subtrahendData.curX.doubleValue();
        subtrahendData.y3 = subtrahendData.curY.doubleValue();
        subtrahendData.x4 = subtrahendData.nextX.doubleValue();
        subtrahendData.y4 = subtrahendData.nextY.doubleValue();
    } else {
        subtrahendData.x3 = x_dataset.getXValue(1, subtrahendData.item);
        subtrahendData.y3 = x_dataset.getYValue(1, subtrahendData.item);
        subtrahendData.x4 = x_dataset.getXValue(1, subtrahendData.item + 1);
        subtrahendData.y4 = x_dataset.getYValue(1, subtrahendData.item + 1);

        subtrahendData.curX = new Double(subtrahendData.x3);
        subtrahendData.curY = new Double(subtrahendData.y3);
        subtrahendData.nextX = new Double(subtrahendData.x4);
        subtrahendData.nextY = new Double(subtrahendData.y4);
    }
}

private void handleInitialClipping(PolygonData polygonData, SeriesData minuendData, 
                                  SeriesData subtrahendData, double l_x1, double l_x2, 
                                  double l_x3, double l_x4, double l_y1, double l_y2, 
                                  double l_y3, double l_y4) {
    
    if ((l_x3 < l_x1) && (l_x1 < l_x4)) {
        double l_slope = (l_y4 - l_y3) / (l_x4 - l_x3);
        subtrahendData.curX = minuendData.curX;
        subtrahendData.curY = new Double((l_slope * l_x1) + (l_y3 - (l_slope * l_x3)));
        subtrahendData.xs.add(subtrahendData.curX);
        subtrahendData.ys.add(subtrahendData.curY);
    }

    if ((l_x1 < l_x3) && (l_x3 < l_x2)) {
        double l_slope = (l_y2 - l_y1) / (l_x2 - l_x1);
        minuendData.curX = subtrahendData.curX;
        minuendData.curY = new Double((l_slope * l_x3) + (l_y1 - (l_slope * l_x1)));
        minuendData.xs.add(minuendData.curX);
        minuendData.ys.add(minuendData.curY);
    }
}

private void processIntersectionPoints(PolygonData polygonData, SeriesData minuendData, 
                                      SeriesData subtrahendData, XYDataset x_dataset, 
                                      boolean b_impliedZeroSubtrahend) {
    
    while (!minuendData.done && !subtrahendData.done) {
        updateSeriesPoints(minuendData, subtrahendData, x_dataset, b_impliedZeroSubtrahend);
        
        minuendData.fastForward = false;
        subtrahendData.fastForward = false;

        IntersectionResult intersectionResult = computeIntersection(minuendData, subtrahendData);

        if (intersectionResult.intersect) {
            createAndRenderPolygon(polygonData, minuendData, subtrahendData, intersectionResult, 
                                  x_dataset);
        }

        advanceSeriesItems(minuendData, subtrahendData);
        updateSeriesCompletionStatus(minuendData, subtrahendData);
    }
}

private void updateSeriesPoints(SeriesData minuendData, SeriesData subtrahendData, 
                               XYDataset x_dataset, boolean b_impliedZeroSubtrahend) {
    
    if (!minuendData.done && !minuendData.fastForward && minuendData.advanced) {
        minuendData.x1 = x_dataset.getXValue(0, minuendData.item);
        minuendData.y1 = x_dataset.getYValue(0, minuendData.item);
        minuendData.curX = new Double(minuendData.x1);
        minuendData.curY = new Double(minuendData.y1);

        if (!minuendData.atIntersect) {
            minuendData.xs.add(minuendData.curX);
            minuendData.ys.add(minuendData.curY);
        }

        minuendData.maxY = Math.max(minuendData.maxY, minuendData.y1);
        minuendData.minY = Math.min(minuendData.minY, minuendData.y1);

        minuendData.x2 = x_dataset.getXValue(0, minuendData.item + 1);
        minuendData.y2 = x_dataset.getYValue(0, minuendData.item + 1);
        minuendData.nextX = new Double(minuendData.x2);
        minuendData.nextY = new Double(minuendData.y2);
    }

    if (!b_impliedZeroSubtrahend && !subtrahendData.done && !subtrahendData.fastForward 
        && subtrahendData.advanced) {
        subtrahendData.x3 = x_dataset.getXValue(1, subtrahendData.item);
        subtrahendData.y3 = x_dataset.getYValue(1, subtrahendData.item);
        subtrahendData.curX = new Double(subtrahendData.x3);
        subtrahendData.curY = new Double(subtrahendData.y3);

        if (!subtrahendData.atIntersect) {
            subtrahendData.xs.add(subtrahendData.curX);
            subtrahendData.ys.add(subtrahendData.curY);
        }

        subtrahendData.maxY = Math.max(subtrahendData.maxY, subtrahendData.y3);
        subtrahendData.minY = Math.min(subtrahendData.minY, subtrahendData.y3);

        subtrahendData.x4 = x_dataset.getXValue(1, subtrahendData.item + 1);
        subtrahendData.y4 = x_dataset.getYValue(1, subtrahendData.item + 1);
        subtrahendData.nextX = new Double(subtrahendData.x4);
        subtrahendData.nextY = new Double(subtrahendData.y4);
    }
}

private IntersectionResult computeIntersection(SeriesData minuendData, SeriesData subtrahendData) {
    IntersectionResult result = new IntersectionResult();
    
    double l_x1 = minuendData.x1, l_y1 = minuendData.y1;
    double l_x2 = minuendData.x2, l_y2 = minuendData.y2;
    double l_x3 = subtrahendData.x3, l_y3 = subtrahendData.y3;
    double l_x4 = subtrahendData.x4, l_y4 = subtrahendData.y4;

    minuendData.atIntersect = false;
    subtrahendData.atIntersect = false;

    if ((l_x2 == l_x4) && (l_y2 == l_y4)) {
        if ((l_x1 == l_x3) && (l_y1 == l_y3)) {
            result.colinear = true;
        } else {
            result.intersectX = new Double(l_x2);
            result.intersectY = new Double(l_y2);
            result.intersect = true;
            minuendData.atIntersect = true;
            subtrahendData.atIntersect = true;
        }
    } else {
        double l_denominator = ((l_y4 - l_y3) * (l_x2 - l_x1)) - ((l_x4 - l_x3) * (l_y2 - l_y1));
        double l_deltaY = l_y1 - l_y3;
        double l_deltaX = l_x1 - l_x3;
        double l_numeratorA = ((l_x4 - l_x3) * l_deltaY) - ((l_y4 - l_y3) * l_deltaX);
        double l_numeratorB = ((l_x2 - l_x1) * l_deltaY) - ((l_y2 - l_y1) * l_deltaX);

        if ((0 == l_numeratorA) && (0 == l_numeratorB) && (0 == l_denominator)) {
            result.colinear = true;
        } else {
            if (result.colinear) {
                result.colinear = false;
            }

            double l_slopeA = l_numeratorA / l_denominator;
            double l_slopeB = l_numeratorB / l_denominator;

            if ((0 < l_slopeA) && (l_slopeA <= 1) && (0 < l_slopeB) && (l_slopeB <= 1)) {
                double l_xi = l_x1 + (l_slopeA * (l_x2 - l_x1));
                double l_yi = l_y1 + (l_slopeA * (l_y2 - l_y1));

                result.intersectX = new Double(l_xi);
                result.intersectY = new Double(l_yi);
                result.intersect = true;
                minuendData.atIntersect = ((l_xi == l_x2) && (l_yi == l_y2));
                subtrahendData.atIntersect = ((l_xi == l_x4) && (l_yi == l_y4));
                
                minuendData.curX = result.intersectX;
                minuendData.curY = result.intersectY;
                subtrahendData.curX = result.intersectX;
                subtrahendData.curY = result.intersectY;
            }
        }
    }
    
    return result;
}

private void createAndRenderPolygon(PolygonData polygonData, SeriesData minuendData, 
                                   SeriesData subtrahendData, IntersectionResult intersectionResult, 
                                   XYDataset x_dataset) {
    
    polygonData.xs.addAll(minuendData.xs);
    polygonData.ys.addAll(minuendData.ys);

    polygonData.xs.add(intersectionResult.intersectX);
    polygonData.ys.add(intersectionResult.intersectY);

    Collections.reverse(subtrahendData.xs);
    Collections.reverse(subtrahendData.ys);
    polygonData.xs.addAll(subtrahendData.xs);
    polygonData.ys.addAll(subtrahendData.ys);

    boolean b_positive = (subtrahendData.maxY <= minuendData.maxY) 
                        && (subtrahendData.minY <= minuendData.minY);
    
    createPolygon(polygonData.graphics, polygonData.dataArea, polygonData.plot, 
                 polygonData.domainAxis, polygonData.rangeAxis, b_positive, 
                 polygonData.xs, polygonData.ys);

    minuendData.xs.clear();
    minuendData.ys.clear();
    subtrahendData.xs.clear();
    subtrahendData.ys.clear();
    polygonData.xs.clear();
    polygonData.ys.clear();

    double l_y = intersectionResult.intersectY.doubleValue();
    minuendData.maxY = l_y;
    subtrahendData.maxY = l_y;
    minuendData.minY = l_y;
    subtrahendData.minY = l_y;

    polygonData.xs.add(intersectionResult.intersectX);
    polygonData.ys.add(intersectionResult.intersectY);
}

private void advanceSeriesItems(SeriesData minuendData, SeriesData subtrahendData) {
    double l_x2 = minuendData.x2;
    double l_x4 = subtrahendData.x4;

    if (l_x2 <= l_x4) {
        minuendData.item++;
        minuendData.advanced = true;
    } else {
        minuendData.advanced = false;
    }

    if (l_x4 <= l_x2) {
        subtrahendData.item++;
        subtrahendData.advanced = true;
    } else {
        subtrahendData.advanced = false;
    }
}

private void updateSeriesCompletionStatus(SeriesData minuendData, SeriesData subtrahendData) {
    minuendData.done = (minuendData.item == (minuendData.itemCount - 1));
    subtrahendData.done = (subtrahendData.item == (subtrahendData.itemCount - 1));
}

private void finalizePolygon(PolygonData polygonData, SeriesData minuendData, 
                            SeriesData subtrahendData, XYDataset x_dataset,
                            Graphics2D x_graphics, Rectangle2D x_dataArea,
                            XYPlot x_plot, ValueAxis x_domainAxis, ValueAxis x_rangeAxis) {
    
    handleFinalClipping(minuendData, subtrahendData, x_dataset);
    
    updateMinMaxValuesForFinalPolygon(minuendData, subtrahendData);
    
    minuendData.xs.add(minuendData.nextX);
    minuendData.ys.add(minuendData.nextY);
    subtrahendData.xs.add(subtrahendData.nextX);
    subtrahendData.ys.add(subtrahendData.nextY);

    polygonData.xs.addAll(minuendData.xs);
    polygonData.ys.addAll(minuendData.ys);

    Collections.reverse(subtrahendData.xs);
    Collections.reverse(subtrahendData.ys);
    polygonData.xs.addAll(subtrahendData.xs);
    polygonData.ys.addAll(subtrahendData.ys);

    boolean b_positive = (subtrahendData.maxY <= minuendData.maxY) 
                        && (subtrahendData.minY <= minuendData.minY);
    
    createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, 
                 b_positive, polygonData.xs, polygonData.ys);
}

private void handleFinalClipping(SeriesData minuendData, SeriesData subtrahendData, 
                                 XYDataset x_dataset) {
    double l_x1 = minuendData.x1, l_x2 = minuendData.x2;
    double l_x3 = subtrahendData.x3, l_x4 = subtrahendData.x4;
    double l_y1 = minuendData.y1, l_y2 = minuendData.y2;
    double l_y3 = subtrahendData.y3, l_y4 = subtrahendData.y4;

    if (minuendData.done && (l_x3 < l_x2) && (l_x2 < l_x4)) {
        double l_slope = (l_y4 - l_y3) / (l_x4 - l_x3);
        subtrahendData.nextX = minuendData.nextX;
        subtrahendData.nextY = new Double((l_slope * l_x2) + (l_y3 - (l_slope * l_x3)));
    }

    if (subtrahendData.done && (l_x1 < l_x4) && (l_x4 < l_x2)) {
        double l_slope = (l_y2 - l_y1) / (l_x2 - l_x1);
        minuendData.nextX = subtrahendData.nextX;
        minuendData.nextY = new Double((l_slope * l_x4) + (l_y1 - (l_slope * l_x1)));
    }
}

private void updateMinMaxValuesForFinalPolygon(SeriesData minuendData, SeriesData subtrahendData) {
    minuendData.maxY = Math.max(minuendData.maxY, minuendData.nextY.doubleValue());
    subtrahendData.maxY = Math.max(subtrahendData.maxY, subtrahendData.nextY.doubleValue());
    minuendData.minY = Math.min(minuendData.minY, minuendData.nextY.doubleValue());
    subtrahendData.minY = Math.min(subtrahendData.minY, subtrahendData.nextY.doubleValue());
}

// Helper classes to encapsulate data
private static class PolygonData {
    LinkedList xs = new LinkedList();
    LinkedList ys = new LinkedList();
    Graphics2D graphics;
    Rectangle2D dataArea;
    XYPlot plot;
    ValueAxis domainAxis;
    ValueAxis rangeAxis;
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
    LinkedList xs = new LinkedList();
    LinkedList ys = new LinkedList();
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
    boolean colinear = false;
}