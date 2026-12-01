public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    if (isAreaTooSmall(area)) {
        return;
    }

    state = initializeState(state, area);
    Rectangle2D dataArea = calculateDataArea(g2, area, state);

    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    anchor = adjustAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState = initializeCrosshairState(anchor, dataArea);

    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    drawGridlines(g2, dataArea, axisStateMap, parentState);

    drawMarkers(g2, dataArea);

    boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);

    drawAnnotations(g2, dataArea);

    g2.setClip(savedClip);

    handleNoData(g2, dataArea, foundData);

    updateCrosshairState(crosshairState, dataArea);

    drawCrosshairs(g2, dataArea, crosshairState);

    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private PlotRenderingInfo initializeState(PlotRenderingInfo state, Rectangle2D area) {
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

private Point2D adjustAnchor(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = ShapeUtilities.getPointInRectangle(anchor.getX(), anchor.getY(), dataArea);
    }
    return anchor;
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
            double y;
            if (getOrientation() == PlotOrientation.VERTICAL) {
                y = rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
            } else {
                y = rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
            }
            crosshairState.setAnchorY(y);
        }
    }
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {
    drawDomainGridlines(g2, dataArea);
    AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
    if (rangeAxisState == null) {
        if (parentState != null) {
            rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
        }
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

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    boolean foundData = false;
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        for (int i = 0; i < this.datasets.size(); i++) {
            foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
        }
    } else {  // DatasetRenderingOrder.REVERSE
        for (int i = this.datasets.size() - 1; i >= 0; i--) {
            foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
        }
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    g2.setComposite(originalComposite);
    return foundData;
}

private void handleNoData(Graphics2D g2, Rectangle2D dataArea, boolean foundData) {
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }
}

private void updateCrosshairState(CategoryCrosshairState crosshairState, Rectangle2D dataArea) {
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState) {
    if (isDomainCrosshairVisible() && crosshairState.getColumnKey() != null) {
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation, crosshairState.getDatasetIndex(), crosshairState.getRowKey(), crosshairState.getColumnKey(), stroke, paint);
    }
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, getOrientation(), y, getRangeAxisForDataset(crosshairState.getDatasetIndex()), stroke, paint);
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