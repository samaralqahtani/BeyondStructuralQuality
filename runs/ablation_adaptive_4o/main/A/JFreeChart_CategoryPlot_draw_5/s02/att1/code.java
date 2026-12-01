public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo state) {
    if (isAreaTooSmall(area)) {
        return;
    }

    state = initializePlotRenderingInfo(state, area);
    Rectangle2D dataArea = calculateDataArea(g2, area, state);

    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    anchor = adjustAnchorPoint(anchor, dataArea);
    CategoryCrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);

    g2.clip(dataArea);
    drawGridlinesAndMarkers(g2, dataArea, axisStateMap, parentState);

    boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);

    drawForegroundMarkers(g2, dataArea);
    drawAnnotations(g2, dataArea);

    g2.setClip(null);
    restoreGraphicsState(g2);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    handleCrosshairs(g2, dataArea, crosshairState, anchor);
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private PlotRenderingInfo initializePlotRenderingInfo(PlotRenderingInfo state, Rectangle2D area) {
    if (state == null) {
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);
    return state;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area, PlotRenderingInfo state) {
    RectangleInsets insets = getInsets();
    insets.trim(area);

    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);

    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);
    return dataArea;
}

private void drawBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
    }
}

private Point2D adjustAnchorPoint(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = ShapeUtilities.getPointInRectangle(anchor.getX(), anchor.getY(), dataArea);
    }
    return anchor;
}

private CategoryCrosshairState initializeCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);

    if (anchor != null) {
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = getOrientation() == PlotOrientation.VERTICAL
                    ? rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge())
                    : rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
            crosshairState.setAnchorY(y);
        }
    }

    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void drawGridlinesAndMarkers(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {
    drawDomainGridlines(g2, dataArea);

    AxisState rangeAxisState = getRangeAxisState(axisStateMap, parentState);
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }

    drawMarkers(g2, dataArea, Layer.BACKGROUND);
}

private AxisState getRangeAxisState(Map axisStateMap, PlotState parentState) {
    AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
    if (rangeAxisState == null && parentState != null) {
        rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
    }
    return rangeAxisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    boolean foundData = false;
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        for (int i = 0; i < this.datasets.size(); i++) {
            foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
        }
    } else {
        for (int i = this.datasets.size() - 1; i >= 0; i--) {
            foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
        }
    }
    return foundData;
}

private void drawForegroundMarkers(Graphics2D g2, Rectangle2D dataArea) {
    drawMarkers(g2, dataArea, Layer.FOREGROUND);
}

private void restoreGraphicsState(Graphics2D g2) {
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
}

private void handleCrosshairs(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState, Point2D anchor) {
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);

    handleDomainCrosshair(g2, dataArea, crosshairState);
    handleRangeCrosshair(g2, dataArea, crosshairState, anchor);
}

private void handleDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState) {
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);

    if (isDomainCrosshairVisible() && columnKey != null) {
        drawDomainCrosshair(g2, dataArea, this.orientation, crosshairState.getDatasetIndex(),
                rowKey, columnKey, getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void handleRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState, Point2D anchor) {
    ValueAxis yAxis = getRangeAxisForDataset(crosshairState.getDatasetIndex());
    RectangleEdge yAxisEdge = getRangeAxisEdge();

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = getOrientation() == PlotOrientation.VERTICAL
                ? yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge)
                : yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
        crosshairState.setCrosshairY(yy);
    }

    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);

    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, getOrientation(), getRangeCrosshairValue(), yAxis,
                getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}

private void drawOutline(Graphics2D g2, Rectangle2D dataArea) {
    if (isOutlineVisible()) {
        if (getRenderer() != null) {
            getRenderer().drawOutline(g2, this, dataArea);
        } else {
            drawOutline(g2, dataArea);
        }
    }
}