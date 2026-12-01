protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item) || isDegenerateOrDisjoint(dataset)) {
        return;
    }

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    SeriesState minuendState = initializeSeriesState(dataset, 0);
    SeriesState subtrahendState = initializeSubtrahendState(dataset, impliedZeroSubtrahend, minuendState);

    boolean fastForwardDone = false;
    while (!fastForwardDone) {
        fastForwardDone = processFastForward(dataset, minuendState, subtrahendState, impliedZeroSubtrahend);
    }

    List<Double> polygonXs = new LinkedList<>();
    List<Double> polygonYs = new LinkedList<>();

    while (!minuendState.isDone() && !subtrahendState.isDone()) {
        updateSeriesState(dataset, minuendState, subtrahendState, impliedZeroSubtrahend);

        Intersection intersection = calculateIntersection(minuendState, subtrahendState);
        if (intersection.isIntersect()) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonXs, polygonYs, minuendState, subtrahendState, intersection);
        }

        advanceSeries(minuendState, subtrahendState);
    }

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonXs, polygonYs, minuendState, subtrahendState);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset) {
    return isEitherSeriesDegenerate(dataset, isImpliedZeroSubtrahend(dataset)) || areSeriesDisjoint(dataset);
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private SeriesState initializeSeriesState(XYDataset dataset, int seriesIndex) {
    return new SeriesState(dataset, seriesIndex);
}

private SeriesState initializeSubtrahendState(XYDataset dataset, boolean impliedZeroSubtrahend, SeriesState minuendState) {
    if (impliedZeroSubtrahend) {
        return SeriesState.createZeroSubtrahend(minuendState);
    }
    return new SeriesState(dataset, 1);
}

private boolean processFastForward(XYDataset dataset, SeriesState minuendState, SeriesState subtrahendState, boolean impliedZeroSubtrahend) {
    minuendState.updateCurrentAndNext(dataset);
    subtrahendState.updateCurrentAndNext(dataset, impliedZeroSubtrahend);

    if (minuendState.getNextX() <= subtrahendState.getCurrentX()) {
        minuendState.advance();
        return false;
    }

    if (subtrahendState.getNextX() <= minuendState.getCurrentX()) {
        subtrahendState.advance();
        return false;
    }

    clipInitialPolygon(minuendState, subtrahendState);
    return true;
}

private void clipInitialPolygon(SeriesState minuendState, SeriesState subtrahendState) {
    if (subtrahendState.getCurrentX() < minuendState.getCurrentX() && minuendState.getCurrentX() < subtrahendState.getNextX()) {
        subtrahendState.projectOnto(minuendState);
    }

    if (minuendState.getCurrentX() < subtrahendState.getCurrentX() && subtrahendState.getCurrentX() < minuendState.getNextX()) {
        minuendState.projectOnto(subtrahendState);
    }
}

private void updateSeriesState(XYDataset dataset, SeriesState minuendState, SeriesState subtrahendState, boolean impliedZeroSubtrahend) {
    minuendState.update(dataset);
    if (!impliedZeroSubtrahend) {
        subtrahendState.update(dataset);
    }
}

private Intersection calculateIntersection(SeriesState minuendState, SeriesState subtrahendState) {
    return Intersection.calculate(minuendState, subtrahendState);
}

private void createPolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                           List<Double> polygonXs, List<Double> polygonYs, SeriesState minuendState, SeriesState subtrahendState,
                           Intersection intersection) {

    polygonXs.addAll(minuendState.getPointsX());
    polygonYs.addAll(minuendState.getPointsY());
    polygonXs.add(intersection.getX());
    polygonYs.add(intersection.getY());

    subtrahendState.reversePoints();
    polygonXs.addAll(subtrahendState.getPointsX());
    polygonYs.addAll(subtrahendState.getPointsY());

    boolean isPositive = subtrahendState.isBelow(minuendState);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonXs, polygonYs);

    minuendState.clearPoints();
    subtrahendState.clearPoints();
    polygonXs.clear();
    polygonYs.clear();

    minuendState.setIntersect(intersection);
    subtrahendState.setIntersect(intersection);
}

private void advanceSeries(SeriesState minuendState, SeriesState subtrahendState) {
    if (minuendState.shouldAdvance(subtrahendState)) {
        minuendState.advance();
    }

    if (subtrahendState.shouldAdvance(minuendState)) {
        subtrahendState.advance();
    }
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             List<Double> polygonXs, List<Double> polygonYs, SeriesState minuendState, SeriesState subtrahendState) {

    minuendState.addFinalPoint();
    subtrahendState.addFinalPoint();

    polygonXs.addAll(minuendState.getPointsX());
    polygonYs.addAll(minuendState.getPointsY());

    subtrahendState.reversePoints();
    polygonXs.addAll(subtrahendState.getPointsX());
    polygonYs.addAll(subtrahendState.getPointsY());

    boolean isPositive = subtrahendState.isBelow(minuendState);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonXs, polygonYs);
}