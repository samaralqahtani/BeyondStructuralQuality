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

    // handle anchor point and crosshairs
    CrosshairState crosshairState = setupCrosshairState(anchor, dataArea, orient);
    
    // set up graphics context
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    // get axis states
    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    // draw gridlines and tick bands
    drawGridlinesAndTickBands(g2, dataArea, domainAxisState, rangeAxisState);

    // draw markers
    drawAllMarkers(g2, dataArea);

    // render data and annotations
    boolean foundData = renderDataAndAnnotations(g2, dataArea, info, crosshairState);

    // draw crosshairs
    drawCrosshairs(g2, dataArea, orient, crosshairState, anchor);

    // draw no data message if needed
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    // draw remaining markers and annotations
    drawForegroundMarkers(g2, dataArea);
    drawAnnotations(g2, dataArea, info);
    
    // restore graphics context
    g2.setClip(originalClip);
    g2.setComposite(originalComposite);

    drawOutline(g2, dataArea);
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
        ValueAxis domainAxis = getDomainAxis();
        if (domainAxis != null) {
            double x = (orient == PlotOrientation.VERTICAL) ?
                domainAxis.java2DToValue(anchor.getX(), dataArea, getDomainAxisEdge()) :
                domainAxis.java2DToValue(anchor.getY(), dataArea, getDomainAxisEdge());
            crosshairState.setAnchorX(x);
        }
        
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = (orient == PlotOrientation.VERTICAL) ?
                rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge()) :
                rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
            crosshairState.setAnchorY(y);
        }
    }
    
    crosshairState.setCrosshairX(getDomainCrosshairValue());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    return crosshairState;
}

private AxisState getAxisState(Map axisStateMap, PlotState parentState, ValueAxis axis) {
    AxisState state = (AxisState) axisStateMap.get(axis);
    if (state == null && parentState != null) {
        state = (AxisState) parentState.getSharedAxisStates().get(axis);
    }
    return state;
}

private void drawGridlinesAndTickBands(Graphics2D g2, Rectangle2D dataArea,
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
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
}

private boolean renderDataAndAnnotations(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo info, CrosshairState crosshairState) {
    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    
    if (order == DatasetRenderingOrder.FORWARD) {
        foundData = renderForward(g2, dataArea, info, crosshairState);
    } else if (order == DatasetRenderingOrder.REVERSE) {
        foundData = renderReverse(g2, dataArea, info, crosshairState);
    }
    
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
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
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
        if (i >= getDatasetCount()) {
            continue;
        }
        if (r != null) {
            ValueAxis domainAxis = getDomainAxisForDataset(i);
            ValueAxis rangeAxis = getRangeAxisForDataset(i);
            r.drawAnnotations(g2, dataArea, domainAxis, rangeAxis,
                    Layer.BACKGROUND, info);
        }
    }

    for (int i = getDatasetCount() - 1; i >= 0; i--) {
        foundData = render(g2, dataArea, i, info, crosshairState) || foundData;
    }

    // draw foreground annotations
    for (int i = rendererCount - 1; i >= 0; i--) {
        XYItemRenderer r = getRenderer(i);
        if (i >= getDatasetCount()) {
            continue;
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

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, PlotOrientation orient,
        CrosshairState crosshairState, Point2D anchor) {
    drawDomainCrosshair(g2, dataArea, orient, crosshairState, anchor);
    drawRangeCrosshair(g2, dataArea, orient, crosshairState, anchor);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, 
        PlotOrientation orient, CrosshairState crosshairState, Point2D anchor) {
    int xAxisIndex = crosshairState.getDomainAxisIndex();
    ValueAxis xAxis = getDomainAxis(xAxisIndex);
    RectangleEdge xAxisEdge = getDomainAxisEdge(xAxisIndex);
    
    if (!this.domainCrosshairLockedOnData && anchor != null) {
        double xx = (orient == PlotOrientation.VERTICAL) ?
            xAxis.java2DToValue(anchor.getX(), dataArea, xAxisEdge) :
            xAxis.java2DToValue(anchor.getY(), dataArea, xAxisEdge);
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
        PlotOrientation orient, CrosshairState crosshairState, Point2D anchor) {
    int yAxisIndex = crosshairState.getRangeAxisIndex();
    ValueAxis yAxis = getRangeAxis(yAxisIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge(yAxisIndex);
    
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = (orient == PlotOrientation.VERTICAL) ?
            yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge) :
            yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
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

private void drawForegroundMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
}