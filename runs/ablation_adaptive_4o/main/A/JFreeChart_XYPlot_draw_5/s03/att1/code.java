public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) return;

    initializePlotArea(area, info);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    setupCrosshairState(anchor, dataArea);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    setupGraphics(g2, dataArea);

    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    drawGridlinesAndTickBands(g2, dataArea, axisStateMap, parentState);

    drawMarkersAndAnnotations(g2, dataArea, info, DatasetRenderingOrder.FORWARD);
    drawMarkersAndAnnotations(g2, dataArea, info, DatasetRenderingOrder.REVERSE);

    handleCrosshairs(g2, dataArea, anchor, axisStateMap);

    if (!renderDataItems(g2, dataArea, info)) {
        drawNoDataMessage(g2, dataArea);
    }

    drawForegroundMarkers(g2, dataArea);
    drawAnnotations(g2, dataArea, info);

    restoreGraphics(g2, originalClip, originalComposite);
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private void initializePlotArea(Rectangle2D area, PlotRenderingInfo info) {
    if (info != null) info.setPlotArea(area);
    getInsets().trim(area);
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void setupCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor != null && dataArea.contains(anchor) ? anchor : null);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    updateCrosshairStateWithAxes(crosshairState, anchor, dataArea);
}

private void updateCrosshairStateWithAxes(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    if (anchor == null) return;

    PlotOrientation orient = getOrientation();
    ValueAxis domainAxis = getDomainAxis();
    ValueAxis rangeAxis = getRangeAxis();

    if (domainAxis != null) {
        double x = orient == PlotOrientation.VERTICAL
                ? domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge())
                : domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
        crosshairState.setAnchorX(x);
    }

    if (rangeAxis != null) {
        double y = orient == PlotOrientation.VERTICAL
                ? rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge())
                : rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
        crosshairState.setAnchorY(y);
    }
}

private void setupGraphics(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private void drawGridlinesAndTickBands(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {
    AxisState domainAxisState = getAxisState(axisStateMap, getDomainAxis(), parentState);
    AxisState rangeAxisState = getAxisState(axisStateMap, getRangeAxis(), parentState);

    if (domainAxisState != null) {
        drawDomainTickBands(g2, dataArea, domainAxisState.getTicks());
        drawDomainGridlines(g2, dataArea, domainAxisState.getTicks());
        drawZeroDomainBaseline(g2, dataArea);
    }

    if (rangeAxisState != null) {
        drawRangeTickBands(g2, dataArea, rangeAxisState.getTicks());
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState getAxisState(Map axisStateMap, ValueAxis axis, PlotState parentState) {
    AxisState axisState = (AxisState) axisStateMap.get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawMarkersAndAnnotations(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, DatasetRenderingOrder order) {
    int rendererCount = this.renderers.size();
    if (order == DatasetRenderingOrder.FORWARD) {
        drawAnnotationsAndMarkers(g2, dataArea, info, 0, rendererCount, 1);
    } else {
        drawAnnotationsAndMarkers(g2, dataArea, info, rendererCount - 1, -1, -1);
    }
}

private void drawAnnotationsAndMarkers(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, int start, int end, int step) {
    for (int i = start; i != end; i += step) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
        }
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info) {
    boolean foundData = false;
    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, new CrosshairState()) || foundData;
    }
    return foundData;
}

private void handleCrosshairs(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, Map axisStateMap) {
    handleDomainCrosshair(g2, dataArea, anchor, axisStateMap);
    handleRangeCrosshair(g2, dataArea, anchor, axisStateMap);
}

private void handleDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, Map axisStateMap) {
    int xAxisIndex = new CrosshairState().getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);

    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx = getOrientation() == PlotOrientation.VERTICAL
                ? xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge)
                : xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);
        setDomainCrosshairValue(xx, false);
    }

    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), getDomainCrosshairValue(), xAxis, getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void handleRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, Map axisStateMap) {
    int yAxisIndex = new CrosshairState().getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = getOrientation() == PlotOrientation.VERTICAL
                ? yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge)
                : yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
        setRangeCrosshairValue(yy, false);
    }

    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), yAxis, getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void drawForegroundMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
}

private void restoreGraphics(Graphics2D g2, Shape originalClip, Composite originalComposite) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
}