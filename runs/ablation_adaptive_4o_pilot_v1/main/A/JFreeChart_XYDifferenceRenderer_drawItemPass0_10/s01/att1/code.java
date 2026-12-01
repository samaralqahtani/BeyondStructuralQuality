protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isValidSeriesAndItem(series, item)) return;

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateOrDisjoint(dataset, impliedZeroSubtrahend)) return;

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);
    fastForwardThroughLeadingTails(dataset, polygonData, impliedZeroSubtrahend);

    while (!polygonData.isMinuendDone() && !polygonData.isSubtrahendDone()) {
        updateMinuendAndSubtrahend(dataset, polygonData, impliedZeroSubtrahend);
        if (polygonData.checkAndHandleIntersection()) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositivePolygon(),
                    polygonData.getPolygonXs(), polygonData.getPolygonYs());
            polygonData.resetPolygonData();
        }
        polygonData.advanceMinuendAndSubtrahend();
    }

    handleFinalPolygonClipping(dataset, polygonData);
    createFinalPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData);
}

private boolean isValidSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) ||
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private PolygonData initializePolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
    PolygonData polygonData = new PolygonData();
    polygonData.initializeMinuend(dataset);
    if (impliedZeroSubtrahend) {
        polygonData.initializeZeroSubtrahend(dataset);
    } else {
        polygonData.initializeSubtrahend(dataset);
    }
    return polygonData;
}

private void fastForwardThroughLeadingTails(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (!polygonData.isFastForwardDone()) {
        polygonData.updateCurrentAndNextPoints(dataset, impliedZeroSubtrahend);
        if (polygonData.shouldFastForwardMinuend()) {
            polygonData.fastForwardMinuend();
        } else if (polygonData.shouldFastForwardSubtrahend()) {
            polygonData.fastForwardSubtrahend();
        } else {
            polygonData.handleInitialPolygonClipping();
            polygonData.setFastForwardDone(true);
        }
    }
}

private void updateMinuendAndSubtrahend(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    polygonData.updateMinuend(dataset);
    if (!impliedZeroSubtrahend) {
        polygonData.updateSubtrahend(dataset);
    }
}

private void handleFinalPolygonClipping(XYDataset dataset, PolygonData polygonData) {
    polygonData.handleFinalClipping(dataset);
}

private void createFinalPolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                                ValueAxis rangeAxis, PolygonData polygonData) {
    polygonData.addFinalPointsToPolygon();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositivePolygon(),
            polygonData.getPolygonXs(), polygonData.getPolygonYs());
}