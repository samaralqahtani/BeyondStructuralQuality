public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    initializePlotInfo(area, info);
    Rectangle2D dataArea = adjustDrawingArea(g2, area, info);

    drawBackgroundAndAxes(g2, area, dataArea, info);

    CrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    prepareGraphicsForDrawing(g2, dataArea);

    AxisState domainAxisState = getAxisState(parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(parentState, getRangeAxis());

    drawGridlinesAndBaselines(g2, dataArea, domainAxisState, rangeAxisState);

    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    boolean foundData = renderDataAndAnnotations(g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, crosshairState, anchor);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawMarkers(g2, dataArea, Layer.FOREGROUND);
    drawAnnotations(g2, dataArea, info);

    restoreGraphicsState(g2, originalClip, originalComposite);
    drawOutline(g2, dataArea);
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private void initializePlotInfo(Rectangle2D area, PlotRenderingInfo info) {
    if (info != null) {
        info.setPlotArea(area);
    }
}

private Rectangle2D adjustDrawingArea(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info) {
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

    if (anchor != null && dataArea.contains(anchor)) {
        crosshairState.setAnchor(anchor);
        updateCrosshairAnchorValues(crosshairState, anchor, dataArea);
    }

    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void updateCrosshairAnchorValues(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    PlotOrientation orientation = getOrientation();
    ValueAxis domainAxis = getDomainAxis();
    ValueAxis rangeAxis = getRangeAxis();

    if (domainAxis != null) {
        double x = orientation == PlotOrientation.VERTICAL
                ? domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge())
                : domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
        crosshairState.setAnchorX(x);
    }

    if (rangeAxis != null) {
        double y = orientation == PlotOrientation.VERTICAL
                ? rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge())
                : rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
        crosshairState.setAnchorY(y);
    }
}

private void prepareGraphicsForDrawing(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private AxisState getAxisState(PlotState parentState, ValueAxis axis) {
    Map axisStateMap = drawAxes(null, null, null, null); // Placeholder for actual axis state map
    AxisState axisState = (AxisState) axisStateMap.get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawGridlinesAndBaselines(Graphics2D g2, Rectangle2D dataArea, AxisState domainAxisState, AxisState rangeAxisState) {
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

    drawAnnotationsByLayer(g2, dataArea, Layer.BACKGROUND, info);

    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    drawAnnotationsByLayer(g2, dataArea, Layer.FOREGROUND, info);
    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;

    drawAnnotationsByLayerReverse(g2, dataArea, Layer.BACKGROUND, info);

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    drawAnnotationsByLayerReverse(g2, dataArea, Layer.FOREGROUND, info);
    return foundData;
}

private void drawAnnotationsByLayer(Graphics2D g2, Rectangle2D dataArea, Layer layer, PlotRenderingInfo info) {
    for (int i = 0; i < this.renderers.size(); i++) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
        }
    }
}

private void drawAnnotationsByLayerReverse(Graphics2D g2, Rectangle2D dataArea, Layer layer, PlotRenderingInfo info) {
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
        updateDomainCrosshairValue(crosshairState, anchor, dataArea);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);

    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, getOrientation(), getDomainCrosshairValue(), getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void updateDomainCrosshairValue(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    PlotOrientation orientation = getOrientation();
    ValueAxis xAxis = getDomainAxis(crosshairState.getDomainAxisIndex());
    RectangleEdge xAxisEdge = getDomainAxisEdge(crosshairState.getDomainAxisIndex());

    double crosshairX = orientation == PlotOrientation.VERTICAL
            ? xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge)
            : xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);

    crosshairState.setCrosshairX(crosshairX);
}

private void drawRangeCrosshairIfNeeded(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, Point2D anchor) {
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        updateRangeCrosshairValue(crosshairState, anchor, dataArea);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);

    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void updateRangeCrosshairValue(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    PlotOrientation orientation = getOrientation();
    ValueAxis yAxis = getRangeAxis(crosshairState.getRangeAxisIndex());
    RectangleEdge yAxisEdge = getRangeAxisEdge(crosshairState.getRangeAxisIndex());

    double crosshairY = orientation == PlotOrientation.VERTICAL
            ? yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge)
            : yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);

    crosshairState.setCrosshairY(crosshairY);
}

private void restoreGraphicsState(Graphics2D g2, Shape originalClip, Composite originalComposite) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
}