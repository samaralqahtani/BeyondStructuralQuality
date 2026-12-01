protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (series != 0 || item != 0) {
        return;
    }

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;

    if (isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) || 
        (!impliedZeroSubtrahend && areSeriesDisjoint(dataset))) {
        return;
    }

    LinkedList<Double> minuendXs = new LinkedList<>();
    LinkedList<Double> minuendYs = new LinkedList<>();
    LinkedList<Double> subtrahendXs = new LinkedList<>();
    LinkedList<Double> subtrahendYs = new LinkedList<>();
    LinkedList<Double> polygonXs = new LinkedList<>();
    LinkedList<Double> polygonYs = new LinkedList<>();

    initializeSubtrahend(dataset, impliedZeroSubtrahend, subtrahendXs, subtrahendYs);

    int minuendItem = 0;
    int minuendItemCount = dataset.getItemCount(0);
    int subtrahendItem = 0;
    int subtrahendItemCount = impliedZeroSubtrahend ? 2 : dataset.getItemCount(1);

    boolean minuendDone = false;
    boolean subtrahendDone = false;

    while (!minuendDone && !subtrahendDone) {
        double x1 = dataset.getXValue(0, minuendItem);
        double y1 = dataset.getYValue(0, minuendItem);
        double x2 = dataset.getXValue(0, minuendItem + 1);
        double y2 = dataset.getYValue(0, minuendItem + 1);

        double x3 = impliedZeroSubtrahend ? subtrahendXs.getLast() : dataset.getXValue(1, subtrahendItem);
        double y3 = impliedZeroSubtrahend ? subtrahendYs.getLast() : dataset.getYValue(1, subtrahendItem);
        double x4 = impliedZeroSubtrahend ? subtrahendXs.getFirst() : dataset.getXValue(1, subtrahendItem + 1);
        double y4 = impliedZeroSubtrahend ? subtrahendYs.getFirst() : dataset.getYValue(1, subtrahendItem + 1);

        if (x2 <= x3) {
            minuendItem++;
            continue;
        }

        if (x4 <= x1) {
            subtrahendItem++;
            continue;
        }

        if (x3 < x1 && x1 < x4) {
            double slope = (y4 - y3) / (x4 - x3);
            subtrahendXs.add(x1);
            subtrahendYs.add(slope * (x1 - x3) + y3);
        }

        if (x1 < x3 && x3 < x2) {
            double slope = (y2 - y1) / (x2 - x1);
            minuendXs.add(x3);
            minuendYs.add(slope * (x3 - x1) + y1);
        }

        polygonXs.addAll(minuendXs);
        polygonYs.addAll(minuendYs);

        Collections.reverse(subtrahendXs);
        Collections.reverse(subtrahendYs);
        polygonXs.addAll(subtrahendXs);
        polygonYs.addAll(subtrahendYs);

        boolean isPositive = isPolygonPositive(minuendYs, subtrahendYs);
        createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonXs, polygonYs);

        minuendXs.clear();
        minuendYs.clear();
        subtrahendXs.clear();
        subtrahendYs.clear();
        polygonXs.clear();
        polygonYs.clear();

        minuendItem++;
        subtrahendItem++;

        minuendDone = minuendItem >= minuendItemCount - 1;
        subtrahendDone = subtrahendItem >= subtrahendItemCount - 1;
    }

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, minuendXs, minuendYs, subtrahendXs, subtrahendYs);
}

private void initializeSubtrahend(XYDataset dataset, boolean impliedZeroSubtrahend, LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    if (impliedZeroSubtrahend) {
        double xStart = dataset.getXValue(0, 0);
        double xEnd = dataset.getXValue(0, dataset.getItemCount(0) - 1);
        subtrahendXs.add(xStart);
        subtrahendYs.add(0.0);
        subtrahendXs.add(xEnd);
        subtrahendYs.add(0.0);
    }
}

private boolean isPolygonPositive(LinkedList<Double> minuendYs, LinkedList<Double> subtrahendYs) {
    double minuendMaxY = minuendYs.stream().mapToDouble(Double::doubleValue).max().orElse(Double.NEGATIVE_INFINITY);
    double subtrahendMaxY = subtrahendYs.stream().mapToDouble(Double::doubleValue).max().orElse(Double.NEGATIVE_INFINITY);
    return subtrahendMaxY <= minuendMaxY;
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                             LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);

    LinkedList<Double> polygonXs = new LinkedList<>(minuendXs);
    LinkedList<Double> polygonYs = new LinkedList<>(minuendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean isPositive = isPolygonPositive(minuendYs, subtrahendYs);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonXs, polygonYs);
}