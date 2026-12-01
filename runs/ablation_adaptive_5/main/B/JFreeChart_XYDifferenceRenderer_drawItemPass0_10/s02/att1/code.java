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

    int minuendCount = dataset.getItemCount(0);
    double startX = dataset.getXValue(0, 0);
    double endX = dataset.getXValue(0, minuendCount - 1);

    if (!impliedZeroSubtrahend) {
        int subtrahendCount = dataset.getItemCount(1);
        startX = Math.max(startX, dataset.getXValue(1, 0));
        endX = Math.min(endX,
                dataset.getXValue(1, subtrahendCount - 1));
    }

    if (startX >= endX) {
        return;
    }

    int minuendSegment = findSegment(dataset, 0, startX);
    int subtrahendSegment = impliedZeroSubtrahend
            ? -1 : findSegment(dataset, 1, startX);

    double currentX = startX;
    double minuendY = interpolate(dataset, 0, minuendSegment, currentX);
    double subtrahendY = impliedZeroSubtrahend
            ? 0.0 : interpolate(dataset, 1, subtrahendSegment, currentX);

    LinkedList minuendXs = new LinkedList();
    LinkedList minuendYs = new LinkedList();
    LinkedList subtrahendXs = new LinkedList();
    LinkedList subtrahendYs = new LinkedList();

    addPoint(minuendXs, minuendYs, currentX, minuendY);
    addPoint(subtrahendXs, subtrahendYs, currentX, subtrahendY);

    int regionSign = compare(minuendY, subtrahendY);

    while (currentX < endX) {
        double nextX = endX;

        nextX = Math.min(nextX,
                dataset.getXValue(0, minuendSegment + 1));

        if (!impliedZeroSubtrahend) {
            nextX = Math.min(nextX,
                    dataset.getXValue(1, subtrahendSegment + 1));
        }

        if (nextX <= currentX) {
            minuendSegment = advanceSegment(
                    dataset, 0, minuendSegment, currentX);
            if (!impliedZeroSubtrahend) {
                subtrahendSegment = advanceSegment(
                        dataset, 1, subtrahendSegment, currentX);
            }
            continue;
        }

        double nextMinuendY = interpolate(
                dataset, 0, minuendSegment, nextX);
        double nextSubtrahendY = impliedZeroSubtrahend
                ? 0.0
                : interpolate(dataset, 1, subtrahendSegment, nextX);

        double currentDifference = minuendY - subtrahendY;
        double nextDifference = nextMinuendY - nextSubtrahendY;

        if (regionSign == 0) {
            regionSign = sign(currentDifference);
            if (regionSign == 0) {
                regionSign = sign(nextDifference);
            }
        }

        if (hasInteriorIntersection(currentDifference, nextDifference)) {
            double fraction = currentDifference
                    / (currentDifference - nextDifference);
            double intersectionX = currentX
                    + fraction * (nextX - currentX);
            double intersectionY = minuendY
                    + fraction * (nextMinuendY - minuendY);

            addPoint(minuendXs, minuendYs,
                    intersectionX, intersectionY);
            addPoint(subtrahendXs, subtrahendYs,
                    intersectionX, intersectionY);

            drawDifferencePolygon(graphics, dataArea, plot,
                    domainAxis, rangeAxis, regionSign,
                    minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);

            minuendXs.clear();
            minuendYs.clear();
            subtrahendXs.clear();
            subtrahendYs.clear();

            addPoint(minuendXs, minuendYs,
                    intersectionX, intersectionY);
            addPoint(subtrahendXs, subtrahendYs,
                    intersectionX, intersectionY);

            regionSign = sign(nextDifference);
        }

        addPoint(minuendXs, minuendYs, nextX, nextMinuendY);
        addPoint(subtrahendXs, subtrahendYs,
                nextX, nextSubtrahendY);

        if (nextDifference == 0.0 && nextX < endX) {
            drawDifferencePolygon(graphics, dataArea, plot,
                    domainAxis, rangeAxis, regionSign,
                    minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);

            minuendXs.clear();
            minuendYs.clear();
            subtrahendXs.clear();
            subtrahendYs.clear();

            addPoint(minuendXs, minuendYs, nextX, nextMinuendY);
            addPoint(subtrahendXs, subtrahendYs,
                    nextX, nextSubtrahendY);
            regionSign = 0;
        }

        currentX = nextX;
        minuendY = nextMinuendY;
        subtrahendY = nextSubtrahendY;

        minuendSegment = advanceSegment(
                dataset, 0, minuendSegment, currentX);
        if (!impliedZeroSubtrahend) {
            subtrahendSegment = advanceSegment(
                    dataset, 1, subtrahendSegment, currentX);
        }
    }

    drawDifferencePolygon(graphics, dataArea, plot,
            domainAxis, rangeAxis, regionSign,
            minuendXs, minuendYs,
            subtrahendXs, subtrahendYs);
}

private int findSegment(XYDataset dataset, int series, double x) {
    return advanceSegment(dataset, series, 0, x);
}

private int advanceSegment(XYDataset dataset,
                           int series,
                           int segment,
                           double x) {
    int lastSegment = dataset.getItemCount(series) - 2;
    while (segment < lastSegment
            && dataset.getXValue(series, segment + 1) <= x) {
        segment++;
    }
    return segment;
}

private double interpolate(XYDataset dataset,
                           int series,
                           int segment,
                           double x) {
    double x1 = dataset.getXValue(series, segment);
    double y1 = dataset.getYValue(series, segment);
    double x2 = dataset.getXValue(series, segment + 1);
    double y2 = dataset.getYValue(series, segment + 1);

    if (x1 == x2) {
        return y2;
    }

    return y1 + ((x - x1) * (y2 - y1) / (x2 - x1));
}

private boolean hasInteriorIntersection(double firstDifference,
                                        double secondDifference) {
    return (firstDifference < 0.0 && secondDifference > 0.0)
            || (firstDifference > 0.0 && secondDifference < 0.0);
}

private int compare(double first, double second) {
    return sign(first - second);
}

private int sign(double value) {
    if (value > 0.0) {
        return 1;
    }
    if (value < 0.0) {
        return -1;
    }
    return 0;
}

private void addPoint(LinkedList xs,
                      LinkedList ys,
                      double x,
                      double y) {
    xs.add(new Double(x));
    ys.add(new Double(y));
}

private void drawDifferencePolygon(Graphics2D graphics,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis domainAxis,
                                   ValueAxis rangeAxis,
                                   int regionSign,
                                   LinkedList minuendXs,
                                   LinkedList minuendYs,
                                   LinkedList subtrahendXs,
                                   LinkedList subtrahendYs) {
    if (regionSign == 0
            || minuendXs.size() < 2
            || subtrahendXs.size() < 2) {
        return;
    }

    LinkedList polygonXs = new LinkedList();
    LinkedList polygonYs = new LinkedList();
    LinkedList reversedSubtrahendXs =
            new LinkedList(subtrahendXs);
    LinkedList reversedSubtrahendYs =
            new LinkedList(subtrahendYs);

    Collections.reverse(reversedSubtrahendXs);
    Collections.reverse(reversedSubtrahendYs);

    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);
    polygonXs.addAll(reversedSubtrahendXs);
    polygonYs.addAll(reversedSubtrahendYs);

    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis,
            regionSign > 0, polygonXs, polygonYs);
}