public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    if (isAreaTooSmall(area)) {
        return;
    }

    if (info != null) {
        info.setPlotArea(area);
    }

    Rectangle2D dataArea = createDataArea(g2, area, info);
    drawBackground(g2, dataArea);

    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    Point2D validAnchor = getValidAnchor(anchor, dataArea);
    CrosshairState crosshairState = createCrosshairState(
            validAnchor, dataArea);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    try {
        g2.clip(dataArea);
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        drawPlotContents(g2, dataArea, validAnchor, parentState,
                axisStateMap, info, crosshairState);
    }
    finally {
        g2.setClip(originalClip);
        g2.setComposite(originalComposite);
    }

    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW
            || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private Rectangle2D createDataArea(Graphics2D g2, Rectangle2D area,
        PlotRenderingInfo info) {

    getInsets().trim(area);

    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);

    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
    return dataArea;
}

private Point2D getValidAnchor(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && dataArea.contains(anchor)) {
        return anchor;
    }
    return null;
}

private CrosshairState createCrosshairState(Point2D anchor,
        Rectangle2D dataArea) {

    CrosshairState state = new CrosshairState();
    state.setCrosshairDistance(Double.POSITIVE_INFINITY);
    state.setAnchor(anchor);
    state.setAnchorX(Double.NaN);
    state.setAnchorY(Double.NaN);

    if (anchor != null) {
        setCrosshairAnchorValues(state, anchor, dataArea);
    }

    state.setCrosshairX(getDomainCrosshairValue());
    state.setCrosshairY(getRangeCrosshairValue());
    return state;
}

private void setCrosshairAnchorValues(CrosshairState state, Point2D anchor,
        Rectangle2D dataArea) {

    PlotOrientation orientation = getOrientation();
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double coordinate = orientation == PlotOrientation.VERTICAL
                ? anchor.getX() : anchor.getY();
        state.setAnchorX(domainAxis.java2DToValue(
                coordinate, dataArea, getDomainAxisEdge()));
    }

    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double coordinate = orientation == PlotOrientation.VERTICAL
                ? anchor.getY() : anchor.getX();
        state.setAnchorY(rangeAxis.java2DToValue(
                coordinate, dataArea, getRangeAxisEdge()));
    }
}

private void drawPlotContents(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotState parentState, Map axisStateMap,
        PlotRenderingInfo info, CrosshairState crosshairState) {

    drawAxisBandsAndGridlines(g2, dataArea, parentState, axisStateMap);
    drawRendererMarkers(g2, dataArea, Layer.BACKGROUND);

    boolean foundData = drawDatasetsAndRendererAnnotations(
            g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, anchor, crosshairState);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawRendererMarkers(g2, dataArea, Layer.FOREGROUND);
    drawAnnotations(g2, dataArea, info);
}

private void drawAxisBandsAndGridlines(Graphics2D g2,
        Rectangle2D dataArea, PlotState parentState, Map axisStateMap) {

    AxisState domainState = getAxisState(
            getDomainAxis(), axisStateMap, parentState);
    AxisState rangeState = getAxisState(
            getRangeAxis(), axisStateMap, parentState);

    if (domainState != null) {
        drawDomainTickBands(g2, dataArea, domainState.getTicks());
    }
    if (rangeState != null) {
        drawRangeTickBands(g2, dataArea, rangeState.getTicks());
    }
    if (domainState != null) {
        drawDomainGridlines(g2, dataArea, domainState.getTicks());
        drawZeroDomainBaseline(g2, dataArea);
    }
    if (rangeState != null) {
        drawRangeGridlines(g2, dataArea, rangeState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState getAxisState(ValueAxis axis, Map axisStateMap,
        PlotState parentState) {

    AxisState state = (AxisState) axisStateMap.get(axis);
    if (state == null && parentState != null) {
        state = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return state;
}

private void drawRendererMarkers(Graphics2D g2, Rectangle2D dataArea,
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

private boolean drawDatasetsAndRendererAnnotations(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info,
        CrosshairState crosshairState) {

    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        drawRendererAnnotations(g2, dataArea, info,
                Layer.BACKGROUND, false);
        boolean foundData = renderDatasets(
                g2, dataArea, info, crosshairState, false);
        drawRendererAnnotations(g2, dataArea, info,
                Layer.FOREGROUND, false);
        return foundData;
    }

    if (order == DatasetRenderingOrder.REVERSE) {
        drawRendererAnnotations(g2, dataArea, info,
                Layer.BACKGROUND, true);
        boolean foundData = renderDatasets(
                g2, dataArea, info, crosshairState, true);
        drawRendererAnnotations(g2, dataArea, info,
                Layer.FOREGROUND, true);
        return foundData;
    }

    return false;
}

private void drawRendererAnnotations(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, Layer layer, boolean reverse) {

    int rendererCount = this.renderers.size();
    int datasetCount = getDatasetCount();
    int index = reverse ? rendererCount - 1 : 0;
    int limit = reverse ? -1 : rendererCount;
    int increment = reverse ? -1 : 1;

    for (; index != limit; index += increment) {
        if (reverse && index >= datasetCount) {
            continue;
        }

        XYItemRenderer renderer = getRenderer(index);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(index);
            ValueAxis rangeAxis = getRangeAxisForDataset(index);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    layer, info);
        }
    }
}

private boolean renderDatasets(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState,
        boolean reverse) {

    int datasetCount = getDatasetCount();
    int index = reverse ? datasetCount - 1 : 0;
    int limit = reverse ? -1 : datasetCount;
    int increment = reverse ? -1 : 1;
    boolean foundData = false;

    for (; index != limit; index += increment) {
        if (render(g2, dataArea, index, info, crosshairState)) {
            foundData = true;
        }
    }
    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, CrosshairState crosshairState) {

    PlotOrientation orientation = getOrientation();
    drawDomainCrosshair(g2, dataArea, anchor, orientation, crosshairState);
    drawRangeCrosshair(g2, dataArea, anchor, orientation, crosshairState);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotOrientation orientation,
        CrosshairState crosshairState) {

    int axisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis axis = getDomainAxis(axisIndex);
    RectangleEdge edge = getDomainAxisEdge(axisIndex);

    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double coordinate = orientation == PlotOrientation.VERTICAL
                ? anchor.getX() : anchor.getY();
        crosshairState.setCrosshairX(
                axis.java2DToValue(coordinate, dataArea, edge));
    }

    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, orientation,
                getDomainCrosshairValue(), axis,
                getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotOrientation orientation,
        CrosshairState crosshairState) {

    int axisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis axis = getRangeAxis(axisIndex);
    RectangleEdge edge = getRangeAxisEdge(axisIndex);

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double coordinate = orientation == PlotOrientation.VERTICAL
                ? anchor.getY() : anchor.getX();
        crosshairState.setCrosshairY(
                axis.java2DToValue(coordinate, dataArea, edge));
    }

    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, orientation,
                getRangeCrosshairValue(), axis,
                getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}