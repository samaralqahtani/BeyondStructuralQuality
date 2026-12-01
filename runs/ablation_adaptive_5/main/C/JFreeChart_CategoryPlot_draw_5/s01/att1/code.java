public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    if (!isDrawableArea(area)) {
        return;
    }

    if (state == null) {
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);

    getInsets().trim(area);

    Rectangle2D dataArea = createDataArea(g2, area);
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);

    drawPlotBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    anchor = constrainAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState
            = createCrosshairState(anchor, dataArea);

    boolean foundData = drawDataArea(g2, dataArea, state, parentState,
            axisStateMap, crosshairState);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    updateAndDrawCrosshairs(g2, dataArea, anchor, crosshairState);
    drawPlotOutline(g2, dataArea);
}

private boolean isDrawableArea(Rectangle2D area) {
    return area.getWidth() > MINIMUM_WIDTH_TO_DRAW
            && area.getHeight() > MINIMUM_HEIGHT_TO_DRAW;
}

private Rectangle2D createDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void drawPlotBackground(Graphics2D g2, Rectangle2D dataArea) {
    CategoryItemRenderer renderer = getRenderer();
    if (renderer != null) {
        renderer.drawBackground(g2, this, dataArea);
    }
    else {
        drawBackground(g2, dataArea);
    }
}

private Point2D constrainAnchor(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && !dataArea.contains(anchor)) {
        return ShapeUtilities.getPointInRectangle(anchor.getX(),
                anchor.getY(), dataArea);
    }
    return anchor;
}

private CategoryCrosshairState createCrosshairState(Point2D anchor,
        Rectangle2D dataArea) {

    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);

    ValueAxis rangeAxis = getRangeAxis();
    if (anchor != null && rangeAxis != null) {
        crosshairState.setAnchorY(java2DToRangeValue(
                rangeAxis, anchor, dataArea));
    }

    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private double java2DToRangeValue(ValueAxis axis, Point2D point,
        Rectangle2D dataArea) {

    double coordinate;
    if (getOrientation() == PlotOrientation.VERTICAL) {
        coordinate = point.getY();
    }
    else {
        coordinate = point.getX();
    }
    return axis.java2DToValue(coordinate, dataArea, getRangeAxisEdge());
}

private boolean drawDataArea(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state, PlotState parentState, Map axisStateMap,
        CategoryCrosshairState crosshairState) {

    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    Composite savedComposite = null;
    try {
        drawDomainGridlines(g2, dataArea);
        drawRangeGridlinesAndBaseline(
                g2, dataArea, parentState, axisStateMap);
        drawMarkers(g2, dataArea, Layer.BACKGROUND);

        savedComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        boolean foundData = renderDatasets(
                g2, dataArea, state, crosshairState);
        drawMarkers(g2, dataArea, Layer.FOREGROUND);
        drawAnnotations(g2, dataArea);
        return foundData;
    }
    finally {
        g2.setClip(savedClip);
        if (savedComposite != null) {
            g2.setComposite(savedComposite);
        }
    }
}

private void drawRangeGridlinesAndBaseline(Graphics2D g2,
        Rectangle2D dataArea, PlotState parentState, Map axisStateMap) {

    AxisState rangeAxisState = findRangeAxisState(
            parentState, axisStateMap);
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState findRangeAxisState(PlotState parentState,
        Map axisStateMap) {

    ValueAxis rangeAxis = getRangeAxis();
    AxisState rangeAxisState = (AxisState) axisStateMap.get(rangeAxis);
    if (rangeAxisState == null && parentState != null) {
        rangeAxisState = (AxisState) parentState.getSharedAxisStates()
                .get(rangeAxis);
    }
    return rangeAxisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea,
        Layer layer) {

    int rendererCount = this.renderers.size();
    int i;
    for (i = 0; i < rendererCount; i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (i = 0; i < rendererCount; i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderDatasets(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state,
        CategoryCrosshairState crosshairState) {

    boolean foundData = false;
    int datasetCount = this.datasets.size();

    if (getDatasetRenderingOrder() == DatasetRenderingOrder.FORWARD) {
        for (int i = 0; i < datasetCount; i++) {
            foundData = render(g2, dataArea, i, state, crosshairState)
                    || foundData;
        }
    }
    else {
        for (int i = datasetCount - 1; i >= 0; i--) {
            foundData = render(g2, dataArea, i, state, crosshairState)
                    || foundData;
        }
    }
    return foundData;
}

private void updateAndDrawCrosshairs(Graphics2D g2,
        Rectangle2D dataArea, Point2D anchor,
        CategoryCrosshairState crosshairState) {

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
        drawDomainCrosshair(g2, dataArea, this.orientation,
                datasetIndex, rowKey, columnKey,
                getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void updateAndDrawRangeCrosshair(Graphics2D g2,
        Rectangle2D dataArea, Point2D anchor, int datasetIndex,
        CategoryCrosshairState crosshairState) {

    ValueAxis rangeAxis = getRangeAxisForDataset(datasetIndex);

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        crosshairState.setCrosshairY(
                java2DToRangeValue(rangeAxis, anchor, dataArea));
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

    CategoryItemRenderer renderer = getRenderer();
    if (renderer != null) {
        renderer.drawOutline(g2, this, dataArea);
    }
    else {
        drawOutline(g2, dataArea);
    }
}