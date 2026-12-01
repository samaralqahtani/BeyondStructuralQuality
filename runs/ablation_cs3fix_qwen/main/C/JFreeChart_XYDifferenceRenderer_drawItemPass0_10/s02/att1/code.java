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

    // polygon definitions
    LinkedList l_minuendXs    = new LinkedList();
    LinkedList l_minuendYs    = new LinkedList();
    LinkedList l_subtrahendXs = new LinkedList();
    LinkedList l_subtrahendYs = new LinkedList();
    LinkedList l_polygonXs    = new LinkedList();
    LinkedList l_polygonYs    = new LinkedList();

    // state initialization
    SeriesState minuendState = new SeriesState(0, x_dataset);
    SeriesState subtrahendState = new SeriesState(1, x_dataset);
    
    // if a subtrahend is not specified, assume it is zero
    if (b_impliedZeroSubtrahend) {
        initializeImpliedZeroSubtrahend(subtrahendState, x_dataset, minuendState.itemCount);
        l_subtrahendXs.add(subtrahendState.curX);
        l_subtrahendYs.add(subtrahendState.curY);
    } else {
        subtrahendState.itemCount = x_dataset.getItemCount(1);
    }

    // fast-forward through leading tails
    fastForwardInitialPoints(x_dataset, minuendState, subtrahendState, 
                              l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                              b_impliedZeroSubtrahend);

    // update min/max values after fast forward
    minuendState.updateMinMaxFromCurrent();
    subtrahendState.updateMinMaxFromCurrent();

    boolean b_positive;
    boolean b_colinear = false;

    // main algorithm loop
    while (!minuendState.done && !subtrahendState.done) {
        // Update current points if needed
        updateCurrentPoints(x_dataset, minuendState, subtrahendState, 
                           l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                           b_impliedZeroSubtrahend);

        // Reset fast forward flags
        minuendState.fastForward = false;
        subtrahendState.fastForward = false;

        // Check for intersection
        IntersectionResult intersection = checkForIntersection(minuendState, subtrahendState, b_colinear);
        
        if (intersection.intersect) {
            handleIntersection(intersection, minuendState, subtrahendState, 
                             l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                             l_polygonXs, l_polygonYs, x_graphics, x_dataArea, 
                             x_plot, x_domainAxis, x_rangeAxis);
            
            // Clear point vectors
            l_minuendXs.clear();
            l_minuendYs.clear();
            l_subtrahendXs.clear();
            l_subtrahendYs.clear();
            l_polygonXs.clear();
            l_polygonYs.clear();
            
            // Update min/max to intersection point
            double intersectY = intersection.y.doubleValue();
            minuendState.maxY = intersectY;
            subtrahendState.maxY = intersectY;
            minuendState.minY = intersectY;
            subtrahendState.minY = intersectY;
            
            // Add intersection point to new polygon
            l_polygonXs.add(intersection.x);
            l_polygonYs.add(intersection.y);
            
            b_colinear = intersection.colinear;
        }

        // Advance series as needed
        advanceSeries(minuendState, subtrahendState, b_impliedZeroSubtrahend);
    }

    // Handle final polygon clipping
    handleFinalPolygonClipping(x_dataset, minuendState, subtrahendState, 
                              l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                              b_impliedZeroSubtrahend);

    // Consider last points for determining positivity
    updateFinalMinMaxValues(minuendState, subtrahendState);

    // Add last points
    l_minuendXs.add(minuendState.nextX);
    l_minuendYs.add(minuendState.nextY);
    l_subtrahendXs.add(subtrahendState.nextX);
    l_subtrahendYs.add(subtrahendState.nextY);

    // Create final polygon
    createFinalPolygon(l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                      l_polygonXs, l_polygonYs, minuendState, subtrahendState,
                      x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis);
}

// Helper classes and methods
private static class SeriesState {
    int item = 0;
    int itemCount = 0;
    Double curX = null;
    Double curY = null;
    Double nextX = null;
    Double nextY = null;
    double maxY = Double.NEGATIVE_INFINITY;
    double minY = Double.POSITIVE_INFINITY;
    boolean done = false;
    boolean advanced = true;
    boolean atIntersect = false;
    boolean fastForward = false;
    int seriesIndex;
    
    SeriesState(int seriesIndex, XYDataset dataset) {
        this.seriesIndex = seriesIndex;
        this.itemCount = dataset.getItemCount(seriesIndex);
    }
    
    void updateMinMaxFromCurrent() {
        if (curY != null) {
            maxY = curY.doubleValue();
            minY = curY.doubleValue();
        }
    }
}

private static class IntersectionResult {
    boolean intersect = false;
    boolean colinear = false;
    Double x = null;
    Double y = null;
    boolean minuendAtIntersect = false;
    boolean subtrahendAtIntersect = false;
}

private void initializeImpliedZeroSubtrahend(SeriesState state, XYDataset dataset, int minuendItemCount) {
    state.item = 0;
    state.itemCount = 2;
    state.curX = new Double(dataset.getXValue(0, 0));
    state.nextX = new Double(dataset.getXValue(0, minuendItemCount - 1));
    state.curY = new Double(0.0);
    state.nextY = new Double(0.0);
    state.maxY = 0.0;
    state.minY = 0.0;
}

private void fastForwardInitialPoints(XYDataset dataset, SeriesState minuend, SeriesState subtrahend,
                                     LinkedList minuendXs, LinkedList minuendYs,
                                     LinkedList subtrahendXs, LinkedList subtrahendYs,
                                     boolean impliedZeroSubtrahend) {
    boolean fastForwardDone = false;
    while (!fastForwardDone) {
        // Get minuend coordinates
        double x1 = dataset.getXValue(0, minuend.item);
        double y1 = dataset.getYValue(0, minuend.item);
        double x2 = dataset.getXValue(0, minuend.item + 1);
        double y2 = dataset.getYValue(0, minuend.item + 1);

        minuend.curX = new Double(x1);
        minuend.curY = new Double(y1);
        minuend.nextX = new Double(x2);
        minuend.nextY = new Double(y2);

        double x3, y3, x4, y4;
        if (impliedZeroSubtrahend) {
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
            // Minuend needs to be fast forwarded
            minuend.item++;
            minuend.fastForward = true;
            continue;
        }

        if (x4 <= x1) {
            // Subtrahend needs to be fast forwarded
            subtrahend.item++;
            subtrahend.fastForward = true;
            continue;
        }

        // Check if initial polygon needs to be clipped
        if ((x3 < x1) && (x1 < x4)) {
            // Project onto subtrahend
            double slope = (y4 - y3) / (x4 - x3);
            subtrahend.curX = minuend.curX;
            subtrahend.curY = new Double((slope * x1) + (y3 - (slope * x3)));
            subtrahendXs.add(subtrahend.curX);
            subtrahendYs.add(subtrahend.curY);
        }

        if ((x1 < x3) && (x3 < x2)) {
            // Project onto minuend
            double slope = (y2 - y1) / (x2 - x1);
            minuend.curX = subtrahend.curX;
            minuend.curY = new Double((slope * x3) + (y1 - (slope * x1)));
            minuendXs.add(minuend.curX);
            minuendYs.add(minuend.curY);
        }

        fastForwardDone = true;
    }
}

private void updateCurrentPoints(XYDataset dataset, SeriesState minuend, SeriesState subtrahend,
                                LinkedList minuendXs, LinkedList minuendYs,
                                LinkedList subtrahendXs, LinkedList subtrahendYs,
                                boolean impliedZeroSubtrahend) {
    if (!minuend.done && !minuend.fastForward && minuend.advanced) {
        double x1 = dataset.getXValue(0, minuend.item);
        double y1 = dataset.getYValue(0, minuend.item);
        minuend.curX = new Double(x1);
        minuend.curY = new Double(y1);

        if (!minuend.atIntersect) {
            minuendXs.add(minuend.curX);
            minuendYs.add(minuend.curY);
        }

        minuend.maxY = Math.max(minuend.maxY, y1);
        minuend.minY = Math.min(minuend.minY, y1);

        double x2 = dataset.getXValue(0, minuend.item + 1);
        double y2 = dataset.getYValue(0, minuend.item + 1);
        minuend.nextX = new Double(x2);
        minuend.nextY = new Double(y2);
    }

    // Never update the subtrahend if it is implied to be zero
    if (!impliedZeroSubtrahend && !subtrahend.done && !subtrahend.fastForward && subtrahend.advanced) {
        double x3 = dataset.getXValue(1, subtrahend.item);
        double y3 = dataset.getYValue(1, subtrahend.item);
        subtrahend.curX = new Double(x3);
        subtrahend.curY = new Double(y3);

        if (!subtrahend.atIntersect) {
            subtrahendXs.add(subtrahend.curX);
            subtrahendYs.add(subtrahend.curY);
        }

        subtrahend.maxY = Math.max(subtrahend.maxY, y3);
        subtrahend.minY = Math.min(subtrahend.minY, y3);

        double x4 = dataset.getXValue(1, subtrahend.item + 1);
        double y4 = dataset.getYValue(1, subtrahend.item + 1);
        subtrahend.nextX = new Double(x4);
        subtrahend.nextY = new Double(y4);
    }
}

private IntersectionResult checkForIntersection(SeriesState minuend, SeriesState subtrahend, boolean colinear) {
    IntersectionResult result = new IntersectionResult();
    
    double x1 = minuend.curX.doubleValue();
    double y1 = minuend.curY.doubleValue();
    double x2 = minuend.nextX.doubleValue();
    double y2 = minuend.nextY.doubleValue();
    double x3 = subtrahend.curX.doubleValue();
    double y3 = subtrahend.curY.doubleValue();
    double x4 = subtrahend.nextX.doubleValue();
    double y4 = subtrahend.nextY.doubleValue();

    // Check for intersect
    if ((x2 == x4) && (y2 == y4)) {
        // Check if line segments are colinear
        if ((x1 == x3) && (y1 == y3)) {
            result.colinear = true;
        } else {
            // The intersect is at the next point for both the minuend and subtrahend
            result.x = new Double(x2);
            result.y = new Double(y2);
            result.intersect = true;
            result.minuendAtIntersect = true;
            result.subtrahendAtIntersect = true;
        }
    } else {
        // Compute common denominator
        double denominator = ((y4 - y3) * (x2 - x1)) - ((x4 - x3) * (y2 - y1));

        // Compute common deltas
        double deltaY = y1 - y3;
        double deltaX = x1 - x3;

        // Compute numerators
        double numeratorA = ((x4 - x3) * deltaY) - ((y4 - y3) * deltaX);
        double numeratorB = ((x2 - x1) * deltaY) - ((y2 - y1) * deltaX);

        // Check if line segments are colinear
        if ((0 == numeratorA) && (0 == numeratorB) && (0 == denominator)) {
            result.colinear = true;
        } else {
            // Check if previously colinear
            if (colinear) {
                result.colinear = false;
            }

            // Compute slope components
            double slopeA = numeratorA / denominator;
            double slopeB = numeratorB / denominator;

            // Check if the line segments intersect
            if ((0 < slopeA) && (slopeA <= 1) && (0 < slopeB) && (slopeB <= 1)) {
                // Compute the point of intersection
                double xi = x1 + (slopeA * (x2 - x1));
                double yi = y1 + (slopeA * (y2 - y1));

                result.x = new Double(xi);
                result.y = new Double(yi);
                result.intersect = true;
                result.minuendAtIntersect = ((xi == x2) && (yi == y2));
                result.subtrahendAtIntersect = ((xi == x4) && (yi == y4));
            }
        }
    }
    
    return result;
}

private void handleIntersection(IntersectionResult intersection, SeriesState minuend, SeriesState subtrahend,
                              LinkedList minuendXs, LinkedList minuendYs,
                              LinkedList subtrahendXs, LinkedList subtrahendYs,
                              LinkedList polygonXs, LinkedList polygonYs,
                              Graphics2D graphics, Rectangle2D dataArea, XYPlot plot,
                              ValueAxis domainAxis, ValueAxis rangeAxis) {
    // Add the minuend's points to polygon
    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);

    // Add intersection point to the polygon
    polygonXs.add(intersection.x);
    polygonYs.add(intersection.y);

    // Add the subtrahend's points to the polygon in reverse
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    // Create an actual polygon
    boolean positive = (subtrahend.maxY <= minuend.maxY) && (subtrahend.minY <= minuend.minY);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive, polygonXs, polygonYs);
}

private void advanceSeries(SeriesState minuend, SeriesState subtrahend, boolean impliedZeroSubtrahend) {
    double x2 = minuend.nextX.doubleValue();
    double x4 = subtrahend.nextX.doubleValue();

    // Advance the minuend if needed
    if (x2 <= x4) {
        minuend.item++;
        minuend.advanced = true;
    } else {
        minuend.advanced = false;
    }

    // Advance the subtrahend if needed
    if (x4 <= x2) {
        subtrahend.item++;
        subtrahend.advanced = true;
    } else {
        subtrahend.advanced = false;
    }

    minuend.done = (minuend.item == (minuend.itemCount - 1));
    subtrahend.done = (subtrahend.item == (subtrahend.itemCount - 1));
}

private void handleFinalPolygonClipping(XYDataset dataset, SeriesState minuend, SeriesState subtrahend,
                                      LinkedList minuendXs, LinkedList minuendYs,
                                      LinkedList subtrahendXs, LinkedList subtrahendYs,
                                      boolean impliedZeroSubtrahend) {
    double x1 = minuend.curX.doubleValue();
    double x2 = minuend.nextX.doubleValue();
    double x3 = subtrahend.curX.doubleValue();
    double x4 = subtrahend.nextX.doubleValue();
    double y1 = minuend.curY.doubleValue();
    double y2 = minuend.nextY.doubleValue();
    double y3 = subtrahend.curY.doubleValue();
    double y4 = subtrahend.nextY.doubleValue();

    // Check if the final polygon needs to be clipped
    if (minuend.done && (x3 < x2) && (x2 < x4)) {
        // Project onto subtrahend
        double slope = (y4 - y3) / (x4 - x3);
        subtrahend.nextX = minuend.nextX;
        subtrahend.nextY = new Double((slope * x2) + (y3 - (slope * x3)));
    }

    if (subtrahend.done && (x1 < x4) && (x4 < x2)) {
        // Project onto minuend
        double slope = (y2 - y1) / (x2 - x1);
        minuend.nextX = subtrahend.nextX;
        minuend.nextY = new Double((slope * x4) + (y1 - (slope * x1)));
    }
}

private void updateFinalMinMaxValues(SeriesState minuend, SeriesState subtrahend) {
    minuend.maxY = Math.max(minuend.maxY, minuend.nextY.doubleValue());
    subtrahend.maxY = Math.max(subtrahend.maxY, subtrahend.nextY.doubleValue());
    minuend.minY = Math.min(minuend.minY, minuend.nextY.doubleValue());
    subtrahend.minY = Math.min(subtrahend.minY, subtrahend.nextY.doubleValue());
}

private void createFinalPolygon(LinkedList minuendXs, LinkedList minuendYs,
                               LinkedList subtrahendXs, LinkedList subtrahendYs,
                               LinkedList polygonXs, LinkedList polygonYs,
                               SeriesState minuend, SeriesState subtrahend,
                               Graphics2D graphics, Rectangle2D dataArea, XYPlot plot,
                               ValueAxis domainAxis, ValueAxis rangeAxis) {
    // Create the polygon
    // Add the minuend's points to polygon
    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);

    // Add the subtrahend's points to the polygon in reverse
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    // Create an actual polygon
    boolean positive = (subtrahend.maxY <= minuend.maxY) && (subtrahend.minY <= minuend.minY);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive, polygonXs, polygonYs);
}