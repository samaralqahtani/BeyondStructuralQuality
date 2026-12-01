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

    if (series != 0 || item != 0) {
        return;
    }

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    if (isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend)) {
        return;
    }
    if (!impliedZeroSubtrahend && areSeriesDisjoint(dataset)) {
        return;
    }

    LinkedList breakpoints = createDifferenceBreakpoints(
            dataset, impliedZeroSubtrahend);
    drawDifferenceRegions(graphics, dataArea, plot, domainAxis, rangeAxis,
            dataset, impliedZeroSubtrahend, breakpoints);
}

private LinkedList createDifferenceBreakpoints(XYDataset dataset,
                                                boolean impliedZero) {

    int minuendCount = dataset.getItemCount(0);
    double start = dataset.getXValue(0, 0);
    double end = dataset.getXValue(0, minuendCount - 1);

    if (!impliedZero) {
        int subtrahendCount = dataset.getItemCount(1);
        start = Math.max(start, dataset.getXValue(1, 0));
        end = Math.min(end,
                dataset.getXValue(1, subtrahendCount - 1));
    }

    LinkedList baseBreakpoints = new LinkedList();
    addSeriesBreakpoints(baseBreakpoints, dataset, 0, start, end);
    if (!impliedZero) {
        addSeriesBreakpoints(baseBreakpoints, dataset, 1, start, end);
    }
    baseBreakpoints.add(new Double(start));
    baseBreakpoints.add(new Double(end));

    Collections.sort(baseBreakpoints);
    baseBreakpoints = removeDuplicateBreakpoints(baseBreakpoints);

    LinkedList result = new LinkedList();
    int count = baseBreakpoints.size();
    for (int i = 0; i < count - 1; i++) {
        double left = ((Double) baseBreakpoints.get(i)).doubleValue();
        double right = ((Double) baseBreakpoints.get(i + 1)).doubleValue();

        addBreakpoint(result, left);
        addIntersectionBreakpoint(result, dataset, impliedZero, left, right);
    }

    if (count > 0) {
        addBreakpoint(result,
                ((Double) baseBreakpoints.getLast()).doubleValue());
    }
    return result;
}

private void addSeriesBreakpoints(LinkedList breakpoints,
                                  XYDataset dataset,
                                  int series,
                                  double start,
                                  double end) {

    int itemCount = dataset.getItemCount(series);
    for (int i = 0; i < itemCount; i++) {
        double x = dataset.getXValue(series, i);
        if (x >= start && x <= end) {
            breakpoints.add(new Double(x));
        }
    }
}

private LinkedList removeDuplicateBreakpoints(LinkedList breakpoints) {
    LinkedList result = new LinkedList();
    Double previous = null;

    for (int i = 0; i < breakpoints.size(); i++) {
        Double current = (Double) breakpoints.get(i);
        if (previous == null
                || current.doubleValue() != previous.doubleValue()) {
            result.add(current);
            previous = current;
        }
    }
    return result;
}

private void addIntersectionBreakpoint(LinkedList breakpoints,
                                       XYDataset dataset,
                                       boolean impliedZero,
                                       double left,
                                       double right) {

    double leftDifference = getDifference(
            dataset, impliedZero, left);
    double rightDifference = getDifference(
            dataset, impliedZero, right);

    if (Double.isNaN(leftDifference)
            || Double.isNaN(rightDifference)
            || leftDifference == 0.0
            || rightDifference == 0.0
            || leftDifference * rightDifference >= 0.0) {
        return;
    }

    double intersection = left + (right - left)
            * leftDifference / (leftDifference - rightDifference);

    if (intersection > left && intersection < right) {
        addBreakpoint(breakpoints, intersection);
    }
}

private void addBreakpoint(LinkedList breakpoints, double x) {
    if (breakpoints.isEmpty()
            || ((Double) breakpoints.getLast()).doubleValue() != x) {
        breakpoints.add(new Double(x));
    }
}

private void drawDifferenceRegions(Graphics2D graphics,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis domainAxis,
                                   ValueAxis rangeAxis,
                                   XYDataset dataset,
                                   boolean impliedZero,
                                   LinkedList breakpoints) {

    LinkedList minuendXs = null;
    LinkedList minuendYs = null;
    LinkedList subtrahendXs = null;
    LinkedList subtrahendYs = null;
    boolean regionPositive = false;

    for (int i = 0; i < breakpoints.size() - 1; i++) {
        double left = ((Double) breakpoints.get(i)).doubleValue();
        double right = ((Double) breakpoints.get(i + 1)).doubleValue();
        double minuendLeft = interpolateY(dataset, 0, left);
        double minuendRight = interpolateY(dataset, 0, right);
        double subtrahendLeft = impliedZero
                ? 0.0 : interpolateY(dataset, 1, left);
        double subtrahendRight = impliedZero
                ? 0.0 : interpolateY(dataset, 1, right);

        if (hasNaN(minuendLeft, minuendRight,
                subtrahendLeft, subtrahendRight)) {
            drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                    rangeAxis, regionPositive, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);
            minuendXs = null;
            continue;
        }

        boolean intervalPositive = isPositiveInterval(
                minuendLeft, minuendRight,
                subtrahendLeft, subtrahendRight);

        if (minuendXs == null || intervalPositive != regionPositive) {
            drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                    rangeAxis, regionPositive, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);

            minuendXs = new LinkedList();
            minuendYs = new LinkedList();
            subtrahendXs = new LinkedList();
            subtrahendYs = new LinkedList();
            regionPositive = intervalPositive;

            addDifferencePoint(minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs,
                    left, minuendLeft, subtrahendLeft);
        }

        addDifferencePoint(minuendXs, minuendYs,
                subtrahendXs, subtrahendYs,
                right, minuendRight, subtrahendRight);

        if (i < breakpoints.size() - 2
                && minuendRight == subtrahendRight) {
            drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                    rangeAxis, regionPositive, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);
            minuendXs = null;
        }
    }

    drawDifferencePolygon(graphics, dataArea, plot, domainAxis, rangeAxis,
            regionPositive, minuendXs, minuendYs,
            subtrahendXs, subtrahendYs);
}

private boolean hasNaN(double value1,
                       double value2,
                       double value3,
                       double value4) {
    return Double.isNaN(value1)
            || Double.isNaN(value2)
            || Double.isNaN(value3)
            || Double.isNaN(value4);
}

private boolean isPositiveInterval(double minuendLeft,
                                   double minuendRight,
                                   double subtrahendLeft,
                                   double subtrahendRight) {

    double leftDifference = minuendLeft - subtrahendLeft;
    double rightDifference = minuendRight - subtrahendRight;
    return leftDifference + rightDifference >= 0.0;
}

private void addDifferencePoint(LinkedList minuendXs,
                                LinkedList minuendYs,
                                LinkedList subtrahendXs,
                                LinkedList subtrahendYs,
                                double x,
                                double minuendY,
                                double subtrahendY) {

    Double xValue = new Double(x);
    minuendXs.add(xValue);
    minuendYs.add(new Double(minuendY));
    subtrahendXs.add(xValue);
    subtrahendYs.add(new Double(subtrahendY));
}

private void drawDifferencePolygon(Graphics2D graphics,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis domainAxis,
                                   ValueAxis rangeAxis,
                                   boolean positive,
                                   LinkedList minuendXs,
                                   LinkedList minuendYs,
                                   LinkedList subtrahendXs,
                                   LinkedList subtrahendYs) {

    if (minuendXs == null || minuendXs.size() < 2) {
        return;
    }

    LinkedList polygonXs = new LinkedList();
    LinkedList polygonYs = new LinkedList();

    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);

    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis,
            positive, polygonXs, polygonYs);
}

private double getDifference(XYDataset dataset,
                             boolean impliedZero,
                             double x) {

    double minuend = interpolateY(dataset, 0, x);
    double subtrahend = impliedZero ? 0.0 : interpolateY(dataset, 1, x);
    return minuend - subtrahend;
}

private double interpolateY(XYDataset dataset, int series, double x) {
    int itemCount = dataset.getItemCount(series);

    for (int i = 0; i < itemCount - 1; i++) {
        double x1 = dataset.getXValue(series, i);
        double x2 = dataset.getXValue(series, i + 1);

        if (x == x1) {
            return dataset.getYValue(series, i);
        }
        if (x >= x1 && x <= x2) {
            double y1 = dataset.getYValue(series, i);
            double y2 = dataset.getYValue(series, i + 1);

            if (x1 == x2) {
                return y2;
            }
            return y1 + (x - x1) * (y2 - y1) / (x2 - x1);
        }
    }

    if (x == dataset.getXValue(series, itemCount - 1)) {
        return dataset.getYValue(series, itemCount - 1);
    }
    return Double.NaN;
}