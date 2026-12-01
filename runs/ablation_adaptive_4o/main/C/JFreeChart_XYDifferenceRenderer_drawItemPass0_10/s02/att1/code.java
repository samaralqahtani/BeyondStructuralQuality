protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateCase(dataset, impliedZeroSubtrahend) || areSeriesDisjoint(dataset, impliedZeroSubtrahend)) {
        return;
    }

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);

    fastForwardLeadingTails(dataset, polygonData, impliedZeroSubtrahend);

    while (!polygonData.isMinuendDone() && !polygonData.isSubtrahendDone()) {
        updateMinuend(dataset, polygonData);
        updateSubtrahend(dataset, polygonData, impliedZeroSubtrahend);

        polygonData.resetFastForwardFlags();

        IntersectionResult intersectionResult = checkForIntersection(polygonData);
        if (intersectionResult.isIntersect()) {
            handleIntersection(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData, intersectionResult);
        }

        polygonData.advanceMinuend();
        polygonData.advanceSubtrahend();
    }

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
    PolygonData polygonData = new PolygonData(dataset.getItemCount(0));
    if (impliedZeroSubtrahend) {
        polygonData.initializeZeroSubtrahend(dataset);
    } else {
        polygonData.setSubtrahendItemCount(dataset.getItemCount(1));
    }
    return polygonData;
}

private void fastForwardLeadingTails(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (!polygonData.isFastForwardDone()) {
        polygonData.updateMinuendCoordinates(dataset);
        polygonData.updateSubtrahendCoordinates(dataset, impliedZeroSubtrahend);

        if (polygonData.shouldFastForwardMinuend()) {
            polygonData.fastForwardMinuend();
            continue;
        }

        if (polygonData.shouldFastForwardSubtrahend()) {
            polygonData.fastForwardSubtrahend();
            continue;
        }

        polygonData.clipInitialPolygon();
        polygonData.setFastForwardDone(true);
    }
}

private void updateMinuend(XYDataset dataset, PolygonData polygonData) {
    if (polygonData.shouldUpdateMinuend()) {
        polygonData.updateMinuendCoordinates(dataset);
        polygonData.addMinuendPoint();
    }
}

private void updateSubtrahend(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    if (!impliedZeroSubtrahend && polygonData.shouldUpdateSubtrahend()) {
        polygonData.updateSubtrahendCoordinates(dataset);
        polygonData.addSubtrahendPoint();
    }
}

private IntersectionResult checkForIntersection(PolygonData polygonData) {
    return polygonData.checkForIntersection();
}

private void handleIntersection(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                                ValueAxis rangeAxis, PolygonData polygonData, IntersectionResult intersectionResult) {
    polygonData.createPolygon(intersectionResult);
    boolean isPositive = polygonData.isPositive();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonData.getPolygonXs(),
            polygonData.getPolygonYs());
    polygonData.resetPolygonData(intersectionResult);
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, PolygonData polygonData) {
    polygonData.clipFinalPolygon();
    polygonData.addFinalPoints();
    boolean isPositive = polygonData.isPositive();
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive, polygonData.getPolygonXs(),
            polygonData.getPolygonYs());
}