public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    if (isTooSmallToDraw(area)) {
        return;
    }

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

    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);

    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = null;
    }

    PlotOrientation orientation = getOrientation();
    CrosshairState crosshairState = createCrosshairState(
            anchor, dataArea, orientation);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    try {
        g2.clip(dataArea);
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        drawAxisDecorations(g2, dataArea, axisStateMap, parentState);
        drawRendererMarkers(g2, dataArea, Layer.BACKGROUND);

        boolean foundData = drawDatasets(
                g2, dataArea, info, crosshairState);

        drawCrosshairs(g2, dataArea, anchor, orientation, crosshairState);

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

private CrosshairState createCrosshairState(Point2D anchor,
        Rectangle2D dataArea, PlotOrientation orientation) {

    CrosshairState state = new CrosshairState();
    state.setCrosshairDistance(Double.POSITIVE_INFINITY);
    state.setAnchor(anchor);
    state.setAnchorX(Double.NaN);
    state.setAnchorY(Double.NaN);

    if (anchor != null) {
        ValueAxis domainAxis = getDomainAxis();
        if (domainAxis != null) {
            state.setAnchorX(anchorToDomainValue(
                    anchor, dataArea, orientation, domainAxis,
                    getDomainAxisEdge()));
        }

        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            state.setAnchorY(anchorToRangeValue(
                    anchor, dataArea, orientation, rangeAxis,
                    getRangeAxisEdge()));
        }
    }

    state.setCrosshairX(getDomainCrosshairValue());
    state.setCrosshairY(getRangeCrosshairValue());
    return state;
}

private double anchorToDomainValue(Point2D anchor, Rectangle2D dataArea,
        PlotOrientation orientation, ValueAxis axis, RectangleEdge edge) {

    double coordinate = orientation == PlotOrientation.VERTICAL
            ? anchor.getX() : anchor.getY();
    return axis.java2DToValue(coordinate, dataArea, edge);
}

private double anchorToRangeValue(Point2D anchor, Rectangle2D dataArea,
        PlotOrientation orientation, ValueAxis axis, RectangleEdge edge) {

    double coordinate = orientation == PlotOrientation.VERTICAL
            ? anchor.getY() : anchor.getX();
    return axis.java2DToValue(coordinate, dataArea, edge);
}

private void drawAxisDecorations(Graphics2D g2, Rectangle2D dataArea,
        Map axisStateMap, PlotState parentState) {

    AxisState domainState = findAxisState(
            getDomainAxis(), axisStateMap, parentState);
    AxisState rangeState = findAxisState(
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

private AxisState findAxisState(ValueAxis axis, Map axisStateMap,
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
    int i;
    for (i = 0; i < rendererCount; i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (i = 0; i < rendererCount; i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean drawDatasets(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState) {

    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        drawRendererAnnotations(
                g2, dataArea, info, Layer.BACKGROUND, true);
        boolean foundData = renderDatasets(
                g2, dataArea, info, crosshairState, true);
        drawRendererAnnotations(
                g2, dataArea, info, Layer.FOREGROUND, true);
        return foundData;
    }

    if (order == DatasetRenderingOrder.REVERSE) {
        drawRendererAnnotations(
                g2, dataArea, info, Layer.BACKGROUND, false);
        boolean foundData = renderDatasets(
                g2, dataArea, info, crosshairState, false);
        drawRendererAnnotations(
                g2, dataArea, info, Layer.FOREGROUND, false);
        return foundData;
    }

    return false;
}

private void drawRendererAnnotations(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info, Layer layer,
        boolean forward) {

    int rendererCount = this.renderers.size();
    int start = forward ? 0 : rendererCount - 1;
    int end = forward ? rendererCount : -1;
    int increment = forward ? 1 : -1;

    for (int i = start; i != end; i += increment) {
        if (!forward && i >= getDatasetCount()) {
            continue;
        }

        XYItemRenderer renderer = getRenderer(i);
        if (renderer != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            renderer.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    layer, info);
        }
    }
}

private boolean renderDatasets(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState,
        boolean forward) {

    int datasetCount = getDatasetCount();
    int start = forward ? 0 : datasetCount - 1;
    int end = forward ? datasetCount : -1;
    int increment = forward ? 1 : -1;
    boolean foundData = false;

    for (int i = start; i != end; i += increment) {
        foundData = render(g2, dataArea, i, info, crosshairState)
                || foundData;
    }
    return foundData;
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
    RectangleEdge edge = getDomainAxisEdge(axisIndex);

    if (!this.domainCrosshairLockedOnData && anchor != null) {
        crosshairState.setCrosshairX(anchorToDomainValue(
                anchor, dataArea, orientation, axis, edge));
    }

    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);

    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, orientation,
                getDomainCrosshairValue(), axis,
                getDomainCrosshairStroke(), getDomainCrosshairPaint());
    }
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea,
        Point2D anchor, PlotOrientation orientation,
        CrosshairState crosshairState) {

    int axisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis axis = getRangeAxis(axisIndex);
    RectangleEdge edge = getRangeAxisEdge(axisIndex);

    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        crosshairState.setCrosshairY(anchorToRangeValue(
                anchor, dataArea, orientation, axis, edge));
    }

    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);

    if (isRangeCrosshairVisible()) {
        drawRangeCrosshair(g2, dataArea, orientation,
                getRangeCrosshairValue(), axis,
                getRangeCrosshairStroke(), getRangeCrosshairPaint());
    }
}