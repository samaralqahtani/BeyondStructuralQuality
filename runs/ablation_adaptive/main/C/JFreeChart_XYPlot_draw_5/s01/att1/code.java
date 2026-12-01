public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) {
        return;
    }

    adjustAreaForInsets(area);
    Rectangle2D dataArea = calculateDataArea(area);
    setupPlotArea(info, dataArea);
    drawBackgroundAndAxes(g2, area, dataArea, info);

    PlotOrientation orient = getOrientation();
    CrosshairState crosshairState = setupCrosshairState(dataArea, anchor, orient);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    setupGraphicsClipAndComposite(g2, dataArea);

    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);

    drawMarkers(g2, dataArea);

    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, orient, crosshairState, domainAxisState, rangeAxisState);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawAnnotations(g2, dataArea, info);
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);

    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private void adjustAreaForInsets(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private Rectangle2D calculateDataArea(Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void setupPlotArea(PlotRenderingInfo info, Rectangle2D dataArea) {
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    drawAxes(g2, area, dataArea, info);
}

private CrosshairState setupCrosshairState(Rectangle2D dataArea, Point2D anchor, PlotOrientation orient) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    setCrosshairStateValues(crosshairState, dataArea, anchor, orient);
    return crosshairState;
}

private void setCrosshairStateValues(CrosshairState crosshairState, Rectangle2D dataArea, Point2D anchor, PlotOrientation orient) {
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        setCrosshairStateAnchorValues(crosshairState, dataArea, anchor, orient);
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
}

private void setCrosshairStateAnchorValues(CrosshairState crosshairState, Rectangle2D dataArea, Point2D anchor, PlotOrientation orient) {
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x = calculateCrosshairStateValue(domainAxis, anchor, dataArea, getDomainAxisEdge(), orient);
        crosshairState.setAnchorX(x);
    }
    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y = calculateCrosshairStateValue(rangeAxis, anchor, dataArea, getRangeAxisEdge(), orient);
        crosshairState.setAnchorY(y);
    }
}

private double calculateCrosshairStateValue(ValueAxis axis, Point2D anchor, Rectangle2D dataArea, RectangleEdge axisEdge, PlotOrientation orient) {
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
    }
    if (rangeAxisState != null) {
        drawRangeTickBands(g2, dataArea, rangeAxisState.getTicks());
    }
    if (domainAxisState != null) {
        drawDomainGridlines(g2, dataArea, domainAxisState.getTicks());
        drawZeroDomainBaseline(g2, dataArea);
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
    int datasetCount = getDatasetCount();
    int increment = forward ? 1 : -1;
    int start = forward ? 0 : datasetCount - 1;
    int end = forward ? datasetCount : -1;

    for (int i = start; i != end; i += increment) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState, AxisState domainAxisState, AxisState rangeAxisState) {
    drawDomainCrosshair(g2, dataArea, orient, crosshairState, domainAxisState);
    drawRangeCrosshair(g2, dataArea, orient, crosshairState, rangeAxisState);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState, AxisState domainAxisState) {
    if (!this.domainCrosshairLockedOnData && crosshairState.getAnchor() != null) {
        double xx = calculateCrosshairStateValue(getDomainAxis(), crosshairState.getAnchor(), dataArea, getDomainAxisEdge(), orient);
        crosshairState.setCrosshairX(xx);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        double x = getDomainCrosshairValue();
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, orient, x, getDomainAxis(), stroke, paint);
    }
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState, AxisState rangeAxisState) {
    if (!this.rangeCrosshairLockedOnData && crosshairState.getAnchor() != null) {
        double yy = calculateCrosshairStateValue(getRangeAxis(), crosshairState.getAnchor(), dataArea, getRangeAxisEdge(), orient);
        crosshairState.setCrosshairY(yy);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, orient, y, getRangeAxis(), stroke, paint);
    }
}