public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
            PlotState parentState, PlotRenderingInfo info) {

    if (isAreaTooSmall(area)) {
        return;
    }

    Rectangle2D dataArea = calculateDataArea(area, info);
    Map axisStateMap = drawBackgroundAndAxes(g2, area, dataArea, info);
    CrosshairState crosshairState = calculateCrosshairState(dataArea, anchor, orient);
    prepareGraphics(g2, dataArea);

    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea);
    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState, foundData);

    restoreGraphics(g2);
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private Rectangle2D calculateDataArea(Rectangle2D area, PlotRenderingInfo info) {
    if (info != null) {
        info.setPlotArea(area);
    }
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

private Map drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    return drawAxes(g2, area, dataArea, info);
}

private CrosshairState calculateCrosshairState(Rectangle2D dataArea, Point2D anchor, PlotOrientation orient) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        ValueAxis domainAxis = getDomainAxis();
        if (domainAxis != null) {
            double x = calculateCrosshairValue(orient, domainAxis, anchor, dataArea, getDomainAxisEdge());
            crosshairState.setAnchorX(x);
        }
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = calculateCrosshairValue(orient, rangeAxis, anchor, dataArea, getRangeAxisEdge());
            crosshairState.setAnchorY(y);
        }
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private double calculateCrosshairValue(PlotOrientation orient, ValueAxis axis, Point2D anchor, Rectangle2D dataArea, RectangleEdge edge) {
    if (orient == PlotOrientation.VERTICAL) {
        return axis.java2DToValue(anchor.getX(), dataArea, edge);
    } else {
        return axis.java2DToValue(anchor.getY(), dataArea, edge);
    }
}

private void prepareGraphics(Graphics2D g2, Rectangle2D dataArea) {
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
        XYItemRenderer r = getRenderer(i);
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
        }
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
        }
    }
    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, boolean foundData) {
    PlotOrientation orient = getOrientation();
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx = calculateCrosshairValue(orient, getDomainAxis(), anchor, dataArea, getDomainAxisEdge());
        crosshairState.setCrosshairX(xx);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        double x = getDomainCrosshairValue();
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, orient, x, getDomainAxis(), stroke, paint);
    }

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = calculateCrosshairValue(orient, getRangeAxis(), anchor, dataArea, getRangeAxisEdge());
        crosshairState.setCrosshairY(yy);
    }
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, orient, y, getRangeAxis(), stroke, paint);
    }

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }

    drawAnnotations(g2, dataArea, info);
}

private void restoreGraphics(Graphics2D g2) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
}