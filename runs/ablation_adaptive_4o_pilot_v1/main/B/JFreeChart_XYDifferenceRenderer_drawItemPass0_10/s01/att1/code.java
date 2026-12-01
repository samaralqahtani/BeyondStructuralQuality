protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstItem(series, item) || isDegenerateOrDisjoint(dataset)) {
        return;
    }

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    PolygonState polygonState = initializePolygonState(dataset, impliedZeroSubtrahend);

    fastForwardLeadingTails(dataset, polygonState, impliedZeroSubtrahend);

    while (!polygonState.isMinuendDone() && !polygonState.isSubtrahendDone()) {
        updateCurrentAndNextPoints(dataset, polygonState, impliedZeroSubtrahend);

        if (polygonState.checkAndHandleIntersection()) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonState.isPositive(),
                    polygonState.getPolygonXs(), polygonState.getPolygonYs());
            polygonState.resetPolygonState();
        }

        polygonState.advanceIndices();
    }

    handleFinalPolygonClipping(dataset, polygonState);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonState.isPositive(),
            polygonState.getPolygonXs(), polygonState.getPolygonYs());
}

private boolean isFirstItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset) {
    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) ||
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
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

private void fastForwardLeadingTails(XYDataset dataset, PolygonState state, boolean impliedZeroSubtrahend) {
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
    state.updateMinuendPoints(dataset);
    if (!impliedZeroSubtrahend) {
        state.updateSubtrahendPoints(dataset);
    }
}

private void handleFinalPolygonClipping(XYDataset dataset, PolygonState state) {
    state.clipFinalPolygon(dataset);
    state.addFinalPointsToPolygon();
}