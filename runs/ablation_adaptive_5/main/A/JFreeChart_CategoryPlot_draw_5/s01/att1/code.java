public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    if (isTooSmallToDraw(area)) {
        return;
    }

    PlotRenderingInfo renderingInfo = prepareRenderingInfo(area, state);
    Rectangle2D dataArea = calculateDataArea(g2, area, renderingInfo);

    drawPlotBackground(g2, dataArea);

    Map axisStates = drawAxes(g2, area, dataArea, renderingInfo);
    Point2D constrainedAnchor = constrainAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState
            = createCrosshairState(constrainedAnchor, dataArea);

    boolean foundData = drawPlotContent(g2, dataArea, parentState,
            renderingInfo, axisStates, crosshairState);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    updateAndDrawCrosshairs(g2, dataArea, constrainedAnchor, crosshairState);
    drawPlotOutline(g2, dataArea);
}

private boolean isTooSmallToDraw(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW
            || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private PlotRenderingInfo prepareRenderingInfo(Rectangle2D area,
        PlotRenderingInfo state) {

    PlotRenderingInfo renderingInfo = state;
    if (renderingInfo == null) {
        renderingInfo = new PlotRenderingInfo(null);
    }
    renderingInfo.setPlotArea(area);
    return renderingInfo;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area,
        PlotRenderingInfo state) {

    getInsets().trim(area);

    AxisSpace axisSpace = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = axisSpace.shrink(area, null);
    this.axisOffset.trim(dataArea);

    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);
    return dataArea;
}

private void drawPlotBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
    }
}

private Point2D constrainAnchor(Point2D anchor, Rectangle2D dataArea) {
    if (anchor == null || dataArea.contains(anchor)) {
        return anchor;
    }
    return ShapeUtilities.getPointInRectangle(
            anchor.getX(), anchor.getY(), dataArea);
}

private CategoryCrosshairState createCrosshairState(Point2D anchor,
        Rectangle2D dataArea) {

    CategoryCrosshairState state = new CategoryCrosshairState();
    state.setCrosshairDistance(Double.POSITIVE_INFINITY);
    state.setAnchor(anchor);
    state.setAnchorX(Double.NaN);
    state.setAnchorY(calculateAnchorRangeValue(anchor, dataArea));
    state.setRowKey(getDomainCrosshairRowKey());
    state.setColumnKey(getDomainCrosshairColumnKey());
    state.setCrosshairY(getRangeCrosshairValue());
    return state;
}

private double calculateAnchorRangeValue(Point2D anchor,
        Rectangle2D dataArea) {

    ValueAxis rangeAxis = getRangeAxis();
    if (anchor == null || rangeAxis == null) {
        return Double.NaN;
    }

    double coordinate = getOrientation() == PlotOrientation.VERTICAL
            ? anchor.getY() : anchor.getX();
    return rangeAxis.java2DToValue(
            coordinate, dataArea, getRangeAxisEdge());
}

private boolean drawPlotContent(Graphics2D g2, Rectangle2D dataArea,
        PlotState parentState, PlotRenderingInfo renderingInfo,
        Map axisStates, CategoryCrosshairState crosshairState) {

    Shape savedClip = g2.getClip();
    Composite savedComposite = g2.getComposite();

    try {
        g2.clip(dataArea);

        drawGridlines(g2, dataArea, parentState, axisStates);
        drawMarkers(g2, dataArea, Layer.BACKGROUND);

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        boolean foundData = renderDatasets(
                g2, dataArea, renderingInfo, crosshairState);

        drawMarkers(g2, dataArea, Layer.FOREGROUND);
        drawAnnotations(g2, dataArea);
        return foundData;
    } finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
    }
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea,
        PlotState parentState, Map axisStates) {

    drawDomainGridlines(g2, dataArea);

    AxisState rangeAxisState = findRangeAxisState(axisStates, parentState);
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState findRangeAxisState(Map axisStates,
        PlotState parentState) {

    ValueAxis rangeAxis = getRangeAxis();
    AxisState axisState = (AxisState) axisStates.get(rangeAxis);

    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates()
                .get(rangeAxis);
    }
    return axisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea,
        Layer layer) {

    for (int rendererIndex = 0;
            rendererIndex < this.renderers.size(); rendererIndex++) {
        drawDomainMarkers(g2, dataArea, rendererIndex, layer);
    }

    for (int rendererIndex = 0;
            rendererIndex < this.renderers.size(); rendererIndex++) {
        drawRangeMarkers(g2, dataArea, rendererIndex, layer);
    }
}

private boolean renderDatasets(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state, CategoryCrosshairState crosshairState) {

    boolean foundData = false;

    if (getDatasetRenderingOrder() == DatasetRenderingOrder.FORWARD) {
        for (int datasetIndex = 0;
                datasetIndex < this.datasets.size(); datasetIndex++) {
            foundData = render(g2, dataArea, datasetIndex, state,
                    crosshairState) || foundData;
        }
    } else {
        for (int datasetIndex = this.datasets.size() - 1;
                datasetIndex >= 0; datasetIndex--) {
            foundData = render(g2, dataArea, datasetIndex, state,
                    crosshairState) || foundData;
        }
    }

    return foundData;
}

private void updateAndDrawCrosshairs(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, CategoryCrosshairState crosshairState) {

    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);

    updateAndDrawDomainCrosshair(
            g2, dataArea, datasetIndex, crosshairState);
    updateAndDrawRangeCrosshair(
            g2, dataArea, anchor, datasetIndex, crosshairState);
}

private void updateAndDrawDomainCrosshair(Graphics2D g2,
        Rectangle2D dataArea, int datasetIndex,
        CategoryCrosshairState crosshairState) {

    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();

    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);

    if (isDomainCrosshairVisible() && columnKey != null) {
        drawDomainCrosshair(g2, dataArea, this.orientation, datasetIndex,
                rowKey, columnKey, getDomainCrosshairStroke(),
                getDomainCrosshairPaint());
    }
}

private void updateAndDrawRangeCrosshair(Graphics2D g2,
        Rectangle2D dataArea, Point2D anchor, int datasetIndex,
        CategoryCrosshairState crosshairState) {

    ValueAxis rangeAxis = getRangeAxisForDataset(datasetIndex);
    RectangleEdge rangeAxisEdge = getRangeAxisEdge();

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double coordinate = getOrientation() == PlotOrientation.VERTICAL
                ? anchor.getY() : anchor.getX();
        double value = rangeAxis.java2DToValue(
                coordinate, dataArea, rangeAxisEdge);
        crosshairState.setCrosshairY(value);
    }

    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);

    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(),
                getRangeCrosshairValue(), rangeAxis,
                getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void drawPlotOutline(Graphics2D g2, Rectangle2D dataArea) {
    if (!isOutlineVisible()) {
        return;
    }

    if (getRenderer() != null) {
        getRenderer().drawOutline(g2, this, dataArea);
    } else {
        drawOutline(g2, dataArea);
    }
}