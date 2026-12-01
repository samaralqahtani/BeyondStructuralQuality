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

    double[][] minuend = createDifferenceSeries(dataset, 0);
    double[][] subtrahend = impliedZeroSubtrahend
            ? createZeroDifferenceSeries(minuend)
            : createDifferenceSeries(dataset, 1);

    drawDifferencePolygons(graphics, dataArea, plot, domainAxis, rangeAxis,
            minuend, subtrahend);
}

private double[][] createDifferenceSeries(XYDataset dataset, int series) {
    int itemCount = dataset.getItemCount(series);
    double[][] values = new double[2][itemCount];

    for (int item = 0; item < itemCount; item++) {
        values[0][item] = dataset.getXValue(series, item);
        values[1][item] = dataset.getYValue(series, item);
    }

    return values;
}

private double[][] createZeroDifferenceSeries(double[][] minuend) {
    int lastItem = minuend[0].length - 1;
    double[][] values = new double[2][2];

    values[0][0] = minuend[0][0];
    values[0][1] = minuend[0][lastItem];
    values[1][0] = 0.0;
    values[1][1] = 0.0;

    return values;
}

private void drawDifferencePolygons(Graphics2D graphics,
                                    Rectangle2D dataArea,
                                    XYPlot plot,
                                    ValueAxis domainAxis,
                                    ValueAxis rangeAxis,
                                    double[][] minuend,
                                    double[][] subtrahend) {

    LinkedList minuendXs = new LinkedList();
    LinkedList minuendYs = new LinkedList();
    LinkedList subtrahendXs = new LinkedList();
    LinkedList subtrahendYs = new LinkedList();

    int minuendItem = 0;
    int subtrahendItem = 0;
    int regionSign = 0;

    while (minuendItem < minuend[0].length - 1
            && subtrahendItem < subtrahend[0].length - 1) {

        double minuendStartX = minuend[0][minuendItem];
        double minuendEndX = minuend[0][minuendItem + 1];
        double subtrahendStartX = subtrahend[0][subtrahendItem];
        double subtrahendEndX = subtrahend[0][subtrahendItem + 1];

        double overlapStart = Math.max(minuendStartX, subtrahendStartX);
        double overlapEnd = Math.min(minuendEndX, subtrahendEndX);

        if (overlapStart < overlapEnd) {
            double minuendStartY = interpolate(
                    minuendStartX, minuend[1][minuendItem],
                    minuendEndX, minuend[1][minuendItem + 1],
                    overlapStart);
            double minuendEndY = interpolate(
                    minuendStartX, minuend[1][minuendItem],
                    minuendEndX, minuend[1][minuendItem + 1],
                    overlapEnd);
            double subtrahendStartY = interpolate(
                    subtrahendStartX, subtrahend[1][subtrahendItem],
                    subtrahendEndX, subtrahend[1][subtrahendItem + 1],
                    overlapStart);
            double subtrahendEndY = interpolate(
                    subtrahendStartX, subtrahend[1][subtrahendItem],
                    subtrahendEndX, subtrahend[1][subtrahendItem + 1],
                    overlapEnd);

            regionSign = addDifferenceInterval(
                    graphics, dataArea, plot, domainAxis, rangeAxis,
                    overlapStart, overlapEnd,
                    minuendStartY, minuendEndY,
                    subtrahendStartY, subtrahendEndY,
                    regionSign, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs);
        }

        if (minuendEndX <= subtrahendEndX) {
            minuendItem++;
        }
        if (subtrahendEndX <= minuendEndX) {
            subtrahendItem++;
        }
    }

    drawDifferencePolygon(graphics, dataArea, plot, domainAxis, rangeAxis,
            regionSign, minuendXs, minuendYs,
            subtrahendXs, subtrahendYs);
}

private int addDifferenceInterval(Graphics2D graphics,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  ValueAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  double startX,
                                  double endX,
                                  double minuendStartY,
                                  double minuendEndY,
                                  double subtrahendStartY,
                                  double subtrahendEndY,
                                  int regionSign,
                                  LinkedList minuendXs,
                                  LinkedList minuendYs,
                                  LinkedList subtrahendXs,
                                  LinkedList subtrahendYs) {

    double startDifference = minuendStartY - subtrahendStartY;
    double endDifference = minuendEndY - subtrahendEndY;

    if (startDifference == 0.0 && endDifference == 0.0) {
        drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                rangeAxis, regionSign, minuendXs, minuendYs,
                subtrahendXs, subtrahendYs);
        return 0;
    }

    int intervalSign = differenceSign(
            startDifference != 0.0 ? startDifference : endDifference);

    if (regionSign != 0 && startDifference != 0.0
            && regionSign != differenceSign(startDifference)) {
        drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                rangeAxis, regionSign, minuendXs, minuendYs,
                subtrahendXs, subtrahendYs);
        regionSign = 0;
    }

    if (regionSign == 0) {
        addBoundaryPoint(startX, minuendStartY, subtrahendStartY,
                minuendXs, minuendYs, subtrahendXs, subtrahendYs);
        regionSign = intervalSign;
    }

    if (startDifference * endDifference < 0.0) {
        double fraction = startDifference
                / (startDifference - endDifference);
        double intersectionX = startX + fraction * (endX - startX);
        double intersectionY = minuendStartY
                + fraction * (minuendEndY - minuendStartY);

        addBoundaryPoint(intersectionX, intersectionY, intersectionY,
                minuendXs, minuendYs, subtrahendXs, subtrahendYs);

        drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                rangeAxis, regionSign, minuendXs, minuendYs,
                subtrahendXs, subtrahendYs);

        addBoundaryPoint(intersectionX, intersectionY, intersectionY,
                minuendXs, minuendYs, subtrahendXs, subtrahendYs);
        regionSign = differenceSign(endDifference);
    }

    addBoundaryPoint(endX, minuendEndY, subtrahendEndY,
            minuendXs, minuendYs, subtrahendXs, subtrahendYs);

    if (endDifference == 0.0) {
        drawDifferencePolygon(graphics, dataArea, plot, domainAxis,
                rangeAxis, regionSign, minuendXs, minuendYs,
                subtrahendXs, subtrahendYs);
        return 0;
    }

    return regionSign;
}

private double interpolate(double startX,
                           double startY,
                           double endX,
                           double endY,
                           double x) {
    if (x == startX) {
        return startY;
    }
    if (x == endX) {
        return endY;
    }
    return startY + ((x - startX) / (endX - startX))
            * (endY - startY);
}

private int differenceSign(double difference) {
    return difference > 0.0 ? 1 : -1;
}

private void addBoundaryPoint(double x,
                              double minuendY,
                              double subtrahendY,
                              LinkedList minuendXs,
                              LinkedList minuendYs,
                              LinkedList subtrahendXs,
                              LinkedList subtrahendYs) {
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
                                   int regionSign,
                                   LinkedList minuendXs,
                                   LinkedList minuendYs,
                                   LinkedList subtrahendXs,
                                   LinkedList subtrahendYs) {

    if (regionSign != 0 && minuendXs.size() > 1
            && subtrahendXs.size() > 1) {
        LinkedList polygonXs = new LinkedList(minuendXs);
        LinkedList polygonYs = new LinkedList(minuendYs);
        LinkedList reversedXs = new LinkedList(subtrahendXs);
        LinkedList reversedYs = new LinkedList(subtrahendYs);

        Collections.reverse(reversedXs);
        Collections.reverse(reversedYs);
        polygonXs.addAll(reversedXs);
        polygonYs.addAll(reversedYs);

        createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis,
                regionSign > 0, polygonXs, polygonYs);
    }

    minuendXs.clear();
    minuendYs.clear();
    subtrahendXs.clear();
    subtrahendYs.clear();
}