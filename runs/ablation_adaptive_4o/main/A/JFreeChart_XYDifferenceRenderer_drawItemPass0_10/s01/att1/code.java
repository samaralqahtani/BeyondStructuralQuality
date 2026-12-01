protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) return;

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateCase(dataset, impliedZeroSubtrahend) || areSeriesDisjoint(dataset, impliedZeroSubtrahend)) return;

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);

    fastForwardThroughLeadingTails(dataset, polygonData, impliedZeroSubtrahend);

    while (!polygonData.isMinuendDone() && !polygonData.isSubtrahendDone()) {
        updateMinuendState(dataset, polygonData);
        updateSubtrahendState(dataset, polygonData, impliedZeroSubtrahend);

        polygonData.resetFastForwardFlags();

        IntersectionResult intersectionResult = checkForIntersection(polygonData);
        if (intersectionResult.isIntersect()) {
            handleIntersection(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData, intersectionResult);
        }

        advanceMinuendAndSubtrahend(polygonData);
    }

    handleFinalPolygonClipping(dataset, polygonData);

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean isDegenerateCase(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend);
}

private boolean areSeriesDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return !impliedZeroSubtrahend && areSeriesDisjoint(dataset);
}

private PolygonData initializePolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
    PolygonData polygonData = new PolygonData(dataset.getItemCount(0), impliedZeroSubtrahend);
    if (impliedZeroSubtrahend) {
        polygonData.initializeZeroSubtrahend(dataset);
    } else {
        polygonData.setSubtrahendItemCount(dataset.getItemCount(1));
    }
    return polygonData;
}

private void fastForwardThroughLeadingTails(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (!polygonData.isFastForwardDone()) {
        polygonData.updateMinuendCoordinates(dataset);
        polygonData.updateSubtrahendCoordinates(dataset, impliedZeroSubtrahend);

        if (polygonData.shouldFastForwardMinuend()) {
            polygonData.incrementMinuendItem();
            continue;
        }

        if (polygonData.shouldFastForwardSubtrahend()) {
            polygonData.incrementSubtrahendItem();
            continue;
        }

        polygonData.handleInitialPolygonClipping();
        polygonData.markFastForwardDone();
    }
}

private void updateMinuendState(XYDataset dataset, PolygonData polygonData) {
    if (polygonData.shouldUpdateMinuend()) {
        polygonData.updateMinuendCoordinates(dataset);
        polygonData.addMinuendPointToPolygon();
    }
}

private void updateSubtrahendState(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    if (!impliedZeroSubtrahend && polygonData.shouldUpdateSubtrahend()) {
        polygonData.updateSubtrahendCoordinates(dataset);
        polygonData.addSubtrahendPointToPolygon();
    }
}

private IntersectionResult checkForIntersection(PolygonData polygonData) {
    return polygonData.checkForIntersection();
}

private void handleIntersection(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                                ValueAxis rangeAxis, PolygonData polygonData, IntersectionResult intersectionResult) {
    polygonData.handleIntersection(intersectionResult);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositive(),
            polygonData.getPolygonXs(), polygonData.getPolygonYs());
    polygonData.resetPolygon();
}

private void advanceMinuendAndSubtrahend(PolygonData polygonData) {
    polygonData.advanceMinuend();
    polygonData.advanceSubtrahend();
}

private void handleFinalPolygonClipping(XYDataset dataset, PolygonData polygonData) {
    polygonData.handleFinalPolygonClipping(dataset);
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, PolygonData polygonData) {
    polygonData.finalizePolygon();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositive(),
            polygonData.getPolygonXs(), polygonData.getPolygonYs());
}