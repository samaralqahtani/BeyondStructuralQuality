protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateOrDisjoint(dataset, impliedZeroSubtrahend)) {
        return;
    }

    LinkedList<Double> minuendXs = new LinkedList<>();
    LinkedList<Double> minuendYs = new LinkedList<>();
    LinkedList<Double> subtrahendXs = new LinkedList<>();
    LinkedList<Double> subtrahendYs = new LinkedList<>();
    LinkedList<Double> polygonXs = new LinkedList<>();
    LinkedList<Double> polygonYs = new LinkedList<>();

    initializeSubtrahend(dataset, impliedZeroSubtrahend, subtrahendXs, subtrahendYs);

    processLeadingTails(dataset, impliedZeroSubtrahend, minuendXs, minuendYs, subtrahendXs, subtrahendYs);

    processPolygons(graphics, dataArea, plot, domainAxis, rangeAxis, dataset, impliedZeroSubtrahend,
            minuendXs, minuendYs, subtrahendXs, subtrahendYs, polygonXs, polygonYs);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) ||
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private void initializeSubtrahend(XYDataset dataset, boolean impliedZeroSubtrahend,
                                  LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    if (impliedZeroSubtrahend) {
        double startX = dataset.getXValue(0, 0);
        double endX = dataset.getXValue(0, dataset.getItemCount(0) - 1);
        subtrahendXs.add(startX);
        subtrahendYs.add(0.0);
        subtrahendXs.add(endX);
        subtrahendYs.add(0.0);
    }
}

private void processLeadingTails(XYDataset dataset, boolean impliedZeroSubtrahend,
                                  LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                                  LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    int minuendItem = 0;
    int subtrahendItem = 0;

    while (true) {
        double minuendX1 = dataset.getXValue(0, minuendItem);
        double minuendX2 = dataset.getXValue(0, minuendItem + 1);

        if (impliedZeroSubtrahend) {
            double subtrahendX1 = subtrahendXs.get(0);
            double subtrahendX2 = subtrahendXs.get(1);

            if (minuendX2 <= subtrahendX1) {
                minuendItem++;
                continue;
            }

            if (subtrahendX2 <= minuendX1) {
                break;
            }
        } else {
            double subtrahendX1 = dataset.getXValue(1, subtrahendItem);
            double subtrahendX2 = dataset.getXValue(1, subtrahendItem + 1);

            if (minuendX2 <= subtrahendX1) {
                minuendItem++;
                continue;
            }

            if (subtrahendX2 <= minuendX1) {
                subtrahendItem++;
                continue;
            }
        }

        break;
    }
}

private void processPolygons(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, XYDataset dataset, boolean impliedZeroSubtrahend,
                             LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                             LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs,
                             LinkedList<Double> polygonXs, LinkedList<Double> polygonYs) {

    int minuendItem = 0;
    int minuendItemCount = dataset.getItemCount(0);
    int subtrahendItem = 0;
    int subtrahendItemCount = impliedZeroSubtrahend ? 2 : dataset.getItemCount(1);

    boolean minuendDone = false;
    boolean subtrahendDone = false;

    while (!minuendDone && !subtrahendDone) {
        double minuendX1 = dataset.getXValue(0, minuendItem);
        double minuendY1 = dataset.getYValue(0, minuendItem);
        double minuendX2 = dataset.getXValue(0, minuendItem + 1);
        double minuendY2 = dataset.getYValue(0, minuendItem + 1);

        double subtrahendX1, subtrahendY1, subtrahendX2, subtrahendY2;

        if (impliedZeroSubtrahend) {
            subtrahendX1 = subtrahendXs.get(0);
            subtrahendY1 = subtrahendYs.get(0);
            subtrahendX2 = subtrahendXs.get(1);
            subtrahendY2 = subtrahendYs.get(1);
        } else {
            subtrahendX1 = dataset.getXValue(1, subtrahendItem);
            subtrahendY1 = dataset.getYValue(1, subtrahendItem);
            subtrahendX2 = dataset.getXValue(1, subtrahendItem + 1);
            subtrahendY2 = dataset.getYValue(1, subtrahendItem + 1);
        }

        boolean intersect = checkIntersection(minuendX1, minuendY1, minuendX2, minuendY2,
                                              subtrahendX1, subtrahendY1, subtrahendX2, subtrahendY2,
                                              polygonXs, polygonYs);

        if (intersect) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, true, polygonXs, polygonYs);
            polygonXs.clear();
            polygonYs.clear();
        }

        if (minuendX2 <= subtrahendX2) {
            minuendItem++;
        }

        if (subtrahendX2 <= minuendX2) {
            subtrahendItem++;
        }

        minuendDone = (minuendItem == minuendItemCount - 1);
        subtrahendDone = (subtrahendItem == subtrahendItemCount - 1);
    }

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonXs, polygonYs);
}

private boolean checkIntersection(double x1, double y1, double x2, double y2,
                                  double x3, double y3, double x4, double y4,
                                  LinkedList<Double> polygonXs, LinkedList<Double> polygonYs) {
    // Intersection logic here
    return false;
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, LinkedList<Double> polygonXs, LinkedList<Double> polygonYs) {
    if (!polygonXs.isEmpty() && !polygonYs.isEmpty()) {
        createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, true, polygonXs, polygonYs);
    }
}