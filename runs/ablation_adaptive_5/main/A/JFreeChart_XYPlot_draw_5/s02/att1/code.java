public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    if (isTooSmallToDraw(area)) {
        return;
    }

    Rectangle2D dataArea = prepareDataArea(g2, area, info);
    drawBackground(g2, dataArea);

    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    PlotOrientation orientation = getOrientation();
    Point2D validAnchor = getValidAnchor(anchor, dataArea);
    CrosshairState crosshairState = createCrosshairState(
            validAnchor, dataArea, orientation);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    try {
        configureDataAreaGraphics(g2, dataArea);

        drawTickBandsAndGridlines(
                g2, dataArea, axisStateMap, parentState);
        drawRendererMarkers(g2, dataArea, Layer.BACKGROUND);

        boolean foundData = drawDatasetsAndAnnotations(
                g2, dataArea, info, crosshairState);

        drawCrosshairs(
                g2, dataArea, validAnchor, orientation, crosshairState);

        if (!foundData) {
            drawNoDataMessage(g2, dataArea);
        }

        drawRendererMarkers(g2, dataArea, Layer.FOREGROUND);
        drawAnnotations(g2, dataArea, info);
    }
    finally {
        g2.setClip(originalClip);
        g2.setComposite(originalComposite);
    }

    drawOutline(g2, dataArea);
}

private boolean isTooSmallToDraw(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW
            || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private Rectangle2D prepareDataArea(Graphics2D g2, Rectangle2D area,
        PlotRenderingInfo info) {

    if (info != null) {
        info.setPlotArea(area);
    }

    getInsets().trim(area);
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);

    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }
    return dataArea;
}

private Point2D getValidAnchor(Point2D anchor, Rectangle2D dataArea) {
    return anchor != null && dataArea.contains(anchor) ? anchor : null;
}

private CrosshairState createCrosshairState(Point2D anchor,
        Rectangle2D dataArea, PlotOrientation orientation) {

    CrosshairState state = new CrosshairState();
    state.setCrosshairDistance(Double.POSITIVE_INFINITY);
    state.setAnchor(anchor);
    state.setAnchorX(Double.NaN);
    state.setAnchorY(Double.NaN);

    if (anchor != null) {
        setCrosshairAnchorValues(state, anchor, dataArea, orientation);
    }

    state.setCrosshairX(getDomainCrosshairValue());
    state.setCrosshairY(getRangeCrosshairValue());
    return state;
}

private void setCrosshairAnchorValues(CrosshairState state, Point2D anchor,
        Rectangle2D dataArea, PlotOrientation orientation) {

    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        state.setAnchorX(java2DToDomainValue(
                domainAxis, anchor, dataArea, orientation,
                getDomainAxisEdge()));
    }

    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        state.setAnchorY(java2DToRangeValue(
                rangeAxis, anchor, dataArea, orientation,
                getRangeAxisEdge()));
    }
}

private double java2DToDomainValue(ValueAxis axis, Point2D point,
        Rectangle2D dataArea, PlotOrientation orientation,
        RectangleEdge edge) {

    double coordinate = orientation == PlotOrientation.VERTICAL
            ? point.getX() : point.getY();
    return axis.java2DToValue(coordinate, dataArea, edge);
}

private double java2DToRangeValue(ValueAxis axis, Point2D point,
        Rectangle2D dataArea, PlotOrientation orientation,
        RectangleEdge edge) {

    double coordinate = orientation == PlotOrientation.VERTICAL
            ? point.getY() : point.getX();
    return axis.java2DToValue(coordinate, dataArea, edge);
}

private void configureDataAreaGraphics(Graphics2D g2,
        Rectangle2D dataArea) {

    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getForegroundAlpha()));
}

private void drawTickBandsAndGridlines(Graphics2D g2,
        Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {

    AxisState domainState = getAxisState(
            getDomainAxis(), axisStateMap, parentState);
    AxisState rangeState = getAxisState(
            getRangeAxis(), axisStateMap, parentState);

    if (domainState != null) {
        drawDomainTickBands(g2, dataArea, domainState.getTicks());
    }
    if (rangeState != null) {
        drawRangeTickBands(g2, dataArea, rangeState.getTicks());
    }
    if (domainState != null) {
        drawDomainGridlines(g2, dataArea, domainState.getTicks());
        drawZeroDomainBaseline(g2, dataArea);
    }
    if (rangeState != null) {
        drawRangeGridlines(g2, dataArea, rangeState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState getAxisState(ValueAxis axis, Map axisStateMap,
        PlotState parentState) {

    AxisState state = (AxisState) axisStateMap.get(axis);
    if (state == null && parentState != null) {
        state = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return state;
}

private void drawRendererMarkers(Graphics2D g2, Rectangle2D dataArea,
        Layer layer) {

    int rendererCount = this.renderers.size();
    for (int i = 0; i < rendererCount; i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (int i = 0; i < rendererCount; i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean drawDatasetsAndAnnotations(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info,
        CrosshairState crosshairState) {

    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        return drawDatasetsForward(
                g2, dataArea, info, crosshairState);
    }
    if (order == DatasetRenderingOrder.REVERSE) {
        return drawDatasetsReverse(
                g2, dataArea, info, crosshairState);
    }
    return false;
}

private boolean drawDatasetsForward(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState) {

    drawRendererAnnotations(
            g2, dataArea, info, Layer.BACKGROUND, false);

    boolean foundData = false;
    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState)
                || foundData;
    }

    drawRendererAnnotations(
            g2, dataArea, info, Layer.FOREGROUND, false);
    return foundData;
}

private boolean drawDatasetsReverse(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState) {

    drawRendererAnnotations(
            g2, dataArea, info, Layer.BACKGROUND, true);

    boolean foundData = false;
    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState)
                || foundData;
    }

    drawRendererAnnotations(
            g2, dataArea, info, Layer.FOREGROUND, true);
    return foundData;
}

private void drawRendererAnnotations(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info, Layer layer,
        boolean reverse) {

    int rendererCount = this.renderers.size();
    if (reverse) {
        for (int i = rendererCount - 1; i >= 0; i--) {
            drawRendererAnnotations(
                    g2, dataArea, info, layer, i, true);
        }
    }
    else {
        for (int i = 0; i < rendererCount; i++) {
            drawRendererAnnotations(
                    g2, dataArea, info, layer, i, false);
        }
    }
}

private void drawRendererAnnotations(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info, Layer layer,
        int rendererIndex, boolean requireDataset) {

    if (requireDataset && rendererIndex >= getDatasetCount()) {
        return;
    }

    XYItemRenderer renderer = getRenderer(rendererIndex);
    if (renderer == null) {
        return;
    }

    ValueAxis domainAxis = getDomainAxisForDataset(rendererIndex);
    ValueAxis rangeAxis = getRangeAxisForDataset(rendererIndex);
    renderer.drawAnnotations(
            g2, dataArea, domainAxis, rangeAxis, layer, info);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotOrientation orientation,
        CrosshairState crosshairState) {

    drawDomainCrosshair(
            g2, dataArea, anchor, orientation, crosshairState);
    drawRangeCrosshair(
            g2, dataArea, anchor, orientation, crosshairState);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotOrientation orientation,
        CrosshairState crosshairState) {

    int axisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis axis = getDomainAxis(axisIndex);
    RectangleEdge axisEdge = getDomainAxisEdge(axisIndex);

    if (!this.domainCrosshairLockedOnData && anchor != null) {
        crosshairState.setCrosshairX(java2DToDomainValue(
                axis, anchor, dataArea, orientation, axisEdge));
    }

    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(
                g2, dataArea, orientation, getDomainCrosshairValue(), axis,
                getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotOrientation orientation,
        CrosshairState crosshairState) {

    int axisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis axis = getRangeAxis(axisIndex);
    RectangleEdge axisEdge = getRangeAxisEdge(axisIndex);

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        crosshairState.setCrosshairY(java2DToRangeValue(
                axis, anchor, dataArea, orientation, axisEdge));
    }

    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(
                g2, dataArea, orientation, getRangeCrosshairValue(), axis,
                getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}