public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) return;

    initializePlotArea(area, info);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    setupCrosshairState(anchor, dataArea);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    setupGraphics(g2, dataArea);

    Map<Axis, AxisState> axisStateMap = drawAxesAndBackground(g2, area, dataArea, info, parentState);
    drawGridlinesAndTickBands(g2, dataArea, axisStateMap, parentState);

    drawMarkers(g2, dataArea, Layer.BACKGROUND);
    boolean foundData = renderDataAndAnnotations(g2, dataArea, info);

    drawCrosshairs(g2, dataArea, anchor);
    if (!foundData) drawNoDataMessage(g2, dataArea);

    drawMarkers(g2, dataArea, Layer.FOREGROUND);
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
    updateCrosshairState(crosshairState, anchor, dataArea);
}

private void updateCrosshairState(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    if (anchor == null) return;

    PlotOrientation orient = getOrientation();
    crosshairState.setAnchorX(getAxisValue(getDomainAxis(), anchor, dataArea, orient, true));
    crosshairState.setAnchorY(getAxisValue(getRangeAxis(), anchor, dataArea, orient, false));
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
}

private double getAxisValue(ValueAxis axis, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient, boolean isDomain) {
    if (axis == null) return Double.NaN;
    return orient == PlotOrientation.VERTICAL
            ? axis.java2DToValue(isDomain ? anchor.getX() : anchor.getY(), dataArea, isDomain ? getDomainAxisEdge() : getRangeAxisEdge())
            : axis.java2DToValue(isDomain ? anchor.getY() : anchor.getX(), dataArea, isDomain ? getDomainAxisEdge() : getRangeAxisEdge());
}

private void setupGraphics(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private Map<Axis, AxisState> drawAxesAndBackground(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info, PlotState parentState) {
    drawBackground(g2, dataArea);
    return drawAxes(g2, area, dataArea, info);
}

private void drawGridlinesAndTickBands(Graphics2D g2, Rectangle2D dataArea, Map<Axis, AxisState> axisStateMap, PlotState parentState) {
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

private AxisState getAxisState(Map<Axis, AxisState> axisStateMap, ValueAxis axis, PlotState parentState) {
    AxisState axisState = axisStateMap.get(axis);
    if (axisState == null && parentState != null) {
        axisState = parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderDataAndAnnotations(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    int rendererCount = this.renderers.size();

    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderAnnotationsAndData(g2, dataArea, info, rendererCount, 0, 1);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderAnnotationsAndData(g2, dataArea, info, rendererCount - 1, -1, -1);
    }

    return foundData;
}

private boolean renderAnnotationsAndData(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, int start, int end, int step) {
    boolean foundData = false;

    for (int i = start; i != end; i += step) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
        }
    }

    for (int i = start; i != end; i += step) {
        foundData = render(g2, dataArea, i, info, new CrosshairState()) || foundData;
    }

    for (int i = start; i != end; i += step) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
        }
    }

    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, Point2D anchor) {
    drawDomainCrosshair(g2, dataArea, anchor);
    drawRangeCrosshair(g2, dataArea, anchor);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, Point2D anchor) {
    if (!isDomainCrosshairVisible()) return;

    int xAxisIndex = new CrosshairState().getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);

    double crosshairX = calculateCrosshairValue(anchor, dataArea, xAxis, xAxisEdge, true);
    setDomainCrosshairValue(crosshairX, false);

    drawDomainCrosshair(g2, dataArea, getOrientation(), crosshairX, xAxis, getDomainCrosshairStroke(), getDomainCrosshairPaint());
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, Point2D anchor) {
    if (!isRangeCrosshairVisible()) return;

    int yAxisIndex = new CrosshairState().getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);

    double crosshairY = calculateCrosshairValue(anchor, dataArea, yAxis, yAxisEdge, false);
    setRangeCrosshairValue(crosshairY, false);

    drawRangeCrosshair(g2, dataArea, getOrientation(), crosshairY, yAxis, getRangeCrosshairStroke(), getRangeCrosshairPaint());
}

private double calculateCrosshairValue(Point2D anchor, Rectangle2D dataArea, ValueAxis axis, RectangleEdge edge, boolean isDomain) {
    if (anchor == null || axis == null) return Double.NaN;
    return getOrientation() == PlotOrientation.VERTICAL
            ? axis.java2DToValue(isDomain ? anchor.getX() : anchor.getY(), dataArea, edge)
            : axis.java2DToValue(isDomain ? anchor.getY() : anchor.getX(), dataArea, edge);
}

private void restoreGraphics(Graphics2D g2, Shape originalClip, Composite originalComposite) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
}