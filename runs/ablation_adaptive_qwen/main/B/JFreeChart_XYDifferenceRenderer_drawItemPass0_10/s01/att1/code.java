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

    // Check for degenerate cases
    if (isEitherSeriesDegenerate(x_dataset, b_impliedZeroSubtrahend) ||
        (!b_impliedZeroSubtrahend && areSeriesDisjoint(x_dataset))) {
        return;
    }

    // Initialize data structures
    PolygonData polygonData = initializePolygonData();
    
    // Initialize series state
    SeriesState minuendState = initializeMinuendState(x_dataset);
    SeriesState subtrahendState = initializeSubtrahendState(x_dataset, b_impliedZeroSubtrahend);
    
    // Fast forward through leading tails
    fastForwardLeadingTails(x_dataset, polygonData, minuendState, subtrahendState, b_impliedZeroSubtrahend);
    
    // Main algorithm loop
    processMainAlgorithm(x_dataset, x_graphics, x_dataArea, x_plot, x_domainAxis, 
                         x_rangeAxis, polygonData, minuendState, subtrahendState, 
                         b_impliedZeroSubtrahend);
    
    // Handle final polygon
    handleFinalPolygon(x_dataset, x_graphics, x_dataArea, x_plot, x_domainAxis, 
                       x_rangeAxis, polygonData, minuendState, subtrahendState);
}

private PolygonData initializePolygonData() {
    return new PolygonData();
}

private SeriesState initializeMinuendState(XYDataset dataset) {
    SeriesState state = new SeriesState();
    state.itemCount = dataset.getItemCount(0);
    state.maxY = Double.NEGATIVE_INFINITY;
    state.minY = Double.POSITIVE_INFINITY;
    return state;
}

private SeriesState initializeSubtrahendState(XYDataset dataset, boolean impliedZero) {
    SeriesState state = new SeriesState();
    if (impliedZero) {
        state.itemCount = 2;
        state.curX = new Double(dataset.getXValue(0, 0));
        state.nextX = new Double(dataset.getXValue(0, dataset.getItemCount(0) - 1));
        state.curY = new Double(0.0);
        state.nextY = new Double(0.0);
        state.maxY = 0.0;
        state.minY = 0.0;
    } else {
        state.itemCount = dataset.getItemCount(1);
        state.maxY = Double.NEGATIVE_INFINITY;
        state.minY = Double.POSITIVE_INFINITY;
    }
    return state;
}

private void fastForwardLeadingTails(XYDataset dataset, PolygonData polygonData,
                                   SeriesState minuend, SeriesState subtrahend, 
                                   boolean impliedZero) {
    boolean fastForwardDone = false;
    
    while (!fastForwardDone) {
        // Get coordinates
        double x1 = dataset.getXValue(0, minuend.item);
        double y1 = dataset.getYValue(0, minuend.item);
        double x2 = dataset.getXValue(0, minuend.item + 1);
        double y2 = dataset.getYValue(0, minuend.item + 1);
        
        minuend.curX = new Double(x1);
        minuend.curY = new Double(y1);
        minuend.nextX = new Double(x2);
        minuend.nextY = new Double(y2);
        
        double x3, y3, x4, y4;
        if (impliedZero) {
            x3 = subtrahend.curX.doubleValue();
            y3 = subtrahend.curY.doubleValue();
            x4 = subtrahend.nextX.doubleValue();
            y4 = subtrahend.nextY.doubleValue();
        } else {
            x3 = dataset.getXValue(1, subtrahend.item);
            y3 = dataset.getYValue(1, subtrahend.item);
            x4 = dataset.getXValue(1, subtrahend.item + 1);
            y4 = dataset.getYValue(1, subtrahend.item + 1);
            
            subtrahend.curX = new Double(x3);
            subtrahend.curY = new Double(y3);
            subtrahend.nextX = new Double(x4);
            subtrahend.nextY = new Double(y4);
        }
        
        if (x2 <= x3) {
            minuend.item++;
            continue;
        }
        
        if (x4 <= x1) {
            subtrahend.item++;
            continue;
        }
        
        // Handle projections
        handleProjections(dataset, polygonData, minuend, subtrahend, 
                         x1, x2, x3, x4, y1, y2, y3, y4, impliedZero);
        
        minuend.maxY = minuend.curY.doubleValue();
        minuend.minY = minuend.curY.doubleValue();
        subtrahend.maxY = subtrahend.curY.doubleValue();
        subtrahend.minY = subtrahend.curY.doubleValue();
        
        fastForwardDone = true;
    }
}

private void handleProjections(XYDataset dataset, PolygonData polygonData,
                              SeriesState minuend, SeriesState subtrahend,
                              double x1, double x2, double x3, double x4,
                              double y1, double y2, double y3, double y4,
                              boolean impliedZero) {
    // Project onto subtrahend
    if ((x3 < x1) && (x1 < x4)) {
        double slope = (y4 - y3) / (x4 - x3);
        subtrahend.curX = minuend.curX;
        subtrahend.curY = new Double((slope * x1) + (y3 - (slope * x3)));
        subtrahend.xs.add(subtrahend.curX);
        subtrahend.ys.add(subtrahend.curY);
    }
    
    // Project onto minuend
    if ((x1 < x3) && (x3 < x2)) {
        double slope = (y2 - y1) / (x2 - x1);
        minuend.curX = subtrahend.curX;
        minuend.curY = new Double((slope * x3) + (y1 - (slope * x1)));
        minuend.xs.add(minuend.curX);
        minuend.ys.add(minuend.curY);
    }
}

private void processMainAlgorithm(XYDataset dataset, Graphics2D graphics,
                                 Rectangle2D dataArea, XYPlot plot,
                                 ValueAxis domainAxis, ValueAxis rangeAxis,
                                 PolygonData polygonData, SeriesState minuend,
                                 SeriesState subtrahend, boolean impliedZero) {
    boolean minuendDone = false;
    boolean subtrahendDone = false;
    boolean colinear = false;
    
    while (!minuendDone && !subtrahendDone) {
        // Update minuend
        if (!minuendDone && minuend.advanced) {
            updateSeriesPoint(dataset, minuend, 0, polygonData);
        }
        
        // Update subtrahend
        if (!impliedZero && !subtrahendDone && subtrahend.advanced) {
            updateSeriesPoint(dataset, subtrahend, 1, polygonData);
        }
        
        // Check for intersection
        IntersectionResult intersection = checkIntersection(minuend, subtrahend, colinear);
        colinear = intersection.colinear;
        
        if (intersection.intersect) {
            processIntersection(graphics, dataArea, plot, domainAxis, rangeAxis,
                              polygonData, minuend, subtrahend, intersection);
        }
        
        // Advance series
        advanceSeries(minuend, subtrahend);
        
        minuendDone = (minuend.item == (minuend.itemCount - 1));
        subtrahendDone = (subtrahend.item == (subtrahend.itemCount - 1));
    }
}

private void updateSeriesPoint(XYDataset dataset, SeriesState state, int seriesIndex,
                              PolygonData polygonData) {
    double x = dataset.getXValue(seriesIndex, state.item);
    double y = dataset.getYValue(seriesIndex, state.item);
    state.curX = new Double(x);
    state.curY = new Double(y);
    
    if (!state.atIntersect) {
        state.xs.add(state.curX);
        state.ys.add(state.curY);
    }
    
    state.maxY = Math.max(state.maxY, y);
    state.minY = Math.min(state.minY, y);
    
    double nextX = dataset.getXValue(seriesIndex, state.item + 1);
    double nextY = dataset.getYValue(seriesIndex, state.item + 1);
    state.nextX = new Double(nextX);
    state.nextY = new Double(nextY);
}

private IntersectionResult checkIntersection(SeriesState minuend, SeriesState subtrahend,
                                           boolean colinear) {
    IntersectionResult result = new IntersectionResult();
    double x1 = minuend.curX.doubleValue();
    double y1 = minuend.curY.doubleValue();
    double x2 = minuend.nextX.doubleValue();
    double y2 = minuend.nextY.doubleValue();
    double x3 = subtrahend.curX.doubleValue();
    double y3 = subtrahend.curY.doubleValue();
    double x4 = subtrahend.nextX.doubleValue();
    double y4 = subtrahend.nextY.doubleValue();
    
    // Check for exact match
    if ((x2 == x4) && (y2 == y4)) {
        if ((x1 == x3) && (y1 == y3)) {
            result.colinear = true;
        } else {
            result.intersect = true;
            result.intersectX = new Double(x2);
            result.intersectY = new Double(y2);
            result.minuendAtIntersect = true;
            result.subtrahendAtIntersect = true;
        }
    } else {
        // Compute intersection using cross product method
        double denominator = ((y4 - y3) * (x2 - x1)) - ((x4 - x3) * (y2 - y1));
        double deltaY = y1 - y3;
        double deltaX = x1 - x3;
        double numeratorA = ((x4 - x3) * deltaY) - ((y4 - y3) * deltaX);
        double numeratorB = ((x2 - x1) * deltaY) - ((y2 - y1) * deltaX);
        
        if ((0 == numeratorA) && (0 == numeratorB) && (0 == denominator)) {
            result.colinear = true;
        } else {
            if (colinear) {
                result.clearPreviousPoints = true;
            }
            
            double slopeA = numeratorA / denominator;
            double slopeB = numeratorB / denominator;
            
            if ((0 < slopeA) && (slopeA <= 1) && (0 < slopeB) && (slopeB <= 1)) {
                double xi = x1 + (slopeA * (x2 - x1));
                double yi = y1 + (slopeA * (y2 - y1));
                
                result.intersect = true;
                result.intersectX = new Double(xi);
                result.intersectY = new Double(yi);
                result.minuendAtIntersect = ((xi == x2) && (yi == y2));
                result.subtrahendAtIntersect = ((xi == x4) && (yi == y4));
            }
        }
    }
    
    return result;
}

private void processIntersection(Graphics2D graphics, Rectangle2D dataArea,
                                XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                PolygonData polygonData, SeriesState minuend,
                                SeriesState subtrahend, IntersectionResult intersection) {
    // Add points to polygon
    polygonData.xs.addAll(minuend.xs);
    polygonData.ys.addAll(minuend.ys);
    polygonData.xs.add(intersection.intersectX);
    polygonData.ys.add(intersection.intersectY);
    
    // Add reversed subtrahend points
    Collections.reverse(subtrahend.xs);
    Collections.reverse(subtrahend.ys);
    polygonData.xs.addAll(subtrahend.xs);
    polygonData.ys.addAll(subtrahend.ys);
    
    // Create polygon
    boolean positive = (subtrahend.maxY <= minuend.maxY) && (subtrahend.minY <= minuend.minY);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive,
                  polygonData.xs, polygonData.ys);
    
    // Clear and reset
    polygonData.clear();
    double y = intersection.intersectY.doubleValue();
    minuend.maxY = y;
    subtrahend.maxY = y;
    minuend.minY = y;
    subtrahend.minY = y;
    polygonData.xs.add(intersection.intersectX);
    polygonData.ys.add(intersection.intersectY);
}

private void advanceSeries(SeriesState minuend, SeriesState subtrahend) {
    double x2 = minuend.nextX.doubleValue();
    double x4 = subtrahend.nextX.doubleValue();
    
    if (x2 <= x4) {
        minuend.item++;
        minuend.advanced = true;
    } else {
        minuend.advanced = false;
    }
    
    if (x4 <= x2) {
        subtrahend.item++;
        subtrahend.advanced = true;
    } else {
        subtrahend.advanced = false;
    }
    
    minuend.atIntersect = false;
    subtrahend.atIntersect = false;
}

private void handleFinalPolygon(XYDataset dataset, Graphics2D graphics,
                               Rectangle2D dataArea, XYPlot plot,
                               ValueAxis domainAxis, ValueAxis rangeAxis,
                               PolygonData polygonData, SeriesState minuend,
                               SeriesState subtrahend) {
    // Clip final polygon if needed
    clipFinalPolygon(dataset, minuend, subtrahend);
    
    // Update Y bounds with final points
    minuend.maxY = Math.max(minuend.maxY, minuend.nextY.doubleValue());
    subtrahend.maxY = Math.max(subtrahend.maxY, subtrahend.nextY.doubleValue());
    minuend.minY = Math.min(minuend.minY, minuend.nextY.doubleValue());
    subtrahend.minY = Math.min(subtrahend.minY, subtrahend.nextY.doubleValue());
    
    // Add final points
    minuend.xs.add(minuend.nextX);
    minuend.ys.add(minuend.nextY);
    subtrahend.xs.add(subtrahend.nextX);
    subtrahend.ys.add(subtrahend.nextY);
    
    // Create final polygon
    polygonData.xs.addAll(minuend.xs);
    polygonData.ys.addAll(minuend.ys);
    Collections.reverse(subtrahend.xs);
    Collections.reverse(subtrahend.ys);
    polygonData.xs.addAll(subtrahend.xs);
    polygonData.ys.addAll(subtrahend.ys);
    
    boolean positive = (subtrahend.maxY <= minuend.maxY) && (subtrahend.minY <= minuend.minY);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive,
                  polygonData.xs, polygonData.ys);
}

private void clipFinalPolygon(XYDataset dataset, SeriesState minuend, SeriesState subtrahend) {
    double x1 = minuend.curX.doubleValue();
    double x2 = minuend.nextX.doubleValue();
    double x3 = subtrahend.curX.doubleValue();
    double x4 = subtrahend.nextX.doubleValue();
    double y1 = minuend.curY.doubleValue();
    double y2 = minuend.nextY.doubleValue();
    double y3 = subtrahend.curY.doubleValue();
    double y4 = subtrahend.nextY.doubleValue();
    
    if ((x3 < x2) && (x2 < x4)) {
        double slope = (y4 - y3) / (x4 - x3);
        subtrahend.nextX = minuend.nextX;
        subtrahend.nextY = new Double((slope * x2) + (y3 - (slope * x3)));
    }
    
    if ((x1 < x4) && (x4 < x2)) {
        double slope = (y2 - y1) / (x2 - x1);
        minuend.nextX = subtrahend.nextX;
        minuend.nextY = new Double((slope * x4) + (y1 - (slope * x1)));
    }
}

// Helper classes to encapsulate state
private static class PolygonData {
    LinkedList xs = new LinkedList();
    LinkedList ys = new LinkedList();
    
    void clear() {
        xs.clear();
        ys.clear();
    }
}

private static class SeriesState {
    LinkedList xs = new LinkedList();
    LinkedList ys = new LinkedList();
    int item = 0;
    int itemCount = 0;
    Double curX = null;
    Double curY = null;
    Double nextX = null;
    Double nextY = null;
    double maxY = 0;
    double minY = 0;
    boolean advanced = true;
    boolean atIntersect = false;
}

private static class IntersectionResult {
    boolean intersect = false;
    boolean colinear = false;
    boolean clearPreviousPoints = false;
    boolean minuendAtIntersect = false;
    boolean subtrahendAtIntersect = false;
    Double intersectX = null;
    Double intersectY = null;
}