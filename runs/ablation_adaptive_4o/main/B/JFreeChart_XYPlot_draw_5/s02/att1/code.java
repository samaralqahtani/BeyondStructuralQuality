public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    initializePlotArea(info, area);
    Rectangle2D dataArea = adjustDrawingArea(g2, area);
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }

    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);

    CrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);
    updateCrosshairState(anchor, dataArea, crosshairState);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    drawTickBandsAndGridlines(g2, dataArea, axisStateMap, parentState);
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

private void initializePlotArea(PlotRenderingInfo info, Rectangle2D area) {
    if (info != null) {
        info.setPlotArea(area);
    }
}

private Rectangle2D adjustDrawingArea(Graphics2D g2, Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);

    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private CrosshairState initializeCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor != null && dataArea.contains(anchor) ? anchor : null);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    return crosshairState;
}

private void updateCrosshairState(Point2D anchor, Rectangle2D dataArea, CrosshairState crosshairState) {
    if (anchor != null) {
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
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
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

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        if (layer == Layer.BACKGROUND) {
            drawDomainMarkers(g2, dataArea, i, layer);
            drawRangeMarkers(g2, dataArea, i, layer);
        } else {
            drawDomainMarkers(g2, dataArea, i, layer);
            drawRangeMarkers(g2, dataArea, i, layer);
        }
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
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
        }
    }

    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    for (int i = 0; i < rendererCount; i++) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
        }
    }

    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState, int rendererCount) {
    boolean foundData = false;

    for (int i = rendererCount - 1; i >= 0; i--) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null && i < getDatasetCount()) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
        }
    }

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    for (int i = rendererCount - 1; i >= 0; i--) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null && i < getDatasetCount()) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
        }
    }

    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    drawDomainCrosshairIfNeeded(g2, dataArea, crosshairState, anchor);
    drawRangeCrosshairIfNeeded(g2, dataArea, crosshairState, anchor);
}

private void drawDomainCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    int xAxisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);

    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx = getOrientation() == PlotOrientation.VERTICAL
                ? xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge)
                : xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);
        crosshairState.setCrosshairX(xx);
    }

    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), getDomainCrosshairValue(), xAxis, getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void drawRangeCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    int yAxisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = getOrientation() == PlotOrientation.VERTICAL
                ? yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge)
                : yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
        crosshairState.setCrosshairY(yy);
    }

    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), yAxis, getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}