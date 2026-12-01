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

    double startX = dataset.getXValue(0, 0);
    double endX = dataset.getXValue(
            0, dataset.getItemCount(0) - 1);

    if (!impliedZeroSubtrahend) {
        startX = Math.max(startX, dataset.getXValue(1, 0));
        endX = Math.min(endX, dataset.getXValue(
                1, dataset.getItemCount(1) - 1));
    }

    LinkedList domainValues = collectDomainValues(
            dataset, impliedZeroSubtrahend, startX, endX);
    if (domainValues.size() < 2) {
        return;
    }

    LinkedList minuendXs = new LinkedList();
    LinkedList minuendYs = new LinkedList();
    LinkedList subtrahendXs = new LinkedList();
    LinkedList subtrahendYs = new LinkedList();

    double previousX = ((Double) domainValues.getFirst()).doubleValue();
    double previousMinuendY = interpolateY(dataset, 0, previousX);
    double previousSubtrahendY = impliedZeroSubtrahend
            ? 0.0 : interpolateY(dataset, 1, previousX);

    addDifferencePoint(minuendXs, minuendYs, subtrahendXs,
            subtrahendYs, previousX, previousMinuendY,
            previousSubtrahendY);

    int currentSign = 0;

    for (int i = 1; i < domainValues.size(); i++) {
        double currentX = ((Double) domainValues.get(i)).doubleValue();
        double currentMinuendY = interpolateY(dataset, 0, currentX);
        double currentSubtrahendY = impliedZeroSubtrahend
                ? 0.0 : interpolateY(dataset, 1, currentX);

        double previousDifference =
                previousMinuendY - previousSubtrahendY;
        double currentDifference =
                currentMinuendY - currentSubtrahendY;

        int intervalSign = differenceSign(previousDifference);
        if (intervalSign == 0) {
            intervalSign = differenceSign(currentDifference);
        }

        if (intervalSign != 0 && currentSign != 0
                && intervalSign != currentSign) {
            drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                    rangeAxis, currentSign > 0, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);
            clearDifferencePoints(minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);
            addDifferencePoint(minuendXs, minuendYs, subtrahendXs,
                    subtrahendYs, previousX, previousMinuendY,
                    previousSubtrahendY);
        }

        if (intervalSign != 0) {
            currentSign = intervalSign;
        }

        if (previousDifference * currentDifference < 0.0) {
            double fraction = previousDifference
                    / (previousDifference - currentDifference);
            double intersectionX = previousX
                    + fraction * (currentX - previousX);
            double intersectionY = previousMinuendY
                    + fraction * (currentMinuendY - previousMinuendY);

            addDifferencePoint(minuendXs, minuendYs, subtrahendXs,
                    subtrahendYs, intersectionX, intersectionY,
                    intersectionY);

            drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                    rangeAxis, currentSign > 0, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);

            clearDifferencePoints(minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);
            addDifferencePoint(minuendXs, minuendYs, subtrahendXs,
                    subtrahendYs, intersectionX, intersectionY,
                    intersectionY);

            currentSign = differenceSign(currentDifference);
        }

        addDifferencePoint(minuendXs, minuendYs, subtrahendXs,
                subtrahendYs, currentX, currentMinuendY,
                currentSubtrahendY);

        previousX = currentX;
        previousMinuendY = currentMinuendY;
        previousSubtrahendY = currentSubtrahendY;
    }

    if (currentSign != 0) {
        drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                rangeAxis, currentSign > 0, minuendXs, minuendYs,
                subtrahendXs, subtrahendYs);
    }
}

private LinkedList collectDomainValues(XYDataset dataset,
                                       boolean impliedZeroSubtrahend,
                                       double startX,
                                       double endX) {
    LinkedList values = new LinkedList();
    values.add(new Double(startX));
    values.add(new Double(endX));

    addSeriesDomainValues(values, dataset, 0, startX, endX);
    if (!impliedZeroSubtrahend) {
        addSeriesDomainValues(values, dataset, 1, startX, endX);
    }

    Collections.sort(values);

    LinkedList uniqueValues = new LinkedList();
    double previous = Double.NaN;
    for (int i = 0; i < values.size(); i++) {
        double value = ((Double) values.get(i)).doubleValue();
        if (uniqueValues.isEmpty() || value != previous) {
            uniqueValues.add(new Double(value));
            previous = value;
        }
    }
    return uniqueValues;
}

private void addSeriesDomainValues(LinkedList values,
                                   XYDataset dataset,
                                   int series,
                                   double startX,
                                   double endX) {
    int itemCount = dataset.getItemCount(series);
    for (int i = 0; i < itemCount; i++) {
        double x = dataset.getXValue(series, i);
        if (x > startX && x < endX) {
            values.add(new Double(x));
        }
    }
}

private double interpolateY(XYDataset dataset, int series, double x) {
    int itemCount = dataset.getItemCount(series);
    double firstX = dataset.getXValue(series, 0);
    if (x <= firstX) {
        return dataset.getYValue(series, 0);
    }

    int lastItem = itemCount - 1;
    double lastX = dataset.getXValue(series, lastItem);
    if (x >= lastX) {
        return dataset.getYValue(series, lastItem);
    }

    int low = 0;
    int high = lastItem;
    while (high - low > 1) {
        int middle = (low + high) / 2;
        if (dataset.getXValue(series, middle) <= x) {
            low = middle;
        }
        else {
            high = middle;
        }
    }

    double x0 = dataset.getXValue(series, low);
    double y0 = dataset.getYValue(series, low);
    double x1 = dataset.getXValue(series, high);
    double y1 = dataset.getYValue(series, high);

    if (x1 == x0) {
        return y1;
    }
    return y0 + ((x - x0) / (x1 - x0)) * (y1 - y0);
}

private int differenceSign(double difference) {
    if (difference > 0.0) {
        return 1;
    }
    if (difference < 0.0) {
        return -1;
    }
    return 0;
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

private void clearDifferencePoints(LinkedList minuendXs,
                                   LinkedList minuendYs,
                                   LinkedList subtrahendXs,
                                   LinkedList subtrahendYs) {
    minuendXs.clear();
    minuendYs.clear();
    subtrahendXs.clear();
    subtrahendYs.clear();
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
    if (minuendXs.size() < 2 || subtrahendXs.size() < 2) {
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
            positive, polygonXs, polygonYs);
}