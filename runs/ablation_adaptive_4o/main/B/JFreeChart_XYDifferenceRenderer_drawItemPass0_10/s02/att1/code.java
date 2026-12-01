protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, CrosshairState crosshairState) {
    if (!isFirstSeriesAndItem(series, item)) return;

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    if (isDegenerateOrDisjoint(dataset, impliedZeroSubtrahend)) return;

    LinkedList<Double> minuendXs = new LinkedList<>();
    LinkedList<Double> minuendYs = new LinkedList<>();
    LinkedList<Double> subtrahendXs = new LinkedList<>();
    LinkedList<Double> subtrahendYs = new LinkedList<>();
    LinkedList<Double> polygonXs = new LinkedList<>();
    LinkedList<Double> polygonYs = new LinkedList<>();

    PolygonState state = initializePolygonState(dataset, impliedZeroSubtrahend);
    fastForwardThroughLeadingTails(dataset, state, impliedZeroSubtrahend);

    while (!state.isMinuendDone() && !state.isSubtrahendDone()) {
        updateCurrentAndNextPoints(dataset, state, impliedZeroSubtrahend);
        processIntersection(state, polygonXs, polygonYs, minuendXs, minuendYs, subtrahendXs, subtrahendYs);

        advanceState(dataset, state);
    }

    finalizePolygon(dataset, state, polygonXs, polygonYs, minuendXs, minuendYs, subtrahendXs, subtrahendYs);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, state.isPositive(), polygonXs, polygonYs);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) || (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private PolygonState initializePolygonState(XYDataset dataset, boolean impliedZeroSubtrahend) {
    PolygonState state = new PolygonState();
    state.initializeMinuend(dataset);
    if (impliedZeroSubtrahend) {
        state.initializeZeroSubtrahend(dataset);
    } else {
        state.initializeSubtrahend(dataset);
    }
    return state;
}

private void fastForwardThroughLeadingTails(XYDataset dataset, PolygonState state, boolean impliedZeroSubtrahend) {
    while (!state.isFastForwardDone()) {
        state.updateCurrentAndNextPoints(dataset, impliedZeroSubtrahend);
        if (state.shouldFastForwardMinuend()) {
            state.advanceMinuend();
            continue;
        }
        if (state.shouldFastForwardSubtrahend()) {
            state.advanceSubtrahend();
            continue;
        }
        state.clipInitialPolygon();
        state.setFastForwardDone(true);
    }
}

private void updateCurrentAndNextPoints(XYDataset dataset, PolygonState state, boolean impliedZeroSubtrahend) {
    if (!state.isMinuendDone() && state.shouldUpdateMinuend()) {
        state.updateMinuendPoints(dataset);
    }
    if (!impliedZeroSubtrahend && !state.isSubtrahendDone() && state.shouldUpdateSubtrahend()) {
        state.updateSubtrahendPoints(dataset);
    }
}

private void processIntersection(PolygonState state, LinkedList<Double> polygonXs, LinkedList<Double> polygonYs, LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    if (state.checkAndHandleIntersection()) {
        polygonXs.addAll(minuendXs);
        polygonYs.addAll(minuendYs);
        polygonXs.add(state.getIntersectX());
        polygonYs.add(state.getIntersectY());
        Collections.reverse(subtrahendXs);
        Collections.reverse(subtrahendYs);
        polygonXs.addAll(subtrahendXs);
        polygonYs.addAll(subtrahendYs);

        state.resetPolygonState();
        state.addIntersectionToPolygon();
    }
}

private void advanceState(XYDataset dataset, PolygonState state) {
    if (state.shouldAdvanceMinuend()) {
        state.advanceMinuend();
    }
    if (state.shouldAdvanceSubtrahend()) {
        state.advanceSubtrahend();
    }
    state.updateDoneFlags(dataset);
}

private void finalizePolygon(XYDataset dataset, PolygonState state, LinkedList<Double> polygonXs, LinkedList<Double> polygonYs, LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    state.clipFinalPolygon(dataset);
    minuendXs.add(state.getMinuendNextX());
    minuendYs.add(state.getMinuendNextY());
    subtrahendXs.add(state.getSubtrahendNextX());
    subtrahendYs.add(state.getSubtrahendNextY());

    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);
}