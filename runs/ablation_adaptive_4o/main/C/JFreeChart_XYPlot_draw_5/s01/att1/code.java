public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    initializePlotInfo(info, area);
    Rectangle2D dataArea = preparePlotArea(g2, area, info);

    drawBackgroundAndAxes(g2, area, dataArea, info);

    CrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    AxisState domainAxisState = getAxisState(parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(parentState, getRangeAxis());

    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    boolean foundData = renderDataAndAnnotations(g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, crosshairState, anchor);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawMarkers(g2, dataArea, Layer.FOREGROUND);
    drawAnnotations(g2, dataArea, info);

    g2.setClip(originalClip);
    g2.setComposite(originalComposite);

    drawOutline(g2, dataArea);
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private void initializePlotInfo(PlotRenderingInfo info, Rectangle2D area) {
    if (info != null) {
        info.setPlotArea(area);
    }
}

private Rectangle2D preparePlotArea(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(area);

    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);

    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
    return dataArea;
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    drawAxes(g2, area, dataArea, info);
}

private CrosshairState initializeCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);

    if (anchor != null && dataArea.contains(anchor)) {
        updateCrosshairAnchor(crosshairState, anchor, dataArea);
    }

    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void updateCrosshairAnchor(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    PlotOrientation orientation = getOrientation();

    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x = orientation == PlotOrientation.VERTICAL
                ? domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge())
                : domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
        crosshairState.setAnchorX(x);
    }

    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y = orientation == PlotOrientation.VERTICAL
                ? rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge())
                : rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
        crosshairState.setAnchorY(y);
    }
}

private AxisState getAxisState(PlotState parentState, ValueAxis axis) {
    AxisState axisState = (AxisState) drawAxes(null, null, null, null).get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawTickBandsAndGridlines(Graphics2D g2, Rectangle2D dataArea, AxisState domainAxisState, AxisState rangeAxisState) {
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

    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderForward(g2, dataArea, info, crosshairState);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderReverse(g2, dataArea, info, crosshairState);
    }

    return foundData;
}

private boolean renderForward(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;

    drawAnnotationsForLayer(g2, dataArea, info, Layer.BACKGROUND);

    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    drawAnnotationsForLayer(g2, dataArea, info, Layer.FOREGROUND);
    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;

    drawAnnotationsForLayerReverse(g2, dataArea, info, Layer.BACKGROUND);

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    drawAnnotationsForLayerReverse(g2, dataArea, info, Layer.FOREGROUND);
    return foundData;
}

private void drawAnnotationsForLayer(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
        }
    }
}

private void drawAnnotationsForLayerReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, Layer layer) {
    for (int i = this.renderers.size() - 1; i >= 0; i--) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null && i < getDatasetCount()) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
        }
    }
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    drawDomainCrosshairIfNeeded(g2, dataArea, crosshairState, anchor);
    drawRangeCrosshairIfNeeded(g2, dataArea, crosshairState, anchor);
}

private void drawDomainCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        updateDomainCrosshair(crosshairState, anchor, dataArea);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);

    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), getDomainCrosshairValue(), getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void updateDomainCrosshair(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    ValueAxis xAxis = getDomainAxis(crosshairState.getDomainAxisIndex());
    RectangleEdge xAxisEdge = getDomainAxisEdge(crosshairState.getDomainAxisIndex());
    double xx = getOrientation() == PlotOrientation.VERTICAL
            ? xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge)
            : xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);
    crosshairState.setCrosshairX(xx);
}

private void drawRangeCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        updateRangeCrosshair(crosshairState, anchor, dataArea);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);

    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void updateRangeCrosshair(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    ValueAxis yAxis = getRangeAxis(crosshairState.getRangeAxisIndex());
    RectangleEdge yAxisEdge = getRangeAxisEdge(crosshairState.getRangeAxisIndex());
    double yy = getOrientation() == PlotOrientation.VERTICAL
            ? yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge)
            : yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
    crosshairState.setCrosshairY(yy);
}