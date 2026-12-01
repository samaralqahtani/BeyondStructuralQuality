public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) return;

    initializePlotInfo(area, info);
    Rectangle2D dataArea = calculateDataArea(g2, area);

    drawBackgroundAndAxes(g2, area, dataArea, info);
    CrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    AxisState domainAxisState = getAxisState(parentState, getDomainAxis(), info);
    AxisState rangeAxisState = getAxisState(parentState, getRangeAxis(), info);

    drawGridlinesAndTickBands(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    boolean foundData = renderDataAndAnnotations(g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, anchor, crosshairState);
    if (!foundData) drawNoDataMessage(g2, dataArea);

    drawMarkers(g2, dataArea, Layer.FOREGROUND);
    drawAnnotations(g2, dataArea, info);

    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private void initializePlotInfo(Rectangle2D area, PlotRenderingInfo info) {
    if (info != null) info.setPlotArea(area);
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), null, null, null);
    return dataArea;
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    if (info != null) info.setDataArea(dataArea);
}

private CrosshairState initializeCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    if (anchor != null && dataArea.contains(anchor)) {
        crosshairState.setAnchor(anchor);
        setCrosshairAnchorValues(crosshairState, anchor, dataArea);
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void setCrosshairAnchorValues(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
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

private AxisState getAxisState(PlotState parentState, ValueAxis axis, PlotRenderingInfo info) {
    AxisState axisState = (AxisState) info.getSharedAxisStates().get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawGridlinesAndTickBands(Graphics2D g2, Rectangle2D dataArea, AxisState domainAxisState, AxisState rangeAxisState) {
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

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderDataAndAnnotations(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    int rendererCount = this.renderers.size();

    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderForward(g2, dataArea, info, crosshairState, rendererCount);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderReverse(g2, dataArea, info, crosshairState, rendererCount);
    }

    return foundData;
}

private boolean renderForward(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState, int rendererCount) {
    boolean foundData = false;

    for (int i = 0; i < rendererCount; i++) {
        drawRendererAnnotations(g2, dataArea, i, Layer.BACKGROUND, info);
    }

    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    for (int i = 0; i < rendererCount; i++) {
        drawRendererAnnotations(g2, dataArea, i, Layer.FOREGROUND, info);
    }

    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState, int rendererCount) {
    boolean foundData = false;

    for (int i = rendererCount - 1; i >= 0; i--) {
        drawRendererAnnotations(g2, dataArea, i, Layer.BACKGROUND, info);
    }

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    for (int i = rendererCount - 1; i >= 0; i--) {
        drawRendererAnnotations(g2, dataArea, i, Layer.FOREGROUND, info);
    }

    return foundData;
}

private void drawRendererAnnotations(Graphics2D g2, Rectangle2D dataArea, int index, Layer layer, PlotRenderingInfo info) {
    XYItemRenderer renderer = getRenderer(index);
    if (renderer != null) {
        ValueAxis domainAxis = getDomainAxisForDataset(index);
        ValueAxis rangeAxis = getRangeAxisForDataset(index);
        renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
    }
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, CrosshairState crosshairState) {
    drawDomainCrosshairIfNeeded(g2, dataArea, anchor, crosshairState);
    drawRangeCrosshairIfNeeded(g2, dataArea, anchor, crosshairState);
}

private void drawDomainCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, CrosshairState crosshairState) {
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx = calculateCrosshairValue(anchor, dataArea, getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainAxisEdge(crosshairState.getDomainAxisIndex()));
        crosshairState.setCrosshairX(xx);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), crosshairState.getCrosshairX(), getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void drawRangeCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, CrosshairState crosshairState) {
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = calculateCrosshairValue(anchor, dataArea, getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeAxisEdge(crosshairState.getRangeAxisIndex()));
        crosshairState.setCrosshairY(yy);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), crosshairState.getCrosshairY(), getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private double calculateCrosshairValue(Point2D anchor, Rectangle2D dataArea, ValueAxis axis, RectangleEdge edge) {
    return getOrientation() == PlotOrientation.VERTICAL
            ? axis.java2DToValue(anchor.getX(), dataArea, edge)
            : axis.java2DToValue(anchor.getY(), dataArea, edge);
}