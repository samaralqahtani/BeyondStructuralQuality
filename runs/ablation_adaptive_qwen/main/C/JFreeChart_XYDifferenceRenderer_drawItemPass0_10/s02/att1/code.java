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
    SeriesState minuendState = new SeriesState();
    SeriesState subtrahendState = new SeriesState();
    
    minuendState.itemCount = x_dataset.getItemCount(0);

    // if a subtrahend is not specified, assume it is zero
    if (b_impliedZeroSubtrahend) {
        initializeImpliedZeroSubtrahend(subtrahendState, x_dataset, minuendState.itemCount);
        l_subtrahendXs.add(subtrahendState.curX);
        l_subtrahendYs.add(subtrahendState.curY);
    } else {
        subtrahendState.itemCount = x_dataset.getItemCount(1);
    }

    // fast-forward through leading tails
    fastForwardLeadingTails(x_dataset, minuendState, subtrahendState, 
                           l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                           b_impliedZeroSubtrahend);

    // start of main algorithm
    executeMainAlgorithm(x_graphics, x_dataArea, x_info, x_plot, x_domainAxis, 
                        x_rangeAxis, x_dataset, minuendState, subtrahendState, 
                        l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                        l_polygonXs, l_polygonYs, b_impliedZeroSubtrahend);

    // handle final polygon creation
    handleFinalPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                       minuendState, subtrahendState, l_minuendXs, l_minuendYs,
                       l_subtrahendXs, l_subtrahendYs, l_polygonXs, l_polygonYs,
                       b_impliedZeroSubtrahend);
}

// Helper class to encapsulate series state
private static class SeriesState {
    int item = 0;
    int itemCount = 0;
    Double curX = null;
    Double nextX = null;
    Double curY = null;
    Double nextY = null;
    double maxY = Double.NEGATIVE_INFINITY;
    double minY = Double.POSITIVE_INFINITY;
    boolean done = false;
    boolean advanced = true;
    boolean atIntersect = false;
    boolean fastForward = false;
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

private void fastForwardLeadingTails(XYDataset dataset, SeriesState minuendState, 
                                   SeriesState subtrahendState, LinkedList minuendXs,
                                   LinkedList minuendYs, LinkedList subtrahendXs,
                                   LinkedList subtrahendYs, boolean impliedZeroSubtrahend) {
    
    boolean fastForwardDone = false;
    while (!fastForwardDone) {
        // Get minuend coordinates
        double x1 = dataset.getXValue(0, minuendState.item);
        double y1 = dataset.getYValue(0, minuendState.item);
        double x2 = dataset.getXValue(0, minuendState.item + 1);
        double y2 = dataset.getYValue(0, minuendState.item + 1);

        minuendState.curX = new Double(x1);
        minuendState.curY = new Double(y1);
        minuendState.nextX = new Double(x2);
        minuendState.nextY = new Double(y2);

        double x3, y3, x4, y4;
        if (impliedZeroSubtrahend) {
            x3 = subtrahendState.curX.doubleValue();
            y3 = subtrahendState.curY.doubleValue();
            x4 = subtrahendState.nextX.doubleValue();
            y4 = subtrahendState.nextY.doubleValue();
        } else {
            x3 = dataset.getXValue(1, subtrahendState.item);
            y3 = dataset.getYValue(1, subtrahendState.item);
            x4 = dataset.getXValue(1, subtrahendState.item + 1);
            y4 = dataset.getYValue(1, subtrahendState.item + 1);

            subtrahendState.curX = new Double(x3);
            subtrahendState.curY = new Double(y3);
            subtrahendState.nextX = new Double(x4);
            subtrahendState.nextY = new Double(y4);
        }

        if (x2 <= x3) {
            // minuend needs to be fast forwarded
            minuendState.item++;
            minuendState.fastForward = true;
            continue;
        }

        if (x4 <= x1) {
            // subtrahend needs to be fast forwarded
            subtrahendState.item++;
            subtrahendState.fastForward = true;
            continue;
        }

        // Check if initial polygon needs to be clipped
        handleInitialClipping(dataset, x1, x2, x3, x4, y1, y2, y3, y4,
                              minuendState, subtrahendState, subtrahendXs, subtrahendYs,
                              minuendXs, minuendYs, impliedZeroSubtrahend);

        minuendState.maxY = minuendState.curY.doubleValue();
        minuendState.minY = minuendState.curY.doubleValue();
        subtrahendState.maxY = subtrahendState.curY.doubleValue();
        subtrahendState.minY = subtrahendState.curY.doubleValue();

        fastForwardDone = true;
    }
}

private void handleInitialClipping(XYDataset dataset, double x1, double x2, double x3, double x4,
                                  double y1, double y2, double y3, double y4,
                                  SeriesState minuendState, SeriesState subtrahendState,
                                  LinkedList subtrahendXs, LinkedList subtrahendYs,
                                  LinkedList minuendXs, LinkedList minuendYs,
                                  boolean impliedZeroSubtrahend) {
    
    if ((x3 < x1) && (x1 < x4)) {
        // project onto subtrahend
        double slope = (y4 - y3) / (x4 - x3);
        subtrahendState.curX = minuendState.curX;
        subtrahendState.curY = new Double((slope * x1) + (y3 - (slope * x3)));
        subtrahendXs.add(subtrahendState.curX);
        subtrahendYs.add(subtrahendState.curY);
    }

    if ((x1 < x3) && (x3 < x2)) {
        // project onto minuend
        double slope = (y2 - y1) / (x2 - x1);
        minuendState.curX = subtrahendState.curX;
        minuendState.curY = new Double((slope * x3) + (y1 - (slope * x1)));
        minuendXs.add(minuendState.curX);
        minuendYs.add(minuendState.curY);
    }
}

private void executeMainAlgorithm(Graphics2D graphics, Rectangle2D dataArea,
                                 PlotRenderingInfo info, XYPlot plot,
                                 ValueAxis domainAxis, ValueAxis rangeAxis,
                                 XYDataset dataset, SeriesState minuendState,
                                 SeriesState subtrahendState,
                                 LinkedList minuendXs, LinkedList minuendYs,
                                 LinkedList subtrahendXs, LinkedList subtrahendYs,
                                 LinkedList polygonXs, LinkedList polygonYs,
                                 boolean impliedZeroSubtrahend) {
    
    boolean colinear = false;
    
    while (!minuendState.done && !subtrahendState.done) {
        updateSeriesPoints(dataset, minuendState, subtrahendState, minuendXs, 
                          minuendYs, subtrahendXs, subtrahendYs, impliedZeroSubtrahend);

        // deassert fastForward flags
        minuendState.fastForward = false;
        subtrahendState.fastForward = false;

        IntersectionResult intersection = computeIntersection(
            minuendState, subtrahendState, colinear);

        if (intersection.intersect) {
            handleIntersection(graphics, dataArea, plot, domainAxis, rangeAxis,
                              minuendState, subtrahendState, intersection,
                              polygonXs, polygonYs, minuendXs, minuendYs,
                              subtrahendXs, subtrahendYs);
            
            // Reset for next polygon
            resetPolygonState(minuendState, subtrahendState, intersection, 
                             minuendXs, minuendYs, subtrahendXs, subtrahendYs,
                             polygonXs, polygonYs);
        }

        colinear = intersection.colinear;

        // Advance series as needed
        advanceSeries(minuendState, subtrahendState, 
                     dataset.getXValue(0, minuendState.item + 1),
                     dataset.getXValue(1, subtrahendState.item + 1));
    }
}

private void updateSeriesPoints(XYDataset dataset, SeriesState minuendState,
                                SeriesState subtrahendState, LinkedList minuendXs,
                                LinkedList minuendYs, LinkedList subtrahendXs,
                                LinkedList subtrahendYs, boolean impliedZeroSubtrahend) {
    
    if (!minuendState.done && !minuendState.fastForward && minuendState.advanced) {
        double x1 = dataset.getXValue(0, minuendState.item);
        double y1 = dataset.getYValue(0, minuendState.item);
        minuendState.curX = new Double(x1);
        minuendState.curY = new Double(y1);

        if (!minuendState.atIntersect) {
            minuendXs.add(minuendState.curX);
            minuendYs.add(minuendState.curY);
        }

        minuendState.maxY = Math.max(minuendState.maxY, y1);
        minuendState.minY = Math.min(minuendState.minY, y1);

        double x2 = dataset.getXValue(0, minuendState.item + 1);
        double y2 = dataset.getYValue(0, minuendState.item + 1);
        minuendState.nextX = new Double(x2);
        minuendState.nextY = new Double(y2);
    }

    // Update subtrahend if not implied zero
    if (!impliedZeroSubtrahend && !subtrahendState.done
            && !subtrahendState.fastForward && subtrahendState.advanced) {
        double x3 = dataset.getXValue(1, subtrahendState.item);
        double y3 = dataset.getYValue(1, subtrahendState.item);
        subtrahendState.curX = new Double(x3);
        subtrahendState.curY = new Double(y3);

        if (!subtrahendState.atIntersect) {
            subtrahendXs.add(subtrahendState.curX);
            subtrahendYs.add(subtrahendState.curY);
        }

        subtrahendState.maxY = Math.max(subtrahendState.maxY, y3);
        subtrahendState.minY = Math.min(subtrahendState.minY, y3);

        double x4 = dataset.getXValue(1, subtrahendState.item + 1);
        double y4 = dataset.getYValue(1, subtrahendState.item + 1);
        subtrahendState.nextX = new Double(x4);
        subtrahendState.nextY = new Double(y4);
    }
}

private static class IntersectionResult {
    boolean intersect = false;
    boolean colinear = false;
    Double intersectX = null;
    Double intersectY = null;
    boolean minuendAtIntersect = false;
    boolean subtrahendAtIntersect = false;
}

private IntersectionResult computeIntersection(SeriesState minuendState,
                                              SeriesState subtrahendState,
                                              boolean previousColinear) {
    
    IntersectionResult result = new IntersectionResult();
    
    double x1 = minuendState.curX.doubleValue();
    double y1 = minuendState.curY.doubleValue();
    double x2 = minuendState.nextX.doubleValue();
    double y2 = minuendState.nextY.doubleValue();
    double x3 = subtrahendState.curX.doubleValue();
    double y3 = subtrahendState.curY.doubleValue();
    double x4 = subtrahendState.nextX.doubleValue();
    double y4 = subtrahendState.nextY.doubleValue();

    // Check for identical endpoints
    if ((x2 == x4) && (y2 == y4)) {
        if ((x1 == x3) && (y1 == y3)) {
            result.colinear = true;
        } else {
            result.intersectX = new Double(x2);
            result.intersectY = new Double(y2);
            result.intersect = true;
            result.minuendAtIntersect = true;
            result.subtrahendAtIntersect = true;
        }
    } else {
        // Compute intersection using line segment intersection formula
        double denominator = ((y4 - y3) * (x2 - x1)) - ((x4 - x3) * (y2 - y1));
        double deltaY = y1 - y3;
        double deltaX = x1 - x3;
        double numeratorA = ((x4 - x3) * deltaY) - ((y4 - y3) * deltaX);
        double numeratorB = ((x2 - x1) * deltaY) - ((y2 - y1) * deltaX);

        if ((0 == numeratorA) && (0 == numeratorB) && (0 == denominator)) {
            result.colinear = true;
        } else {
            if (previousColinear) {
                // Clear colinear points - handled externally
            }

            double slopeA = numeratorA / denominator;
            double slopeB = numeratorB / denominator;

            if ((0 < slopeA) && (slopeA <= 1) && (0 < slopeB) && (slopeB <= 1)) {
                double xi = x1 + (slopeA * (x2 - x1));
                double yi = y1 + (slopeA * (y2 - y1));

                result.intersectX = new Double(xi);
                result.intersectY = new Double(yi);
                result.intersect = true;
                result.minuendAtIntersect = ((xi == x2) && (yi == y2));
                result.subtrahendAtIntersect = ((xi == x4) && (yi == y4));
            }
        }
    }
    
    return result;
}

private void handleIntersection(Graphics2D graphics, Rectangle2D dataArea,
                               XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                               SeriesState minuendState, SeriesState subtrahendState,
                               IntersectionResult intersection,
                               LinkedList polygonXs, LinkedList polygonYs,
                               LinkedList minuendXs, LinkedList minuendYs,
                               LinkedList subtrahendXs, LinkedList subtrahendYs) {
    
    // Create the polygon
    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);

    polygonXs.add(intersection.intersectX);
    polygonYs.add(intersection.intersectY);

    // Add subtrahend points in reverse order
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean positive = (subtrahendState.maxY <= minuendState.maxY)
                      && (subtrahendState.minY <= minuendState.minY);
    
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, 
                  positive, polygonXs, polygonYs);
}

private void resetPolygonState(SeriesState minuendState, SeriesState subtrahendState,
                              IntersectionResult intersection,
                              LinkedList minuendXs, LinkedList minuendYs,
                              LinkedList subtrahendXs, LinkedList subtrahendYs,
                              LinkedList polygonXs, LinkedList polygonYs) {
    
    minuendXs.clear();
    minuendYs.clear();
    subtrahendXs.clear();
    subtrahendYs.clear();
    polygonXs.clear();
    polygonYs.clear();

    double y = intersection.intersectY.doubleValue();
    minuendState.maxY = y;
    subtrahendState.maxY = y;
    minuendState.minY = y;
    subtrahendState.minY = y;

    polygonXs.add(intersection.intersectX);
    polygonYs.add(intersection.intersectY);
}

private void advanceSeries(SeriesState minuendState, SeriesState subtrahendState,
                          double minuendNextX, double subtrahendNextX) {
    
    if (minuendNextX <= subtrahendNextX) {
        minuendState.item++;
        minuendState.advanced = true;
    } else {
        minuendState.advanced = false;
    }

    if (subtrahendNextX <= minuendNextX) {
        subtrahendState.item++;
        subtrahendState.advanced = true;
    } else {
        subtrahendState.advanced = false;
    }

    minuendState.done = (minuendState.item == (minuendState.itemCount - 1));
    subtrahendState.done = (subtrahendState.item == (subtrahendState.itemCount - 1));
}

private void handleFinalPolygon(Graphics2D graphics, Rectangle2D dataArea,
                                XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                SeriesState minuendState, SeriesState subtrahendState,
                                LinkedList minuendXs, LinkedList minuendYs,
                                LinkedList subtrahendXs, LinkedList subtrahendYs,
                                LinkedList polygonXs, LinkedList polygonYs,
                                boolean impliedZeroSubtrahend) {
    
    // Handle final clipping if needed
    handleFinalClipping(minuendState, subtrahendState, impliedZeroSubtrahend);

    // Update min/max values with final points
    minuendState.maxY = Math.max(minuendState.maxY, minuendState.nextY.doubleValue());
    subtrahendState.maxY = Math.max(subtrahendState.maxY, subtrahendState.nextY.doubleValue());
    minuendState.minY = Math.min(minuendState.minY, minuendState.nextY.doubleValue());
    subtrahendState.minY = Math.min(subtrahendState.minY, subtrahendState.nextY.doubleValue());

    // Add final points
    minuendXs.add(minuendState.nextX);
    minuendYs.add(minuendState.nextY);
    subtrahendXs.add(subtrahendState.nextX);
    subtrahendYs.add(subtrahendState.nextY);

    // Create final polygon
    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);

    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean positive = (subtrahendState.maxY <= minuendState.maxY)
                      && (subtrahendState.minY <= minuendState.minY);
    
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis,
                  positive, polygonXs, polygonYs);
}

private void handleFinalClipping(SeriesState minuendState, SeriesState subtrahendState,
                                boolean impliedZeroSubtrahend) {
    
    double x1 = minuendState.curX.doubleValue();
    double x2 = minuendState.nextX.doubleValue();
    double x3 = subtrahendState.curX.doubleValue();
    double x4 = subtrahendState.nextX.doubleValue();
    double y1 = minuendState.curY.doubleValue();
    double y2 = minuendState.nextY.doubleValue();
    double y3 = subtrahendState.curY.doubleValue();
    double y4 = subtrahendState.nextY.doubleValue();

    if (minuendState.done && (x3 < x2) && (x2 < x4)) {
        // project onto subtrahend
        double slope = (y4 - y3) / (x4 - x3);
        subtrahendState.nextX = minuendState.nextX;
        subtrahendState.nextY = new Double((slope * x2) + (y3 - (slope * x3)));
    }

    if (subtrahendState.done && !impliedZeroSubtrahend && (x1 < x4) && (x4 < x2)) {
        // project onto minuend
        double slope = (y2 - y1) / (x2 - x1);
        minuendState.nextX = subtrahendState.nextX;
        minuendState.nextY = new Double((slope * x4) + (y1 - (slope * x1)));
    }
}