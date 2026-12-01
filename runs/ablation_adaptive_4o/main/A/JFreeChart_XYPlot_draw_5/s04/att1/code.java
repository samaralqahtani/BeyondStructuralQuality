public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (isAreaTooSmall(area)) return;

    setupPlotArea(area, info);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    setupCrosshairState(anchor, dataArea);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    prepareGraphics(g2, dataArea);

    Map<Axis, AxisState> axisStateMap = drawAxesAndGridlines(g2, area, dataArea, parentState, info);
    drawMarkersAndAnnotations(g2, dataArea, info, axisStateMap);

    drawCrosshairs(g2, dataArea, anchor);
    drawNoDataMessageIfNeeded(g2, dataArea);

    finalizeGraphics(g2, originalClip, originalComposite, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private void setupPlotArea(Rectangle2D area, PlotRenderingInfo info) {
    if (info != null) info.setPlotArea(area);
    getInsets().trim(area);
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void setupCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor != null && dataArea.contains(anchor) ? anchor : null);
    updateCrosshairAnchorValues(crosshairState, anchor, dataArea);
}

private void updateCrosshairAnchorValues(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea) {
    if (anchor == null) return;

    PlotOrientation orientation = getOrientation();
    ValueAxis domainAxis = getDomainAxis();
    ValueAxis rangeAxis = getRangeAxis();

    if (domainAxis != null) {
        crosshairState.setAnchorX(calculateAnchorValue(domainAxis, anchor, dataArea, orientation, true));
    }
    if (rangeAxis != null) {
        crosshairState.setAnchorY(calculateAnchorValue(rangeAxis, anchor, dataArea, orientation, false));
    }
}

private double calculateAnchorValue(ValueAxis axis, Point2D anchor, Rectangle2D dataArea, PlotOrientation orientation, boolean isDomain) {
    return orientation == PlotOrientation.VERTICAL
            ? axis.java2DToValue(isDomain ? anchor.getX() : anchor.getY(), dataArea, getAxisEdge(axis, isDomain))
            : axis.java2DToValue(isDomain ? anchor.getY() : anchor.getX(), dataArea, getAxisEdge(axis, isDomain));
}

private RectangleEdge getAxisEdge(ValueAxis axis, boolean isDomain) {
    return isDomain ? getDomainAxisEdge() : getRangeAxisEdge();
}

private void prepareGraphics(Graphics2D g2, Rectangle2D dataArea) {
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private Map<Axis, AxisState> drawAxesAndGridlines(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotState parentState, PlotRenderingInfo info) {
    Map<Axis, AxisState> axisStateMap = drawAxes(g2, area, dataArea, info);
    drawGridlines(g2, dataArea, axisStateMap, parentState);
    return axisStateMap;
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map<Axis, AxisState> axisStateMap, PlotState parentState) {
    drawTickBandsAndGridlines(g2, dataArea, axisStateMap, parentState, true);
    drawTickBandsAndGridlines(g2, dataArea, axisStateMap, parentState, false);
}

private void drawTickBandsAndGridlines(Graphics2D g2, Rectangle2D dataArea, Map<Axis, AxisState> axisStateMap, PlotState parentState, boolean isDomain) {
    Axis axis = isDomain ? getDomainAxis() : getRangeAxis();
    AxisState axisState = axisStateMap.getOrDefault(axis, getSharedAxisState(parentState, axis));
    if (axisState != null) {
        if (isDomain) {
            drawDomainTickBands(g2, dataArea, axisState.getTicks());
            drawDomainGridlines(g2, dataArea, axisState.getTicks());
            drawZeroDomainBaseline(g2, dataArea);
        } else {
            drawRangeTickBands(g2, dataArea, axisState.getTicks());
            drawRangeGridlines(g2, dataArea, axisState.getTicks());
            drawZeroRangeBaseline(g2, dataArea);
        }
    }
}

private AxisState getSharedAxisState(PlotState parentState, Axis axis) {
    return parentState != null ? (AxisState) parentState.getSharedAxisStates().get(axis) : null;
}

private void drawMarkersAndAnnotations(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, Map<Axis, AxisState> axisStateMap) {
    drawMarkers(g2, dataArea, Layer.BACKGROUND);
    renderDataAndAnnotations(g2, dataArea, info);
    drawMarkers(g2, dataArea, Layer.FOREGROUND);
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private void renderDataAndAnnotations(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info) {
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        renderAnnotationsAndData(g2, dataArea, info, 0, this.renderers.size(), 1);
    } else {
        renderAnnotationsAndData(g2, dataArea, info, this.renderers.size() - 1, -1, -1);
    }
}

private void renderAnnotationsAndData(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, int start, int end, int step) {
    for (int i = start; i != end; i += step) {
        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
            render(g2, dataArea, i, info, new CrosshairState());
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
        }
    }
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, Point2D anchor) {
    drawCrosshair(g2, dataArea, anchor, true);
    drawCrosshair(g2, dataArea, anchor, false);
}

private void drawCrosshair(Graphics2D g2, Rectangle2D dataArea, Point2D anchor, boolean isDomain) {
    ValueAxis axis = isDomain ? getDomainAxis() : getRangeAxis();
    RectangleEdge edge = isDomain ? getDomainAxisEdge() : getRangeAxisEdge();
    double value = isDomain ? getDomainCrosshairValue() : getRangeCrosshairValue();

    if (!isCrosshairLockedOnData(isDomain) && anchor != null) {
        value = calculateAnchorValue(axis, anchor, dataArea, getOrientation(), isDomain);
    }
    setCrosshairValue(value, isDomain);

    if (isCrosshairVisible(isDomain)) {
        drawCrosshair(g2, dataArea, getOrientation(), value, axis, isDomain);
    }
}

private boolean isCrosshairLockedOnData(boolean isDomain) {
    return isDomain ? this.domainCrosshairLockedOnData : this.rangeCrosshairLockedOnData;
}

private boolean isCrosshairVisible(boolean isDomain) {
    return isDomain ? isDomainCrosshairVisible() : isRangeCrosshairVisible();
}

private void setCrosshairValue(double value, boolean isDomain) {
    if (isDomain) {
        setDomainCrosshairValue(value, false);
    } else {
        setRangeCrosshairValue(value, false);
    }
}

private void drawCrosshair(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orientation, double value, ValueAxis axis, boolean isDomain) {
    Paint paint = isDomain ? getDomainCrosshairPaint() : getRangeCrosshairPaint();
    Stroke stroke = isDomain ? getDomainCrosshairStroke() : getRangeCrosshairStroke();
    if (isDomain) {
        drawDomainCrosshair(g2, dataArea, orientation, value, axis, stroke, paint);
    } else {
        drawRangeCrosshair(g2, dataArea, orientation, value, axis, stroke, paint);
    }
}

private void drawNoDataMessageIfNeeded(Graphics2D g2, Rectangle2D dataArea) {
    if (!hasData()) {
        drawNoDataMessage(g2, dataArea);
    }
}

private boolean hasData() {
    for (int i = 0; i < getDatasetCount(); i++) {
        if (getDataset(i) != null) return true;
    }
    return false;
}

private void finalizeGraphics(Graphics2D g2, Shape originalClip, Composite originalComposite, Rectangle2D dataArea) {
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, dataArea);
}