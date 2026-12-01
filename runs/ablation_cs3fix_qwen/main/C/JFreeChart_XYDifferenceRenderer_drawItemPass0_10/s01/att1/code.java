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

    // Initialize series data
    SeriesData minuendData = initializeMinuendData(x_dataset);
    SeriesData subtrahendData = initializeSubtrahendData(x_dataset, b_impliedZeroSubtrahend);

    // Handle implied zero subtrahend case
    if (b_impliedZeroSubtrahend) {
        handleImpliedZeroSubtrahend(subtrahendData, x_dataset, minuendData.itemCount);
        l_subtrahendXs.add(subtrahendData.curX);
        l_subtrahendYs.add(subtrahendData.curY);
    }

    // Fast forward through leading tails
    fastForwardLeadingTails(x_dataset, minuendData, subtrahendData, 
                           l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                           b_impliedZeroSubtrahend);

    // Main algorithm loop
    executeMainAlgorithm(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                         x_dataset, minuendData, subtrahendData, 
                         l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                         l_polygonXs, l_polygonYs, b_impliedZeroSubtrahend);

    // Handle final polygon creation
    handleFinalPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                      x_dataset, minuendData, subtrahendData,
                      l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                      l_polygonXs, l_polygonYs, b_impliedZeroSubtrahend);
}

// Helper class to encapsulate series data
private static class SeriesData {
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

private SeriesData initializeMinuendData(XYDataset x_dataset) {
    SeriesData data = new SeriesData();
    data.itemCount = x_dataset.getItemCount(0);
    return data;
}

private SeriesData initializeSubtrahendData(XYDataset x_dataset, boolean b_impliedZeroSubtrahend) {
    SeriesData data = new SeriesData();
    if (!b_impliedZeroSubtrahend) {
        data.itemCount = x_dataset.getItemCount(1);
    }
    return data;
}

private void handleImpliedZeroSubtrahend(SeriesData subtrahendData, 
                                        XYDataset x_dataset, 
                                        int minuendItemCount) {
    subtrahendData.item = 0;
    subtrahendData.itemCount = 2;
    subtrahendData.curX = new Double(x_dataset.getXValue(0, 0));
    subtrahendData.nextX = new Double(x_dataset.getXValue(0, (minuendItemCount - 1)));
    subtrahendData.curY = new Double(0.0);
    subtrahendData.nextY = new Double(0.0);
    subtrahendData.maxY = 0.0;
    subtrahendData.minY = 0.0;
}

private void fastForwardLeadingTails(XYDataset x_dataset, 
                                    SeriesData minuendData, 
                                    SeriesData subtrahendData,
                                    LinkedList l_minuendXs, 
                                    LinkedList l_minuendYs,
                                    LinkedList l_subtrahendXs, 
                                    LinkedList l_subtrahendYs,
                                    boolean b_impliedZeroSubtrahend) {
    
    boolean b_fastForwardDone = false;
    while (!b_fastForwardDone) {
        // Get minuend coordinates
        double l_x1 = x_dataset.getXValue(0, minuendData.item);
        double l_y1 = x_dataset.getYValue(0, minuendData.item);
        double l_x2 = x_dataset.getXValue(0, minuendData.item + 1);
        double l_y2 = x_dataset.getYValue(0, minuendData.item + 1);

        minuendData.curX = new Double(l_x1);
        minuendData.curY = new Double(l_y1);
        minuendData.nextX = new Double(l_x2);
        minuendData.nextY = new Double(l_y2);

        double l_x3, l_y3, l_x4, l_y4;
        
        if (b_impliedZeroSubtrahend) {
            l_x3 = subtrahendData.curX.doubleValue();
            l_y3 = subtrahendData.curY.doubleValue();
            l_x4 = subtrahendData.nextX.doubleValue();
            l_y4 = subtrahendData.nextY.doubleValue();
        } else {
            l_x3 = x_dataset.getXValue(1, subtrahendData.item);
            l_y3 = x_dataset.getYValue(1, subtrahendData.item);
            l_x4 = x_dataset.getXValue(1, subtrahendData.item + 1);
            l_y4 = x_dataset.getYValue(1, subtrahendData.item + 1);

            subtrahendData.curX = new Double(l_x3);
            subtrahendData.curY = new Double(l_y3);
            subtrahendData.nextX = new Double(l_x4);
            subtrahendData.nextY = new Double(l_y4);
        }

        if (l_x2 <= l_x3) {
            // minuend needs to be fast forwarded
            minuendData.item++;
            minuendData.fastForward = true;
            continue;
        }

        if (l_x4 <= l_x1) {
            // subtrahend needs to be fast forwarded
            subtrahendData.item++;
            subtrahendData.fastForward = true;
            continue;
        }

        // Check if initial polygon needs to be clipped
        handleInitialPolygonClipping(x_dataset, minuendData, subtrahendData, 
                                   l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                                   l_x1, l_y1, l_x2, l_y2, l_x3, l_y3, l_x4, l_y4,
                                   b_impliedZeroSubtrahend);

        minuendData.maxY = minuendData.curY.doubleValue();
        minuendData.minY = minuendData.curY.doubleValue();
        subtrahendData.maxY = subtrahendData.curY.doubleValue();
        subtrahendData.minY = subtrahendData.curY.doubleValue();

        b_fastForwardDone = true;
    }
}

private void handleInitialPolygonClipping(XYDataset x_dataset,
                                         SeriesData minuendData,
                                         SeriesData subtrahendData,
                                         LinkedList l_minuendXs,
                                         LinkedList l_minuendYs,
                                         LinkedList l_subtrahendXs,
                                         LinkedList l_subtrahendYs,
                                         double l_x1, double l_y1,
                                         double l_x2, double l_y2,
                                         double l_x3, double l_y3,
                                         double l_x4, double l_y4,
                                         boolean b_impliedZeroSubtrahend) {
    
    if ((l_x3 < l_x1) && (l_x1 < l_x4)) {
        // project onto subtrahend
        double l_slope = (l_y4 - l_y3) / (l_x4 - l_x3);
        subtrahendData.curX = minuendData.curX;
        subtrahendData.curY = new Double((l_slope * l_x1) + (l_y3 - (l_slope * l_x3)));
        l_subtrahendXs.add(subtrahendData.curX);
        l_subtrahendYs.add(subtrahendData.curY);
    }

    if ((l_x1 < l_x3) && (l_x3 < l_x2)) {
        // project onto minuend
        double l_slope = (l_y2 - l_y1) / (l_x2 - l_x1);
        minuendData.curX = subtrahendData.curX;
        minuendData.curY = new Double((l_slope * l_x3) + (l_y1 - (l_slope * l_x1)));
        l_minuendXs.add(minuendData.curX);
        l_minuendYs.add(minuendData.curY);
    }
}

private void executeMainAlgorithm(Graphics2D x_graphics,
                                 Rectangle2D x_dataArea,
                                 XYPlot x_plot,
                                 ValueAxis x_domainAxis,
                                 ValueAxis x_rangeAxis,
                                 XYDataset x_dataset,
                                 SeriesData minuendData,
                                 SeriesData subtrahendData,
                                 LinkedList l_minuendXs,
                                 LinkedList l_minuendYs,
                                 LinkedList l_subtrahendXs,
                                 LinkedList l_subtrahendYs,
                                 LinkedList l_polygonXs,
                                 LinkedList l_polygonYs,
                                 boolean b_impliedZeroSubtrahend) {
    
    boolean b_colinear = false;
    
    while (!minuendData.done && !subtrahendData.done) {
        updateSeriesPoints(x_dataset, minuendData, subtrahendData, 
                          l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                          b_impliedZeroSubtrahend);

        // Deassert fastForward flags
        minuendData.fastForward = false;
        subtrahendData.fastForward = false;

        // Check for intersection and handle polygon creation
        IntersectionResult result = checkAndHandleIntersection(
            x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
            x_dataset, minuendData, subtrahendData,
            l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
            l_polygonXs, l_polygonYs, b_colinear, b_impliedZeroSubtrahend);

        b_colinear = result.colinear;

        // Advance series as needed
        advanceSeries(x_dataset, minuendData, subtrahendData, 
                     result.x2, result.x4);
    }
}

private static class IntersectionResult {
    boolean intersect = false;
    boolean colinear = false;
    double x2 = 0.0;
    double x4 = 0.0;
    Double intersectX = null;
    Double intersectY = null;
}

private void updateSeriesPoints(XYDataset x_dataset,
                                SeriesData minuendData,
                                SeriesData subtrahendData,
                                LinkedList l_minuendXs,
                                LinkedList l_minuendYs,
                                LinkedList l_subtrahendXs,
                                LinkedList l_subtrahendYs,
                                boolean b_impliedZeroSubtrahend) {
    
    if (!minuendData.done && !minuendData.fastForward && minuendData.advanced) {
        double l_x1 = x_dataset.getXValue(0, minuendData.item);
        double l_y1 = x_dataset.getYValue(0, minuendData.item);
        minuendData.curX = new Double(l_x1);
        minuendData.curY = new Double(l_y1);

        if (!minuendData.atIntersect) {
            l_minuendXs.add(minuendData.curX);
            l_minuendYs.add(minuendData.curY);
        }

        minuendData.maxY = Math.max(minuendData.maxY, l_y1);
        minuendData.minY = Math.min(minuendData.minY, l_y1);

        double l_x2 = x_dataset.getXValue(0, minuendData.item + 1);
        double l_y2 = x_dataset.getYValue(0, minuendData.item + 1);
        minuendData.nextX = new Double(l_x2);
        minuendData.nextY = new Double(l_y2);
    }

    // Update subtrahend if not implied to be zero
    if (!b_impliedZeroSubtrahend && !subtrahendData.done
            && !subtrahendData.fastForward && subtrahendData.advanced) {
        double l_x3 = x_dataset.getXValue(1, subtrahendData.item);
        double l_y3 = x_dataset.getYValue(1, subtrahendData.item);
        subtrahendData.curX = new Double(l_x3);
        subtrahendData.curY = new Double(l_y3);

        if (!subtrahendData.atIntersect) {
            l_subtrahendXs.add(subtrahendData.curX);
            l_subtrahendYs.add(subtrahendData.curY);
        }

        subtrahendData.maxY = Math.max(subtrahendData.maxY, l_y3);
        subtrahendData.minY = Math.min(subtrahendData.minY, l_y3);

        double l_x4 = x_dataset.getXValue(1, subtrahendData.item + 1);
        double l_y4 = x_dataset.getYValue(1, subtrahendData.item + 1);
        subtrahendData.nextX = new Double(l_x4);
        subtrahendData.nextY = new Double(l_y4);
    }
}

private IntersectionResult checkAndHandleIntersection(
        Graphics2D x_graphics,
        Rectangle2D x_dataArea,
        XYPlot x_plot,
        ValueAxis x_domainAxis,
        ValueAxis x_rangeAxis,
        XYDataset x_dataset,
        SeriesData minuendData,
        SeriesData subtrahendData,
        LinkedList l_minuendXs,
        LinkedList l_minuendYs,
        LinkedList l_subtrahendXs,
        LinkedList l_subtrahendYs,
        LinkedList l_polygonXs,
        LinkedList l_polygonYs,
        boolean b_colinear,
        boolean b_impliedZeroSubtrahend) {
    
    IntersectionResult result = new IntersectionResult();
    result.x2 = minuendData.nextX.doubleValue();
    result.x4 = b_impliedZeroSubtrahend ? subtrahendData.nextX.doubleValue() :
                                          x_dataset.getXValue(1, subtrahendData.item + 1);
    
    Double l_intersectX = null;
    Double l_intersectY = null;
    boolean b_intersect = false;

    minuendData.atIntersect = false;
    subtrahendData.atIntersect = false;

    double l_x1 = minuendData.curX.doubleValue();
    double l_y1 = minuendData.curY.doubleValue();
    double l_x2 = minuendData.nextX.doubleValue();
    double l_y2 = minuendData.nextY.doubleValue();
    double l_x3 = subtrahendData.curX.doubleValue();
    double l_y3 = subtrahendData.curY.doubleValue();
    double l_x4_val = result.x4;
    double l_y4 = b_impliedZeroSubtrahend ? subtrahendData.nextY.doubleValue() :
                                           x_dataset.getYValue(1, subtrahendData.item + 1);

    // Check for intersect
    if ((l_x2 == l_x4_val) && (l_y2 == l_y4)) {
        // Check if line segments are colinear
        if ((l_x1 == l_x3) && (l_y1 == l_y3)) {
            result.colinear = true;
        } else {
            // The intersect is at the next point for both the minuend and subtrahend
            l_intersectX = new Double(l_x2);
            l_intersectY = new Double(l_y2);
            b_intersect = true;
            minuendData.atIntersect = true;
            subtrahendData.atIntersect = true;
        }
    } else {
        // Compute common denominator
        double l_denominator = ((l_y4 - l_y3) * (l_x2 - l_x1))
                - ((l_x4_val - l_x3) * (l_y2 - l_y1));

        // Compute common deltas
        double l_deltaY = l_y1 - l_y3;
        double l_deltaX = l_x1 - l_x3;

        // Compute numerators
        double l_numeratorA = ((l_x4_val - l_x3) * l_deltaY)
                - ((l_y4 - l_y3) * l_deltaX);
        double l_numeratorB = ((l_x2 - l_x1) * l_deltaY)
                - ((l_y2 - l_y1) * l_deltaX);

        // Check if line segments are colinear
        if ((0 == l_numeratorA) && (0 == l_numeratorB)
                && (0 == l_denominator)) {
            result.colinear = true;
        } else {
            // Check if previously colinear
            if (b_colinear) {
                // Clear colinear points and flag
                l_minuendXs.clear();
                l_minuendYs.clear();
                l_subtrahendXs.clear();
                l_subtrahendYs.clear();
                l_polygonXs.clear();
                l_polygonYs.clear();

                result.colinear = false;

                // Set new starting point for the polygon
                boolean b_useMinuend = ((l_x3 <= l_x1) && (l_x1 <= l_x4_val));
                l_polygonXs.add(b_useMinuend ? minuendData.curX : subtrahendData.curX);
                l_polygonYs.add(b_useMinuend ? minuendData.curY : subtrahendData.curY);
            }

            // Compute slope components
            double l_slopeA = l_numeratorA / l_denominator;
            double l_slopeB = l_numeratorB / l_denominator;

            // Check if the line segments intersect
            if ((0 < l_slopeA) && (l_slopeA <= 1) && (0 < l_slopeB)
                    && (l_slopeB <= 1)) {
                // Compute the point of intersection
                double l_xi = l_x1 + (l_slopeA * (l_x2 - l_x1));
                double l_yi = l_y1 + (l_slopeA * (l_y2 - l_y1));

                l_intersectX = new Double(l_xi);
                l_intersectY = new Double(l_yi);
                b_intersect = true;
                minuendData.atIntersect = ((l_xi == l_x2) && (l_yi == l_y2));
                subtrahendData.atIntersect = ((l_xi == l_x4_val) && (l_yi == l_y4));

                // Advance minuend and subtrahend to intersect
                minuendData.curX = l_intersectX;
                minuendData.curY = l_intersectY;
                subtrahendData.curX = l_intersectX;
                subtrahendData.curY = l_intersectY;
            }
        }
    }

    if (b_intersect) {
        // Create the polygon
        createPolygonFromLists(l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                              l_polygonXs, l_polygonYs, l_intersectX, l_intersectY,
                              minuendData, subtrahendData);

        // Determine positivity and create polygon
        boolean b_positive = (subtrahendData.maxY <= minuendData.maxY)
                && (subtrahendData.minY <= minuendData.minY);
        createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis,
                x_rangeAxis, b_positive, l_polygonXs, l_polygonYs);

        // Clear the point vectors
        l_minuendXs.clear();
        l_minuendYs.clear();
        l_subtrahendXs.clear();
        l_subtrahendYs.clear();
        l_polygonXs.clear();
        l_polygonYs.clear();

        // Set the maxY and minY values to intersect y-value
        double l_y = l_intersectY.doubleValue();
        minuendData.maxY = l_y;
        subtrahendData.maxY = l_y;
        minuendData.minY = l_y;
        subtrahendData.minY = l_y;

        // Add intersection point to new polygon
        l_polygonXs.add(l_intersectX);
        l_polygonYs.add(l_intersectY);
    }

    result.intersect = b_intersect;
    result.intersectX = l_intersectX;
    result.intersectY = l_intersectY;
    return result;
}

private void createPolygonFromLists(LinkedList l_minuendXs,
                                   LinkedList l_minuendYs,
                                   LinkedList l_subtrahendXs,
                                   LinkedList l_subtrahendYs,
                                   LinkedList l_polygonXs,
                                   LinkedList l_polygonYs,
                                   Double l_intersectX,
                                   Double l_intersectY,
                                   SeriesData minuendData,
                                   SeriesData subtrahendData) {
    // Add the minuend's points to polygon
    l_polygonXs.addAll(l_minuendXs);
    l_polygonYs.addAll(l_minuendYs);

    // Add intersection point to the polygon
    l_polygonXs.add(l_intersectX);
    l_polygonYs.add(l_intersectY);

    // Add the subtrahend's points to the polygon in reverse
    Collections.reverse(l_subtrahendXs);
    Collections.reverse(l_subtrahendYs);
    l_polygonXs.addAll(l_subtrahendXs);
    l_polygonYs.addAll(l_subtrahendYs);
}

private void advanceSeries(XYDataset x_dataset,
                          SeriesData minuendData,
                          SeriesData subtrahendData,
                          double l_x2,
                          double l_x4) {
    // Advance the minuend if needed
    if (l_x2 <= l_x4) {
        minuendData.item++;
        minuendData.advanced = true;
    } else {
        minuendData.advanced = false;
    }

    // Advance the subtrahend if needed
    if (l_x4 <= l_x2) {
        subtrahendData.item++;
        subtrahendData.advanced = true;
    } else {
        subtrahendData.advanced = false;
    }

    minuendData.done = (minuendData.item == (minuendData.itemCount - 1));
    subtrahendData.done = (subtrahendData.item == (subtrahendData.itemCount - 1));
}

private void handleFinalPolygon(Graphics2D x_graphics,
                               Rectangle2D x_dataArea,
                               XYPlot x_plot,
                               ValueAxis x_domainAxis,
                               ValueAxis x_rangeAxis,
                               XYDataset x_dataset,
                               SeriesData minuendData,
                               SeriesData subtrahendData,
                               LinkedList l_minuendXs,
                               LinkedList l_minuendYs,
                               LinkedList l_subtrahendXs,
                               LinkedList l_subtrahendYs,
                               LinkedList l_polygonXs,
                               LinkedList l_polygonYs,
                               boolean b_impliedZeroSubtrahend) {
    
    double l_x1 = minuendData.curX.doubleValue();
    double l_y1 = minuendData.curY.doubleValue();
    double l_x2 = minuendData.nextX.doubleValue();
    double l_y2 = minuendData.nextY.doubleValue();
    double l_x3 = subtrahendData.curX.doubleValue();
    double l_y3 = subtrahendData.curY.doubleValue();
    double l_x4 = b_impliedZeroSubtrahend ? subtrahendData.nextX.doubleValue() :
                                           x_dataset.getXValue(1, subtrahendData.item + 1);
    double l_y4 = b_impliedZeroSubtrahend ? subtrahendData.nextY.doubleValue() :
                                           x_dataset.getYValue(1, subtrahendData.item + 1);

    // Check if the final polygon needs to be clipped
    if (minuendData.done && (l_x3 < l_x2) && (l_x2 < l_x4)) {
        // Project onto subtrahend
        double l_slope = (l_y4 - l_y3) / (l_x4 - l_x3);
        subtrahendData.nextX = minuendData.nextX;
        subtrahendData.nextY = new Double((l_slope * l_x2) + (l_y3 - (l_slope * l_x3)));
    }

    if (subtrahendData.done && (l_x1 < l_x4) && (l_x4 < l_x2)) {
        // Project onto minuend
        double l_slope = (l_y2 - l_y1) / (l_x2 - l_x1);
        minuendData.nextX = subtrahendData.nextX;
        minuendData.nextY = new Double((l_slope * l_x4) + (l_y1 - (l_slope * l_x1)));
    }

    // Consider last point of minuend and subtrahend for determining positivity
    minuendData.maxY = Math.max(minuendData.maxY, minuendData.nextY.doubleValue());
    subtrahendData.maxY = Math.max(subtrahendData.maxY, subtrahendData.nextY.doubleValue());
    minuendData.minY = Math.min(minuendData.minY, minuendData.nextY.doubleValue());
    subtrahendData.minY = Math.min(subtrahendData.minY, subtrahendData.nextY.doubleValue());

    // Add the last point of the minuend and subtrahend
    l_minuendXs.add(minuendData.nextX);
    l_minuendYs.add(minuendData.nextY);
    l_subtrahendXs.add(subtrahendData.nextX);
    l_subtrahendYs.add(subtrahendData.nextY);

    // Create the polygon
    createPolygonFromLists(l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs,
                          l_polygonXs, l_polygonYs, null, null, minuendData, subtrahendData);

    // Determine positivity and create polygon
    boolean b_positive = (subtrahendData.maxY <= minuendData.maxY)
            && (subtrahendData.minY <= minuendData.minY);
    createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis,
            x_rangeAxis, b_positive, l_polygonXs, l_polygonYs);
}