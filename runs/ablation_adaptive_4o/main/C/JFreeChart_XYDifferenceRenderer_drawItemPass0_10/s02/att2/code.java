protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;

    if (isDegenerateCase(dataset, impliedZeroSubtrahend) || areSeriesDisjoint(dataset, impliedZeroSubtrahend)) {
        return;
    }

    PolygonState state = new PolygonState(dataset, impliedZeroSubtrahend);

    fastForwardLeadingTails(dataset, state);

    while (!state.isMinuendDone() && !state.isSubtrahendDone()) {
        updateMinuend(dataset, state);
        updateSubtrahend(dataset, state);

        state.resetFastForwardFlags();

        if (state.checkForIntersection()) {
            handleIntersection(graphics, dataArea, plot, domainAxis, rangeAxis, state);
        }

        state.advanceMinuend();
        state.advanceSubtrahend();
    }

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, state);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isDegenerateCase(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend);
}

private boolean areSeriesDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return !impliedZeroSubtrahend && areSeriesDisjoint(dataset);
}

private void fastForwardLeadingTails(XYDataset dataset, PolygonState state) {
    while (!state.isFastForwardDone()) {
        state.updateMinuendCoordinates(dataset);
        state.updateSubtrahendCoordinates(dataset);

        if (state.shouldFastForwardMinuend()) {
            state.fastForwardMinuend();
            continue;
        }

        if (state.shouldFastForwardSubtrahend()) {
            state.fastForwardSubtrahend();
            continue;
        }

        state.clipInitialPolygon();
        state.setFastForwardDone(true);
    }
}

private void updateMinuend(XYDataset dataset, PolygonState state) {
    if (state.shouldUpdateMinuend()) {
        state.updateMinuendCoordinates(dataset);
        state.addMinuendPoint();
    }
}

private void updateSubtrahend(XYDataset dataset, PolygonState state) {
    if (state.shouldUpdateSubtrahend()) {
        state.updateSubtrahendCoordinates(dataset);
        state.addSubtrahendPoint();
    }
}

private void handleIntersection(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                                ValueAxis rangeAxis, PolygonState state) {
    state.createPolygonFromIntersection();
    boolean isPositive = state.isPolygonPositive();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, state.getPolygonXs(), state.getPolygonYs());
    state.resetPolygonData();
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, PolygonState state) {
    state.clipFinalPolygon();
    state.addFinalPoints();
    boolean isPositive = state.isPolygonPositive();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, state.getPolygonXs(), state.getPolygonYs());
}