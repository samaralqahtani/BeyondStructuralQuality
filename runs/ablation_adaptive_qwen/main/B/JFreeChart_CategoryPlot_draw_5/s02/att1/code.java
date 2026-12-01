public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state)
{

    // if the plot area is too small, just return...
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    // setup state and data area
    state = setupPlotState(state, area);
    Rectangle2D dataArea = calculateDataArea(g2, area, state);
    
    // draw background
    drawPlotBackground(g2, dataArea);
    
    // draw axes
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    // setup crosshair state
    CategoryCrosshairState crosshairState = setupCrosshairState(anchor, dataArea, yAxisEdge);
    
    // clip to data area and draw gridlines
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);
    
    drawDomainGridlines(g2, dataArea);
    drawRangeElements(g2, dataArea, axisStateMap, parentState);
    
    // draw markers
    drawAllMarkers(g2, dataArea);
    
    // render data
    boolean foundData = renderData(g2, dataArea, state, crosshairState);
    
    // draw annotations
    drawAnnotations(g2, dataArea);
    
    // restore graphics state
    g2.setClip(savedClip);
    
    // draw no data message if needed
    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }
    
    // update crosshairs and draw them
    updateAndDrawCrosshairs(g2, dataArea, crosshairState, anchor);
    
    // draw outline
    drawPlotOutline(g2, dataArea);

}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    boolean widthTooSmall = (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW);
    boolean heightTooSmall = (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
    return widthTooSmall || heightTooSmall;
}

private PlotRenderingInfo setupPlotState(PlotRenderingInfo state, Rectangle2D area) {
    if (state == null) {
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);
    
    // adjust the drawing area for the plot insets (if any)...
    RectangleInsets insets = getInsets();
    insets.trim(area);
    
    return state;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area, PlotRenderingInfo state) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);
    
    return dataArea;
}

private void drawPlotBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
    }
}

private CategoryCrosshairState setupCrosshairState(Point2D anchor, Rectangle2D dataArea, RectangleEdge yAxisEdge) {
    // the anchor point is typically the point where the mouse last
    // clicked - the crosshairs will be driven off this point...
    if (anchor != null && !dataArea.contains(anchor)) {
        anchor = ShapeUtilities.getPointInRectangle(anchor.getX(),
                anchor.getY(), dataArea);
    }
    
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);

    // specify the anchor X and Y coordinates in Java2D space
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (anchor != null) {
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y;
            if (getOrientation() == PlotOrientation.VERTICAL) {
                y = rangeAxis.java2DToValue(anchor.getY(), dataArea,
                        getRangeAxisEdge());
            } else {
                y = rangeAxis.java2DToValue(anchor.getX(), dataArea,
                        getRangeAxisEdge());
            }
            crosshairState.setAnchorY(y);
        }
    }
    
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private void drawRangeElements(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {
    AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
    if (rangeAxisState == null) {
        if (parentState != null) {
            rangeAxisState = (AxisState) parentState.getSharedAxisStates()
                    .get(getRangeAxis());
        }
    }
    if (rangeAxisState != null) {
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

private boolean renderData(Graphics2D g2, Rectangle2D dataArea, 
        PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    
    // set up the alpha-transparency...
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getForegroundAlpha()));

    boolean foundData = false;
    DatasetRenderingOrder order = getDatasetRenderingOrder();
    
    if (order == DatasetRenderingOrder.FORWARD) {
        for (int i = 0; i < this.datasets.size(); i++) {
            foundData = render(g2, dataArea, i, state, crosshairState)
                || foundData;
        }
    } else {  // DatasetRenderingOrder.REVERSE
        for (int i = this.datasets.size() - 1; i >= 0; i--) {
            foundData = render(g2, dataArea, i, state, crosshairState)
                || foundData;
        }
    }
    
    g2.setComposite(originalComposite);
    return foundData;
}

private void updateAndDrawCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
        CategoryCrosshairState crosshairState, Point2D anchor) {
        
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);

    // draw domain crosshair if required...
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
    
    if (isDomainCrosshairVisible() && columnKey != null) {
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation,
                datasetIndex, rowKey, columnKey, stroke, paint);
    }

    // draw range crosshair if required...
    ValueAxis yAxis = getRangeAxisForDataset(datasetIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge();
    
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy;
        if (getOrientation() == PlotOrientation.VERTICAL) {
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
        drawRangeCrosshair(g2, dataArea, getOrientation(), y, yAxis,
                stroke, paint);
    }
}

private void drawPlotOutline(Graphics2D g2, Rectangle2D dataArea) {
    if (isOutlineVisible()) {
        if (getRenderer() != null) {
            getRenderer().drawOutline(g2, this, dataArea);
        } else {
            drawOutline(g2, dataArea);
        }
    }
}