public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) {
        return;
    }
    setupPlotArea(info, area);
    Rectangle2D dataArea = calculateDataArea(area, g2);
    Map axisStateMap = drawBackgroundAndAxes(g2, area, dataArea, info);
    CrosshairState crosshairState = setupCrosshairState(dataArea, anchor);
    setupGraphicsClipAndComposite(g2, dataArea);
    AxisState domainAxisState = getDomainAxisState(axisStateMap, parentState);
    AxisState rangeAxisState = getRangeAxisState(axisStateMap, parentState);
    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea);
    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState);
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private void setupPlotArea(PlotRenderingInfo info, Rectangle2D area) {
    if (info != null) {
        info.setPlotArea(area);
    }
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private Rectangle2D calculateDataArea(Rectangle2D area, Graphics2D g2) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
    return dataArea;
}

private Map drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    return drawAxes(g2, area, dataArea, info);
}

private CrosshairState setupCrosshairState(Rectangle2D dataArea, Point2D anchor) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        setCrosshairStateValues(crosshairState, dataArea, anchor);
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void setCrosshairStateValues(CrosshairState crosshairState, Rectangle2D dataArea, Point2D anchor) {
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x = calculateCrosshairStateValue(domainAxis, dataArea, anchor, getDomainAxisEdge());
        crosshairState.setAnchorX(x);
    }
    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y = calculateCrosshairStateValue(rangeAxis, dataArea, anchor, getRangeAxisEdge());
        crosshairState.setAnchorY(y);
    }
}

private double calculateCrosshairStateValue(ValueAxis axis, Rectangle2D dataArea, Point2D anchor, RectangleEdge edge) {
    if (getOrientation() == PlotOrientation.VERTICAL) {
        return axis.java2DToValue(anchor.getX(), dataArea, edge);
    } else {
        return axis.java2DToValue(anchor.getY(), dataArea, edge);
    }
}

private void setupGraphicsClipAndComposite(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private AxisState getDomainAxisState(Map axisStateMap, PlotState parentState) {
    AxisState domainAxisState = (AxisState) axisStateMap.get(getDomainAxis());
    if (domainAxisState == null && parentState != null) {
        domainAxisState = (AxisState) parentState.getSharedAxisStates().get(getDomainAxis());
    }
    return domainAxisState;
}

private AxisState getRangeAxisState(Map axisStateMap, PlotState parentState) {
    AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
    if (rangeAxisState == null && parentState != null) {
        rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
    }
    return rangeAxisState;
}

private void drawTickBandsAndGridlines(Graphics2D g2, Rectangle2D dataArea, AxisState domainAxisState, AxisState rangeAxisState) {
    if (domainAxisState != null) {
        drawDomainTickBands(g2, dataArea, domainAxisState.getTicks());
    }
    if (rangeAxisState != null) {
        drawRangeTickBands(g2, dataArea, rangeAxisState.getTicks());
    }
    if (domainAxisState != null) {
        drawDomainGridlines(g2, dataArea, domainAxisState.getTicks());
        drawZeroDomainBaseline(g2, dataArea);
    }
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
}

private boolean drawAnnotationsAndRenderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = drawAnnotationsAndRenderDataItemsInOrder(g2, dataArea, info, crosshairState, true);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = drawAnnotationsAndRenderDataItemsInOrder(g2, dataArea, info, crosshairState, false);
    }
    return foundData;
}

private boolean drawAnnotationsAndRenderDataItemsInOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState, boolean forward) {
    boolean foundData = false;
    int datasetCount = getDatasetCount();
    int increment = forward ? 1 : -1;
    int start = forward ? 0 : datasetCount - 1;
    int end = forward ? datasetCount : -1;
    for (int i = start; i != end; i += increment) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }
    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState) {
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), getDomainCrosshairValue(), getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}