public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    // if the plot area is too small, just return...
    if (isPlotAreaTooSmall(area)) {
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

    CrosshairState crosshairState = setupCrosshairState(anchor, dataArea, orient);
    
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
            getForegroundAlpha()));

    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    drawGridAndBaseline(g2, dataArea, domainAxisState, rangeAxisState);

    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    boolean foundData = renderData(g2, dataArea, info, crosshairState);

    drawMarkers(g2, dataArea, Layer.FOREGROUND);

    drawCrosshairs(g2, dataArea, crosshairState, orient);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    drawAnnotations(g2, dataArea, info);
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);

    drawOutline(g2, dataArea);
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || 
           (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private CrosshairState setupCrosshairState(Point2D anchor, Rectangle2D dataArea, 
                                          PlotOrientation orient) {
    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = null;
    }
    
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);

    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (anchor != null) {
        updateCrosshairAnchorValues(crosshairState, anchor, dataArea, orient);
    }
    
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private void updateCrosshairAnchorValues(CrosshairState crosshairState, Point2D anchor,
                                       Rectangle2D dataArea, PlotOrientation orient) {
    ValueAxis domainAxis = getDomainAxis();
    if (domainAxis != null) {
        double x = calculateDomainValue(anchor, dataArea, orient, domainAxis);
        crosshairState.setAnchorX(x);
    }
    
    ValueAxis rangeAxis = getRangeAxis();
    if (rangeAxis != null) {
        double y = calculateRangeValue(anchor, dataArea, orient, rangeAxis);
        crosshairState.setAnchorY(y);
    }
}

private double calculateDomainValue(Point2D anchor, Rectangle2D dataArea, 
                                  PlotOrientation orient, ValueAxis domainAxis) {
    if (orient == PlotOrientation.VERTICAL) {
        return domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge());
    } else {
        return domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
    }
}

private double calculateRangeValue(Point2D anchor, Rectangle2D dataArea, 
                                 PlotOrientation orient, ValueAxis rangeAxis) {
    if (orient == PlotOrientation.VERTICAL) {
        return rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
    } else {
        return rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
    }
}

private AxisState getAxisState(Map axisStateMap, PlotState parentState, ValueAxis axis) {
    AxisState axisState = (AxisState) axisStateMap.get(axis);
    if (axisState == null && parentState != null) {
        axisState = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return axisState;
}

private void drawGridAndBaseline(Graphics2D g2, Rectangle2D dataArea, 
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

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderData(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, 
                         CrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderForward(g2, dataArea, info, crosshairState);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderReverse(g2, dataArea, info, crosshairState);
    }
    
    return foundData;
}

private boolean renderForward(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, 
                            CrosshairState crosshairState) {
    boolean foundData = false;
    
    // draw background annotations
    int rendererCount = this.renderers.size();
    for (int i = 0; i < rendererCount; i++) {
        drawBackgroundAnnotations(g2, dataArea, i);
    }

    // render data items...
    for (int i = 0; i < getDatasetCount(); i++) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    // draw foreground annotations
    for (int i = 0; i < rendererCount; i++) {
        drawForegroundAnnotations(g2, dataArea, i);
    }
    
    return foundData;
}

private boolean renderReverse(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, 
                            CrosshairState crosshairState) {
    boolean foundData = false;
    
    // draw background annotations
    int rendererCount = this.renderers.size();
    for (int i = rendererCount - 1; i >= 0; i--) {
        if (i < getDatasetCount()) {
            drawBackgroundAnnotations(g2, dataArea, i);
        }
    }

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    // draw foreground annotations
    for (int i = rendererCount - 1; i >= 0; i--) {
        if (i < getDatasetCount()) {
            drawForegroundAnnotations(g2, dataArea, i);
        }
    }
    
    return foundData;
}

private void drawBackgroundAnnotations(Graphics2D g2, Rectangle2D dataArea, int rendererIndex) {
    XYItemRenderer r = getRenderer(rendererIndex);
    if (r != null) {
        ValueAxis domainAxis = getDomainAxisForDataset(rendererIndex);
        ValueAxis rangeAxis = getRangeAxisForDataset(rendererIndex);
        r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.BACKGROUND, null);
    }
}

private void drawForegroundAnnotations(Graphics2D g2, Rectangle2D dataArea, int rendererIndex) {
    XYItemRenderer r = getRenderer(rendererIndex);
    if (r != null) {
        ValueAxis domainAxis = getDomainAxisForDataset(rendererIndex);
        ValueAxis rangeAxis = getRangeAxisForDataset(rendererIndex);
        r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis, Layer.FOREGROUND, null);
    }
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, 
                          PlotOrientation orient) {
    drawDomainCrosshair(g2, dataArea, crosshairState, orient);
    drawRangeCrosshair(g2, dataArea, crosshairState, orient);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, 
                               CrosshairState crosshairState, PlotOrientation orient) {
    int xAxisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);
    
    if (!this.domainCrosshairLockedOnData && crosshairState.getAnchor() != null) {
        double xx = calculateDomainCrosshairValue(crosshairState.getAnchor(), 
                                                dataArea, orient, xAxis, xAxisEdge);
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

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, 
                              CrosshairState crosshairState, PlotOrientation orient) {
    int yAxisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);
    
    if (!this.rangeCrosshairLockedOnData && crosshairState.getAnchor() != null) {
        double yy = calculateRangeCrosshairValue(crosshairState.getAnchor(), 
                                               dataArea, orient, yAxis, yAxisEdge);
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

private double calculateDomainCrosshairValue(Point2D anchor, Rectangle2D dataArea, 
                                           PlotOrientation orient, ValueAxis xAxis, 
                                           RectangleEdge xAxisEdge) {
    if (orient == PlotOrientation.VERTICAL) {
        return xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge);
    } else {
        return xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);
    }
}

private double calculateRangeCrosshairValue(Point2D anchor, Rectangle2D dataArea, 
                                          PlotOrientation orient, ValueAxis yAxis, 
                                          RectangleEdge yAxisEdge) {
    if (orient == PlotOrientation.VERTICAL) {
        return yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge);
    } else {
        return yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
    }
}