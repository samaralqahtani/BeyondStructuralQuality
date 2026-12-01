protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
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

    SeriesState minuendState = initializeMinuendState(dataset);
    SeriesState subtrahendState = initializeSubtrahendState(dataset, impliedZeroSubtrahend, minuendState);

    fastForwardLeadingTails(dataset, impliedZeroSubtrahend, minuendState, subtrahendState, minuendXs, minuendYs, subtrahendXs, subtrahendYs);

    while (!minuendState.isDone() && !subtrahendState.isDone()) {
        updateSeriesState(dataset, impliedZeroSubtrahend, minuendState, subtrahendState, minuendXs, minuendYs, subtrahendXs, subtrahendYs);

        Intersection intersection = calculateIntersection(minuendState, subtrahendState);

        if (intersection.isIntersecting()) {
            processIntersection(graphics, dataArea, plot, domainAxis, rangeAxis, minuendXs, minuendYs, subtrahendXs, subtrahendYs, polygonXs, polygonYs, intersection);
        }

        advanceSeries(minuendState, subtrahendState);
    }

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, minuendState, subtrahendState, minuendXs, minuendYs, subtrahendXs, subtrahendYs, polygonXs, polygonYs);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private SeriesState initializeMinuendState(XYDataset dataset) {
    return new SeriesState(dataset, 0);
}

private SeriesState initializeSubtrahendState(XYDataset dataset, boolean impliedZeroSubtrahend, SeriesState minuendState) {
    if (impliedZeroSubtrahend) {
        return SeriesState.createZeroSubtrahend(minuendState);
    }
    return new SeriesState(dataset, 1);
}

private void fastForwardLeadingTails(XYDataset dataset, boolean impliedZeroSubtrahend, SeriesState minuendState, SeriesState subtrahendState,
                                     LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                                     LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    while (!minuendState.isFastForwardDone() || !subtrahendState.isFastForwardDone()) {
        minuendState.updateCurrentAndNext(dataset, 0);
        if (!impliedZeroSubtrahend) {
            subtrahendState.updateCurrentAndNext(dataset, 1);
        }

        if (minuendState.shouldFastForward(subtrahendState)) {
            minuendState.advance();
            continue;
        }

        if (subtrahendState.shouldFastForward(minuendState)) {
            subtrahendState.advance();
            continue;
        }

        clipInitialPolygon(minuendState, subtrahendState, minuendXs, minuendYs, subtrahendXs, subtrahendYs);
        minuendState.setFastForwardDone(true);
        subtrahendState.setFastForwardDone(true);
    }
}

private void updateSeriesState(XYDataset dataset, boolean impliedZeroSubtrahend, SeriesState minuendState, SeriesState subtrahendState,
                               LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                               LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    if (!minuendState.isDone() && minuendState.shouldUpdate()) {
        minuendState.updateCurrentAndNext(dataset, 0);
        minuendState.addCurrentTo(minuendXs, minuendYs);
    }

    if (!impliedZeroSubtrahend && !subtrahendState.isDone() && subtrahendState.shouldUpdate()) {
        subtrahendState.updateCurrentAndNext(dataset, 1);
        subtrahendState.addCurrentTo(subtrahendXs, subtrahendYs);
    }
}

private Intersection calculateIntersection(SeriesState minuendState, SeriesState subtrahendState) {
    return Intersection.calculate(minuendState, subtrahendState);
}

private void processIntersection(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                 LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                                 LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs,
                                 LinkedList<Double> polygonXs, LinkedList<Double> polygonYs,
                                 Intersection intersection) {
    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);
    polygonXs.add(intersection.getX());
    polygonYs.add(intersection.getY());
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean isPositive = intersection.isPositive();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonXs, polygonYs);

    minuendXs.clear();
    minuendYs.clear();
    subtrahendXs.clear();
    subtrahendYs.clear();
    polygonXs.clear();
    polygonYs.clear();

    polygonXs.add(intersection.getX());
    polygonYs.add(intersection.getY());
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
                             SeriesState minuendState, SeriesState subtrahendState,
                             LinkedList<Double> minuendXs, LinkedList<Double> minuendYs,
                             LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs,
                             LinkedList<Double> polygonXs, LinkedList<Double> polygonYs) {
    minuendState.addFinalPointTo(minuendXs, minuendYs);
    subtrahendState.addFinalPointTo(subtrahendXs, subtrahendYs);

    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean isPositive = subtrahendState.isPositiveComparedTo(minuendState);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonXs, polygonYs);
}