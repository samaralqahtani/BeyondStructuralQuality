protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateSeries(dataset, impliedZeroSubtrahend) || areDisjointSeries(dataset, impliedZeroSubtrahend)) {
        return;
    }

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);
    processLeadingTails(dataset, polygonData, impliedZeroSubtrahend);

    while (!polygonData.isMinuendDone() && !polygonData.isSubtrahendDone()) {
        updateCurrentAndNextPoints(dataset, polygonData, impliedZeroSubtrahend);
        handleIntersection(dataset, polygonData, graphics, dataArea, plot, domainAxis, rangeAxis);
        advanceSeries(dataset, polygonData);
    }

    finalizePolygon(dataset, polygonData, graphics, dataArea, plot, domainAxis, rangeAxis);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean isDegenerateSeries(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend);
}

private boolean areDisjointSeries(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return !impliedZeroSubtrahend && areSeriesDisjoint(dataset);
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

private void processLeadingTails(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (!polygonData.isFastForwardDone()) {
        polygonData.updateMinuendPoints(dataset);
        if (impliedZeroSubtrahend) {
            polygonData.updateZeroSubtrahendPoints();
        } else {
            polygonData.updateSubtrahendPoints(dataset);
        }
        polygonData.fastForward();
    }
}

private void updateCurrentAndNextPoints(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    if (!polygonData.isMinuendDone() && polygonData.shouldAdvanceMinuend()) {
        polygonData.updateMinuendPoints(dataset);
    }
    if (!impliedZeroSubtrahend && !polygonData.isSubtrahendDone() && polygonData.shouldAdvanceSubtrahend()) {
        polygonData.updateSubtrahendPoints(dataset);
    }
    polygonData.resetFastForwardFlags();
}

private void handleIntersection(XYDataset dataset, PolygonData polygonData, Graphics2D graphics, Rectangle2D dataArea,
                                XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
    IntersectionResult intersection = polygonData.checkIntersection();
    if (intersection.isIntersecting()) {
        polygonData.createPolygon(intersection, graphics, dataArea, plot, domainAxis, rangeAxis);
    }
}

private void advanceSeries(XYDataset dataset, PolygonData polygonData) {
    polygonData.advanceMinuendIfNeeded(dataset);
    polygonData.advanceSubtrahendIfNeeded(dataset);
}

private void finalizePolygon(XYDataset dataset, PolygonData polygonData, Graphics2D graphics, Rectangle2D dataArea,
                             XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
    polygonData.clipFinalPolygon(dataset);
    polygonData.addFinalPointsToPolygon();
    polygonData.createFinalPolygon(graphics, dataArea, plot, domainAxis, rangeAxis);
}