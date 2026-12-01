public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo state) {

    if (isAreaTooSmall(area)) {
        return;
    }

    state = initializePlotArea(state, area);
    Rectangle2D dataArea = calculateDataArea(g2, area, state);

    CategoryCrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);

    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    drawGridlines(g2, dataArea, state, crosshairState, parentState);

    boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);

    drawAnnotations(g2, dataArea);

    g2.setClip(savedClip);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    updateCrosshairValues(crosshairState, dataArea);

    if (isOutlineVisible()) {
        drawOutline(g2, dataArea);
    }
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private PlotRenderingInfo initializePlotArea(PlotRenderingInfo state, Rectangle2D area) {
    if (state == null) {
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);
    RectangleInsets insets = getInsets();
    insets.trim(area);
    return state;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area, PlotRenderingInfo state) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);
    return dataArea;
}

private CategoryCrosshairState initializeCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = getOrientation() == PlotOrientation.VERTICAL ?
                    rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge()) :
                    rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
            crosshairState.setAnchorY(y);
        }
    }
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState, PlotState parentState) {
    drawDomainGridlines(g2, dataArea);
    AxisState rangeAxisState = getRangeAxisState(state, parentState);
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
    drawMarkers(g2, dataArea);
}

private AxisState getRangeAxisState(PlotRenderingInfo state, PlotState parentState) {
    AxisState rangeAxisState = (AxisState) state.getSharedAxisStates().get(getRangeAxis());
    if (rangeAxisState == null && parentState != null) {
        rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
    }
    return rangeAxisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderInForwardOrder(g2, dataArea, state, crosshairState);
    } else {
        foundData = renderInReverseOrder(g2, dataArea, state, crosshairState);
    }
    drawForegroundMarkers(g2, dataArea);
    return foundData;
}

private boolean renderInForwardOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    boolean foundData = false;
    for (int i = 0; i < this.datasets.size(); i++) {
        foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
    }
    return foundData;
}

private boolean renderInReverseOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    boolean foundData = false;
    for (int i = this.datasets.size() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
    }
    return foundData;
}

private void drawForegroundMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
}

private void updateCrosshairValues(CategoryCrosshairState crosshairState, Rectangle2D dataArea) {
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
    if (isDomainCrosshairVisible() && columnKey != null) {
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation, datasetIndex, rowKey, columnKey, stroke, paint);
    }
    updateRangeCrosshair(crosshairState, dataArea);
}

private void updateRangeCrosshair(CategoryCrosshairState crosshairState, Rectangle2D dataArea) {
    ValueAxis yAxis = getRangeAxisForDataset(crosshairState.getDatasetIndex());
    RectangleEdge yAxisEdge = getRangeAxisEdge();
    if (!this.rangeCrosshairLockedOnData && crosshairState.getAnchor() != null) {
        double yy = getOrientation() == PlotOrientation.VERTICAL ?
                yAxis.java2DToValue(crosshairState.getAnchor().getY(), dataArea, yAxisEdge) :
                yAxis.java2DToValue(crosshairState.getAnchor().getX(), dataArea, yAxisEdge);
        crosshairState.setCrosshairY(yy);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, getOrientation(), y, yAxis, stroke, paint);
    }
}

private void drawOutline(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawOutline(g2, this, dataArea);
    } else {
        drawOutline(g2, dataArea);
    }
}