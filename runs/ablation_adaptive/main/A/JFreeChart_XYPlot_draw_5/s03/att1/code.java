public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    if (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW) {
        return;
    }

    if (info != null) {
        info.setPlotArea(area);
    }

    RectangleInsets insets = getInsets();
    insets.trim(area);

    Rectangle2D dataArea = calculateDataArea(area, g2);
    if (info != null) {
        info.setDataArea(dataArea);
    }

    drawBackgroundAndAxes(g2, dataArea, area, info);

    PlotOrientation orient = getOrientation();
    CrosshairState crosshairState = createCrosshairState(anchor, dataArea, orient);

    Map axisStateMap = drawAxes(g2, area, dataArea, info);
    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);

    drawMarkers(g2, dataArea);

    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);

    drawCrosshairs(g2, dataArea, orient, crosshairState);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawAnnotations(g2, dataArea, info);
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);

    drawOutline(g2, dataArea);
}

private Rectangle2D calculateDataArea(Rectangle2D area, Graphics2D g2) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    return dataArea;
}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D dataArea, Rectangle2D area, PlotRenderingInfo info) {
    drawBackground(g2, dataArea);
    drawAxes(g2, area, dataArea, info);
}

private CrosshairState createCrosshairState(Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    setAnchorValues(crosshairState, anchor, dataArea, orient);
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private void setAnchorValues(CrosshairState crosshairState, Point2D anchor, Rectangle2D dataArea, PlotOrientation orient) {
    if (anchor != null) {
        setAnchorValueForAxis(crosshairState, getDomainAxis(), anchor, dataArea, getDomainAxisEdge(), orient, true);
        setAnchorValueForAxis(crosshairState, getRangeAxis(), anchor, dataArea, getRangeAxisEdge(), orient, false);
    }
}

private void setAnchorValueForAxis(CrosshairState crosshairState, ValueAxis axis, Point2D anchor, Rectangle2D dataArea, RectangleEdge edge, PlotOrientation orient, boolean isDomainAxis) {
    if (axis != null) {
        double value;
        if (orient == PlotOrientation.VERTICAL) {
            value = isDomainAxis ? axis.java2DToValue(anchor.getX(), dataArea, edge) : axis.java2DToValue(anchor.getY(), dataArea, edge);
        } else {
            value = isDomainAxis ? axis.java2DToValue(anchor.getY(), dataArea, edge) : axis.java2DToValue(anchor.getX(), dataArea, edge);
        }
        if (isDomainAxis) {
            crosshairState.setAnchorX(value);
        } else {
            crosshairState.setAnchorY(value);
        }
    }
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
    int rendererCount = this.renderers.size();
    int datasetCount = getDatasetCount();
    int start = order == DatasetRenderingOrder.FORWARD ? 0 : rendererCount - 1;
    int end = order == DatasetRenderingOrder.FORWARD ? rendererCount : -1;
    int step = order == DatasetRenderingOrder.FORWARD ? 1 : -1;

    for (int i = start; i != end; i += step) {
        if (i < datasetCount) {
            XYItemRenderer r = getRenderer(i);
            if (r != null) {
                ValueAxis domainAxis = getDomainAxisForDataset(i);
                ValueAxis rangeAxis = getRangeAxisForDataset(i);
                r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, info);
                foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
                r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, info);
            }
        }
    }
    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState) {
    drawCrosshair(g2, dataArea, orient, crosshairState, getDomainAxis(crosshairState.getDomainAxisIndex()), getDomainAxisEdge(crosshairState.getDomainAxisIndex()), this.domainCrosshairLockedOnData, getDomainCrosshairValue(), getDomainCrosshairStroke(), getDomainCrosshairPaint());
    drawCrosshair(g2, dataArea, orient, crosshairState, getRangeAxis(crosshairState.getRangeAxisIndex()), getRangeAxisEdge(crosshairState.getRangeAxisIndex()), this.rangeCrosshairLockedOnData, getRangeCrosshairValue(), getRangeCrosshairStroke(), getRangeCrosshairPaint());
}

private void drawCrosshair(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient, CrosshairState crosshairState, ValueAxis axis, RectangleEdge axisEdge, boolean crosshairLockedOnData, double crosshairValue, Stroke crosshairStroke, Paint crosshairPaint) {
    if (!crosshairLockedOnData && anchor != null) {
        double value;
        if (orient == PlotOrientation.VERTICAL) {
            value = axis.java2DToValue(anchor.getX(), dataArea, axisEdge);
        } else {
            value = axis.java2DToValue(anchor.getY(), dataArea, axisEdge);
        }
        crosshairState.setCrosshairX(value);
    }
    setDomainCrosshairValue(crosshairState.getCrosshairX(), false);
    if (isDomainCrosshairVisible()) {
        drawDomainCrosshair(g2, dataArea, orient, crosshairValue, axis, crosshairStroke, crosshairPaint);
    }
}