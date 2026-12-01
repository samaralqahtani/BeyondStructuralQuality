public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    initializePlotInfo(info, area);
    Rectangle2D dataArea = adjustDrawingArea(g2, area);
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);

    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);

    CrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);
    updateCrosshairState(anchor, dataArea, crosshairState);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    setupGraphicsContext(g2, dataArea);

    drawTickBandsAndGridlines(g2, dataArea, axisStateMap, parentState);

    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    boolean foundData = renderDataAndAnnotations(g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, crosshairState, anchor);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawMarkers(g2, dataArea, Layer.FOREGROUND);
    drawAnnotations(g2, dataArea, info);

    restoreGraphicsContext(g2, originalClip, originalComposite);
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
        updateDomainCrosshair(anchor, dataArea, crosshairState);
        updateRangeCrosshair(anchor, dataArea, crosshairState);
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
}

private void updateDomainCrosshair(Point2D anchor, Rectangle2D dataArea, CrosshairState crosshairState) {
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x = getOrientation() == PlotOrientation.VERTICAL
                ? domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge())
                : domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
        crosshairState.setAnchorX(x);
    }
}

private void updateRangeCrosshair(Point2D anchor, Rectangle2D dataArea, CrosshairState crosshairState) {
    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y = getOrientation() == PlotOrientation.VERTICAL
                ? rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge())
                : rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
        crosshairState.setAnchorY(y);
    }
}

private void setupGraphicsContext(Graphics2D g2, Rectangle2D dataArea) {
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
    drawAnnotationsByLayer(g2, dataArea, Layer.BACKGROUND, info);
    boolean foundData = renderDatasets(g2, dataArea, info, crosshairState, true);
    drawAnnotationsByLayer(g2, dataArea, Layer.FOREGROUND, info);
    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    drawAnnotationsByLayer(g2, dataArea, Layer.BACKGROUND, info, true);
    boolean foundData = renderDatasets(g2, dataArea, info, crosshairState, false);
    drawAnnotationsByLayer(g2, dataArea, Layer.FOREGROUND, info, true);
    return foundData;
}

private void drawAnnotationsByLayer(Graphics2D g2, Rectangle2D dataArea, Layer layer, PlotRenderingInfo info) {
    drawAnnotationsByLayer(g2, dataArea, layer, info, false);
}

private void drawAnnotationsByLayer(Graphics2D g2, Rectangle2D dataArea, Layer layer, PlotRenderingInfo info, boolean reverse) {
    int rendererCount = this.renderers.size();
    int start = reverse ? rendererCount - 1 : 0;
    int end = reverse ? -1 : rendererCount;
    int step = reverse ? -1 : 1;

    for (int i = start; i != end; i += step) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
        }
    }
}

private boolean renderDatasets(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState, boolean forward) {
    boolean foundData = false;
    int start = forward ? 0 : getDatasetCount() - 1;
    int end = forward ? getDatasetCount() : -1;
    int step = forward ? 1 : -1;

    for (int i = start; i != end; i += step) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    drawDomainCrosshairIfVisible(g2, dataArea, crosshairState, anchor);
    drawRangeCrosshairIfVisible(g2, dataArea, crosshairState, anchor);
}

private void drawDomainCrosshairIfVisible(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        updateCrosshairValue(anchor, dataArea, crosshairState, true);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), getDomainCrosshairValue(), getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void drawRangeCrosshairIfVisible(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        updateCrosshairValue(anchor, dataArea, crosshairState, false);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void updateCrosshairValue(Point2D anchor, Rectangle2D dataArea, CrosshairState crosshairState, boolean isDomain) {
    ValueAxis axis = isDomain ? getDomainAxis(crosshairState.getDomainAxisIndex()) : getRangeAxis(crosshairState.getRangeAxisIndex());
    RectangleEdge axisEdge = isDomain ? getDomainAxisEdge(crosshairState.getDomainAxisIndex()) : getRangeAxisEdge(crosshairState.getRangeAxisIndex());
    double value = getOrientation() == PlotOrientation.VERTICAL
            ? axis.java2DToValue(isDomain ? anchor.getX() : anchor.getY(), dataArea, axisEdge)
            : axis.java2DToValue(isDomain ? anchor.getY() : anchor.getX(), dataArea, axisEdge);
    if (isDomain) {
        crosshairState.setCrosshairX(value);
    } else {
        crosshairState.setCrosshairY(value);
    }
}

private void restoreGraphicsContext(Graphics2D g2, Shape originalClip, Composite originalComposite) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
}