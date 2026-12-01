public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    if (isAreaTooSmall(area)) {
        return;
    }

    state = prepareRenderingInfo(state, area);

    RectangleInsets insets = getInsets();
    insets.trim(area);

    Rectangle2D dataArea = calculateDataArea(g2, area);
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);

    drawPlotBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    anchor = constrainAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState
            = createCrosshairState(anchor, dataArea);

    boolean foundData = drawPlotContents(g2, dataArea, state, parentState,
            axisStateMap, crosshairState);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    updateAndDrawCrosshairs(g2, dataArea, anchor, crosshairState);
    drawPlotOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW
            || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private PlotRenderingInfo prepareRenderingInfo(PlotRenderingInfo state,
        Rectangle2D area) {

    PlotRenderingInfo result = state;
    if (result == null) {
        result = new PlotRenderingInfo(null);
    }
    result.setPlotArea(area);
    return result;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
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

    CategoryCrosshairState state = new CategoryCrosshairState();
    state.setCrosshairDistance(Double.POSITIVE_INFINITY);
    state.setAnchor(anchor);
    state.setAnchorX(Double.NaN);
    state.setAnchorY(Double.NaN);

    ValueAxis rangeAxis = getRangeAxis();
    if (anchor != null && rangeAxis != null) {
        state.setAnchorY(java2DToRangeValue(anchor, dataArea, rangeAxis,
                getRangeAxisEdge()));
    }

    state.setRowKey(getDomainCrosshairRowKey());
    state.setColumnKey(getDomainCrosshairColumnKey());
    state.setCrosshairY(getRangeCrosshairValue());
    return state;
}

private double java2DToRangeValue(Point2D point, Rectangle2D dataArea,
        ValueAxis axis, RectangleEdge axisEdge) {

    double coordinate;
    if (getOrientation() == PlotOrientation.VERTICAL) {
        coordinate = point.getY();
    }
    else {
        coordinate = point.getX();
    }
    return axis.java2DToValue(coordinate, dataArea, axisEdge);
}

private boolean drawPlotContents(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state, PlotState parentState, Map axisStateMap,
        CategoryCrosshairState crosshairState) {

    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    try {
        drawGridlines(g2, dataArea, parentState, axisStateMap);
        drawMarkers(g2, dataArea, Layer.BACKGROUND);
        return drawDataAndForeground(g2, dataArea, state, crosshairState);
    }
    finally {
        g2.setClip(savedClip);
    }
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea,
        PlotState parentState, Map axisStateMap) {

    drawDomainGridlines(g2, dataArea);

    AxisState rangeAxisState = findRangeAxisState(parentState, axisStateMap);
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState findRangeAxisState(PlotState parentState,
        Map axisStateMap) {

    ValueAxis rangeAxis = getRangeAxis();
    AxisState state = (AxisState) axisStateMap.get(rangeAxis);
    if (state == null && parentState != null) {
        state = (AxisState) parentState.getSharedAxisStates().get(rangeAxis);
    }
    return state;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    int rendererCount = this.renderers.size();

    for (int i = 0; i < rendererCount; i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (int i = 0; i < rendererCount; i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean drawDataAndForeground(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo state,
        CategoryCrosshairState crosshairState) {

    Composite savedComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getForegroundAlpha()));

    try {
        boolean foundData = renderDatasets(g2, dataArea, state,
                crosshairState);
        drawMarkers(g2, dataArea, Layer.FOREGROUND);
        drawAnnotations(g2, dataArea);
        return foundData;
    }
    finally {
        g2.setComposite(savedComposite);
    }
}

private boolean renderDatasets(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state, CategoryCrosshairState crosshairState) {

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

private void updateAndDrawCrosshairs(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, CategoryCrosshairState crosshairState) {

    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);

    updateAndDrawDomainCrosshair(g2, dataArea, crosshairState,
            datasetIndex);
    updateAndDrawRangeCrosshair(g2, dataArea, anchor, crosshairState,
            datasetIndex);
}

private void updateAndDrawDomainCrosshair(Graphics2D g2,
        Rectangle2D dataArea, CategoryCrosshairState crosshairState,
        int datasetIndex) {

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
        Rectangle2D dataArea, Point2D anchor,
        CategoryCrosshairState crosshairState, int datasetIndex) {

    ValueAxis rangeAxis = getRangeAxisForDataset(datasetIndex);
    RectangleEdge rangeAxisEdge = getRangeAxisEdge();

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double value = java2DToRangeValue(anchor, dataArea, rangeAxis,
                rangeAxisEdge);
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

    CategoryItemRenderer renderer = getRenderer();
    if (renderer != null) {
        renderer.drawOutline(g2, this, dataArea);
    }
    else {
        drawOutline(g2, dataArea);
    }
}