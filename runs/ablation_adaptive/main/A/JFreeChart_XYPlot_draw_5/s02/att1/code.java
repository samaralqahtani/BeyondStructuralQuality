public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW) {
        return;
    }

    recordPlotArea(info, area);
    adjustDrawingAreaForInsets(area);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    createAndAddEntity(dataArea, info);
    recordDataArea(info, dataArea);
    drawBackgroundAndAxes(g2, dataArea, area, info);
    PlotOrientation orient = getOrientation();
    anchor = validateAnchor(anchor, dataArea);
    CrosshairState crosshairState = initializeCrosshairState(anchor);
    setCrosshairValues(crosshairState, anchor, dataArea, orient);
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    AxisState domainAxisState = getAxisState(axisStateMap.get(getDomainAxis()), parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap.get(getRangeAxis()), parentState, getRangeAxis());
    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea);
    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState, orient, anchor);
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }
    drawForegroundMarkers(g2, dataArea);
    drawAnnotations(g2, dataArea, info);
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, dataArea);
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

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void createAndAddEntity(Rectangle2D dataArea, PlotRenderingInfo info) {
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
}

private void recordDataArea(PlotRenderingInfo info, Rectangle2D dataArea) {
    if (info != null) {
        info.setDataArea(dataArea);
    }
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D dataArea, Rectangle2D area, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);
}

private Point2D validateAnchor(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = null;
    }
    return anchor;
}

private CrosshairState initializeCrosshairState(Point2D anchor) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    return crosshairState;
}

private void setCrosshairValues(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    if (anchor != null) {
        setCrosshairX(crosshairState, anchor, dataArea, orient);
        setCrosshairY(crosshairState, anchor, dataArea, orient);
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
}

private void setCrosshairX(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x;
        if (orient == PlotOrientation.VERTICAL) {
            x = domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge());
        } else {
            x = domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
        }
        crosshairState.setAnchorX(x);
    }
}

private void setCrosshairY(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y;
        if (orient == PlotOrientation.VERTICAL) {
            y = rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
        } else {
            y = rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
        }
        crosshairState.setAnchorY(y);
    }
}

private AxisState getAxisState(AxisState axisState, PlotState parentState, ValueAxis axis) {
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

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
}

private boolean drawAnnotationsAndRenderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = drawAnnotationsAndRenderDataItemsInOrder(g2, dataArea, info, crosshairState);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = drawAnnotationsAndRenderDataItemsInReverseOrder(g2, dataArea, info, crosshairState);
    }
    return foundData;
}

private boolean drawAnnotationsAndRenderDataItemsInOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    int rendererCount = this.renderers.size();
    for (int i = 0; i < rendererCount; i++) {
        drawAnnotations(g2, dataArea, i, Layer.BACKGROUND, info);
    }
    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }
    for (int i = 0; i < rendererCount; i++) {
        drawAnnotations(g2, dataArea, i, Layer.FOREGROUND, info);
    }
    return foundData;
}

private boolean drawAnnotationsAndRenderDataItemsInReverseOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    int rendererCount = this.renderers.size();
    for (int i = rendererCount - 1; i >= 0; i--) {
        if (i >= getDatasetCount()) {
            continue;
        }
        drawAnnotations(g2, dataArea, i, Layer.BACKGROUND, info);
    }
    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }
    for (int i = rendererCount - 1; i >= 0; i--) {
        if (i >= getDatasetCount()) {
            continue;
        }
        drawAnnotations(g2, dataArea, i, Layer.FOREGROUND, info);
    }
    return foundData;
}

private void drawAnnotations(Graphics2D g2, Rectangle2D dataArea, int i, Layer layer, PlotRenderingInfo info) {
    XYItemRenderer r = getRenderer(i);
    if (r != null) {
        ValueAxis domainAxis = getDomainAxisForDataset(i);
        ValueAxis rangeAxis = getRangeAxisForDataset(i);
        r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, layer, info);
    }
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, PlotOrientation orient, Point2D anchor) {
    drawDomainCrosshair(g2, dataArea, crosshairState, orient, anchor);
    drawRangeCrosshair(g2, dataArea, crosshairState, orient, anchor);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, PlotOrientation orient, Point2D anchor) {
    int xAxisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx;
        if (orient == PlotOrientation.VERTICAL) {
            xx = xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge);
        } else {
            xx = xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);
        }
        crosshairState.setCrosshairX(xx);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        double x = getDomainCrosshairValue();
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, orient, x, xAxis, stroke, paint);
    }
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, PlotOrientation orient, Point2D anchor) {
    int yAxisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy;
        if (orient == PlotOrientation.VERTICAL) {
            yy = yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge);
        } else {
            yy = yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
        }
        crosshairState.setCrosshairY(yy);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, orient, y, yAxis, stroke, paint);
    }
}

private void drawForegroundMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
}