public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    // if the plot area is too small, just return...
    if (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || 
        area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW) {
        return;
    }

    // record the plot area...
    if (info != null) {
        info.setPlotArea(area);
    }

    // adjust the drawing area for the plot insets (if any)...
    RectangleInsets insets = getInsets();
    insets.trim(area);

    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), info, null, null);
    if (info != null) {
        info.setDataArea(dataArea);
    }

    // draw the plot background and axes...
    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, info);

    PlotOrientation orient = getOrientation();

    // setup crosshair state
    CrosshairState crosshairState = setupCrosshairState(anchor, dataArea, orient);

    // save graphics state
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
            getForegroundAlpha()));

    // get axis states
    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    // draw gridlines and tick bands
    drawGridlinesAndTickbands(g2, dataArea, domainAxisState, rangeAxisState);

    // draw markers
    drawAllMarkers(g2, dataArea);

    // render data and annotations
    boolean foundData = renderDataAndAnnotations(g2, dataArea, info, crosshairState, orient);

    // draw crosshairs
    drawCrosshairs(g2, dataArea, crosshairState, orient, anchor);

    // draw no data message if needed
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    // restore graphics state and draw outline
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, dataArea);
}

private CrosshairState setupCrosshairState(Point2D anchor, Rectangle2D dataArea, 
                                          PlotOrientation orient) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);

    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (anchor != null && !dataArea.contains(anchor)) {
        crosshairState.setAnchor(null);
        return crosshairState;
    }
    
    if (anchor != null) {
        ValueAxis domainAxis = getDomainAxis();
        if (domainAxis != null) {
            double x;
            if (orient == PlotOrientation.VERTICAL) {
                x = domainAxis.java2DToValue(anchor.getX(), dataArea,
                        getDomainAxisEdge());
            } else {
                x = domainAxis.java2DToValue(anchor.getY(), dataArea,
                        getDomainAxisEdge());
            }
            crosshairState.setAnchorX(x);
        }
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y;
            if (orient == PlotOrientation.VERTICAL) {
                y = rangeAxis.java2DToValue(anchor.getY(), dataArea,
                        getRangeAxisEdge());
            } else {
                y = rangeAxis.java2DToValue(anchor.getX(), dataArea,
                        getRangeAxisEdge());
            }
            crosshairState.setAnchorY(y);
        }
    }
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private AxisState getAxisState(Map axisStateMap, PlotState parentState, ValueAxis axis) {
    AxisState axisState = (AxisState) axisStateMap.get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawGridlinesAndTickbands(Graphics2D g2, Rectangle2D dataArea,
                                     AxisState domainAxisState, AxisState rangeAxisState) {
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

private void drawAllMarkers(Graphics2D g2, Rectangle2D dataArea) {
    // draw background markers
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    
    // draw foreground markers
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
}

private boolean renderDataAndAnnotations(Graphics2D g2, Rectangle2D dataArea,
                                       PlotRenderingInfo info, 
                                       CrosshairState crosshairState,
                                       PlotOrientation orient) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderForward(g2, dataArea, info, crosshairState);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderReverse(g2, dataArea, info, crosshairState);
    }
    
    drawAnnotations(g2, dataArea, info);
    return foundData;
}

private boolean renderForward(Graphics2D g2, Rectangle2D dataArea,
                            PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    
    // draw background annotations
    int rendererCount = this.renderers.size();
    for (int i = 0; i < rendererCount; i++) {
        XYItemRenderer r = getRenderer(i);
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    Layer.BACKGROUND, info);
        }
    }

    // render data items...
    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState)
            || foundData;
    }

    // draw foreground annotations
    for (int i = 0; i < rendererCount; i++) {
        XYItemRenderer r = getRenderer(i);
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    Layer.FOREGROUND, info);
        }
    }
    
    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea,
                            PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    
    // draw background annotations
    int rendererCount = this.renderers.size();
    for (int i = rendererCount - 1; i >= 0; i--) {
        XYItemRenderer r = getRenderer(i);
        if (i >= getDatasetCount()) { // we need the dataset to make
            continue;                 // a link to the axes
        }
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    Layer.BACKGROUND, info);
        }
    }

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState)
            || foundData;
    }

    // draw foreground annotations
    for (int i = rendererCount - 1; i >= 0; i--) {
        XYItemRenderer r = getRenderer(i);
        if (i >= getDatasetCount()) { // we need the dataset to make
            continue;                 // a link to the axes
        }
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    Layer.FOREGROUND, info);
        }
    }
    
    return foundData;
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea,
                          CrosshairState crosshairState,
                          PlotOrientation orient, Point2D anchor) {
    // draw domain crosshair if required...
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

    // draw range crosshair if required...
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