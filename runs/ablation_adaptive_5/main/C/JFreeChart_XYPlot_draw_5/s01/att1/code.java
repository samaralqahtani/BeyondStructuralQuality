public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    if (isDrawAreaTooSmall(area)) {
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

    PlotOrientation orientation = getOrientation();
    Point2D validAnchor = getValidAnchor(anchor, dataArea);
    CrosshairState crosshairState = createDrawCrosshairState(
            validAnchor, dataArea, orientation);

    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    try {
        g2.clip(dataArea);
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        AxisState domainAxisState = getDrawAxisState(
                axisStateMap, getDomainAxis(), parentState);
        AxisState rangeAxisState = getDrawAxisState(
                axisStateMap, getRangeAxis(), parentState);

        drawAxisBandsAndGridlines(
                g2, dataArea, domainAxisState, rangeAxisState);
        drawRendererMarkers(g2, dataArea, Layer.BACKGROUND);

        boolean foundData = drawDatasetLayers(
                g2, dataArea, info, crosshairState);

        updateAndDrawCrosshairs(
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

private boolean isDrawAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW
            || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private Point2D getValidAnchor(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && dataArea.contains(anchor)) {
        return anchor;
    }
    return null;
}

private CrosshairState createDrawCrosshairState(Point2D anchor,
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

    double coordinate = anchor.getX();
    if (orientation != PlotOrientation.VERTICAL) {
        coordinate = anchor.getY();
    }
    return axis.java2DToValue(coordinate, dataArea, edge);
}

private double anchorToRangeValue(Point2D anchor, Rectangle2D dataArea,
        PlotOrientation orientation, ValueAxis axis, RectangleEdge edge) {

    double coordinate = anchor.getY();
    if (orientation != PlotOrientation.VERTICAL) {
        coordinate = anchor.getX();
    }
    return axis.java2DToValue(coordinate, dataArea, edge);
}

private AxisState getDrawAxisState(Map axisStateMap, ValueAxis axis,
        PlotState parentState) {

    AxisState state = (AxisState) axisStateMap.get(axis);
    if (state == null && parentState != null) {
        state = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return state;
}

private void drawAxisBandsAndGridlines(Graphics2D g2,
        Rectangle2D dataArea, AxisState domainAxisState,
        AxisState rangeAxisState) {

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

private boolean drawDatasetLayers(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState) {

    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        return drawDatasetLayersInOrder(
                g2, dataArea, info, crosshairState, false);
    }
    if (order == DatasetRenderingOrder.REVERSE) {
        return drawDatasetLayersInOrder(
                g2, dataArea, info, crosshairState, true);
    }
    return false;
}

private boolean drawDatasetLayersInOrder(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info,
        CrosshairState crosshairState, boolean reverse) {

    drawRendererAnnotationsInOrder(
            g2, dataArea, info, Layer.BACKGROUND, reverse);

    boolean foundData = renderDatasetsInOrder(
            g2, dataArea, info, crosshairState, reverse);

    drawRendererAnnotationsInOrder(
            g2, dataArea, info, Layer.FOREGROUND, reverse);

    return foundData;
}

private void drawRendererAnnotationsInOrder(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info, Layer layer,
        boolean reverse) {

    int rendererCount = this.renderers.size();
    int datasetCount = getDatasetCount();
    int first = reverse ? rendererCount - 1 : 0;
    int end = reverse ? -1 : rendererCount;
    int step = reverse ? -1 : 1;

    for (int i = first; i != end; i += step) {
        if (reverse && i >= datasetCount) {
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

private boolean renderDatasetsInOrder(Graphics2D g2,
        Rectangle2D dataArea, PlotRenderingInfo info,
        CrosshairState crosshairState, boolean reverse) {

    int datasetCount = getDatasetCount();
    int first = reverse ? datasetCount - 1 : 0;
    int end = reverse ? -1 : datasetCount;
    int step = reverse ? -1 : 1;
    boolean foundData = false;

    for (int i = first; i != end; i += step) {
        if (render(g2, dataArea, i, info, crosshairState)) {
            foundData = true;
        }
    }
    return foundData;
}

private void updateAndDrawCrosshairs(Graphics2D g2,
        Rectangle2D dataArea, Point2D anchor,
        PlotOrientation orientation, CrosshairState crosshairState) {

    updateAndDrawDomainCrosshair(
            g2, dataArea, anchor, orientation, crosshairState);
    updateAndDrawRangeCrosshair(
            g2, dataArea, anchor, orientation, crosshairState);
}

private void updateAndDrawDomainCrosshair(Graphics2D g2,
        Rectangle2D dataArea, Point2D anchor,
        PlotOrientation orientation, CrosshairState crosshairState) {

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

private void updateAndDrawRangeCrosshair(Graphics2D g2,
        Rectangle2D dataArea, Point2D anchor,
        PlotOrientation orientation, CrosshairState crosshairState) {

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