public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) {
        return;
    }

    recordPlotArea(info, area);
    adjustDrawingAreaForInsets(area);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    createAndAddEntityToInfo(info, dataArea);
    drawBackgroundAndAxes(g2, area, dataArea, info);
    PlotOrientation orient = getOrientation();
    CrosshairState crosshairState = prepareCrosshairState(anchor, dataArea, orient);
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    prepareGraphicsClipAndComposite(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());
    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea);
    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState, orient, anchor, foundData);
    drawAnnotations(g2, dataArea, info);
    restoreOriginalGraphicsClipAndComposite(g2, originalClip, originalComposite);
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

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void createAndAddEntityToInfo(PlotRenderingInfo info, Rectangle2D dataArea) {
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    drawAxes(g2, area, dataArea, info);
}

private CrosshairState prepareCrosshairState(Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    // the anchor point is typically the point where the mouse last
    // clicked - the crosshairs will be driven off this point...
    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = null;
    }
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    setCrosshairStateAnchorValues(crosshairState, anchor, dataArea, orient);
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void setCrosshairStateAnchorValues(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        ValueAxis domainAxis = getDomainAxis();
        if (domainAxis != null) {
            double x = calculateCrosshairStateAnchorValue(domainAxis, anchor, dataArea, orient, getDomainAxisEdge());
            crosshairState.setAnchorX(x);
        }
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = calculateCrosshairStateAnchorValue(rangeAxis, anchor, dataArea, orient, getRangeAxisEdge());
            crosshairState.setAnchorY(y);
        }
    }
}

private double calculateCrosshairStateAnchorValue(ValueAxis axis, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient, RectangleEdge edge) {
    if (orient == PlotOrientation.VERTICAL) {
        return axis.java2DToValue(anchor.getX(), dataArea, edge);
    } else {
        return axis.java2DToValue(anchor.getY(), dataArea, edge);
    }
}

private void prepareGraphicsClipAndComposite(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private AxisState getAxisState(Map axisStateMap, PlotState parentState, ValueAxis axis) {
    AxisState axisState = (AxisState) axisStateMap.get(axis);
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
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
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
    int rendererCount = this.renderers.size();
    int datasetCount = getDatasetCount();
    int start = forward ? 0 : Math.max(rendererCount, datasetCount) - 1;
    int end = forward ? Math.max(rendererCount, datasetCount) : -1;
    int step = forward ? 1 : -1;
    for (int i = start; i != end; i += step) {
        if (i < rendererCount) {
            XYItemRenderer r = getRenderer(i);
            if (r != null && i < datasetCount) {
                ValueAxis domainAxis = getDomainAxisForDataset(i);
                ValueAxis rangeAxis = getRangeAxisForDataset(i);
                r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
                r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
            }
        }
        if (i < datasetCount) {
            foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
        }
    }
    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, PlotOrientation orient, Point2D anchor, boolean foundData) {
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }
    drawDomainCrosshair(g2, dataArea, orient, crosshairState, anchor);
    drawRangeCrosshair(g2, dataArea, orient, crosshairState, anchor);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState, Point2D anchor) {
    int xAxisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx = calculateCrosshairStateAnchorValue(xAxis, anchor, dataArea, orient, xAxisEdge);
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

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState, Point2D anchor) {
    int yAxisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = calculateCrosshairStateAnchorValue(yAxis, anchor, dataArea, orient, yAxisEdge);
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

private void restoreOriginalGraphicsClipAndComposite(Graphics2D g2, Shape originalClip, Composite originalComposite) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
}