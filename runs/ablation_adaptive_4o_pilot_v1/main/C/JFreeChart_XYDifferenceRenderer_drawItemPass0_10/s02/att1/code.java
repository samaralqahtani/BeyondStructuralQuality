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

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);
    if (polygonData == null) {
        return;
    }

    processLeadingTails(dataset, polygonData, impliedZeroSubtrahend);

    while (!polygonData.isMinuendDone() && !polygonData.isSubtrahendDone()) {
        updatePolygonData(dataset, polygonData, impliedZeroSubtrahend);
        if (polygonData.isIntersect()) {
            createPolygonFromIntersection(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData);
        }
        polygonData.advanceIndices();
    }

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData);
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

private PolygonData initializePolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
    PolygonData polygonData = new PolygonData(dataset, impliedZeroSubtrahend);
    if (impliedZeroSubtrahend) {
        polygonData.initializeZeroSubtrahend();
    }
    return polygonData;
}

private void processLeadingTails(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (!polygonData.isFastForwardDone()) {
        polygonData.updateCurrentAndNextPoints(dataset, impliedZeroSubtrahend);
        polygonData.fastForwardIfNeeded();
    }
}

private void updatePolygonData(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    polygonData.updateCurrentAndNextPoints(dataset, impliedZeroSubtrahend);
    polygonData.checkForIntersection();
}

private void createPolygonFromIntersection(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot,
                                           ValueAxis domainAxis, ValueAxis rangeAxis, PolygonData polygonData) {
    polygonData.addPointsToPolygon();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositive(),
                  polygonData.getPolygonXs(), polygonData.getPolygonYs());
    polygonData.resetPolygonData();
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, PolygonData polygonData) {
    polygonData.finalizePolygon();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositive(),
                  polygonData.getPolygonXs(), polygonData.getPolygonYs());
}