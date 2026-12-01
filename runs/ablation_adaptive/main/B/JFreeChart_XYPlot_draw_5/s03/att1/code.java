public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) {
        return;
    }
    recordPlotArea(info, area);
    adjustDrawingAreaForInsets(area);
    Rectangle2D dataArea = calculateDataArea(area);
    recordDataArea(info, dataArea);
    drawBackgroundAndAxes(g2, area, dataArea, info);
    PlotOrientation orient = getOrientation();
    CrosshairState crosshairState = setupCrosshairState(anchor, dataArea, orient);
    setupGraphicsClipAndComposite(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    drawTickBandsAndGridlines(g2, dataArea, axisStateMap, parentState);
    drawMarkers(g2, dataArea);
    renderDataItems(g2, dataArea, info, crosshairState);
    drawCrosshairs(g2, dataArea, orient, crosshairState);
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private void recordPlotArea(PlotRenderingInfo info, Rectangle2D area) {
    if (info != null) {
        info.setPlotArea(area);
    }
}

private void adjustDrawingAreaForInsets(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private Rectangle2D calculateDataArea(Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void recordDataArea(PlotRenderingInfo info, Rectangle2D dataArea) {
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    drawAxes(g2, area, dataArea, info);
}

private CrosshairState setupCrosshairState(Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    setCrosshairStateAnchor(crosshairState, anchor, dataArea, orient);
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void setCrosshairStateAnchor(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        setCrosshairStateAnchorX(crosshairState, anchor, dataArea, orient);
        setCrosshairStateAnchorY(crosshairState, anchor, dataArea, orient);
    }
}

private void setCrosshairStateAnchorX(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x = calculateCrosshairStateAnchorValue(anchor, dataArea, orient, domainAxis, getDomainAxisEdge());
        crosshairState.setAnchorX(x);
    }
}

private void setCrosshairStateAnchorY(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y = calculateCrosshairStateAnchorValue(anchor, dataArea, orient, rangeAxis, getRangeAxisEdge());
        crosshairState.setAnchorY(y);
    }
}

private double calculateCrosshairStateAnchorValue(Point2D anchor, Rectangle2D dataArea, PlotOrientation orient, ValueAxis axis, RectangleEdge axisEdge) {
    if (orient == PlotOrientation.VERTICAL) {
        return axis.java2DToValue(anchor.getX(), dataArea, axisEdge);
    } else {
        return axis.java2DToValue(anchor.getY(), dataArea, axisEdge);
    }
}

private void setupGraphicsClipAndComposite(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private void drawTickBandsAndGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {
    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());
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

private AxisState getAxisState(Map axisStateMap, PlotState parentState, ValueAxis axis) {
    AxisState axisState = (AxisState) axisStateMap.get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
}

private void renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderDataItemsInOrder(g2, dataArea, info, crosshairState);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderDataItemsInReverseOrder(g2, dataArea, info, crosshairState);
    }
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }
}

private boolean renderDataItemsInOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    int rendererCount = this.renderers.size();
    for (int i = 0; i < rendererCount; i++) {
        drawAnnotations(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }
    for (int i = 0; i < rendererCount; i++) {
        drawAnnotations(g2, dataArea, i, Layer.FOREGROUND);
    }
    return foundData;
}

private boolean renderDataItemsInReverseOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    int rendererCount = this.renderers.size();
    for (int i = rendererCount - 1; i >= 0; i--) {
        if (i >= getDatasetCount()) {
            continue;
        }
        drawAnnotations(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }
    for (int i = rendererCount - 1; i >= 0; i--) {
        if (i >= getDatasetCount()) {
            continue;
        }
        drawAnnotations(g2, dataArea, i, Layer.FOREGROUND);
    }
    return foundData;
}

private void drawAnnotations(Graphics2D g2, Rectangle2D dataArea, int index, Layer layer) {
    XYItemRenderer r = getRenderer(index);
    if (r != null) {
        ValueAxis domainAxis = getDomainAxisForDataset(index);
        ValueAxis rangeAxis = getRangeAxisForDataset(index);
        r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
    }
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState) {
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, orient, getDomainCrosshairValue(), getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, orient, getRangeCrosshairValue(), getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void drawOutline(Graphics2D g2, Rectangle2D dataArea) {
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, dataArea);
}