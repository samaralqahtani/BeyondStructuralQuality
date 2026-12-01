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
    CategoryCrosshairState crosshairState = setupCrosshairState(anchor, dataArea);
    
    // clip to data area and draw gridlines
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);
    
    try {
        drawGridlines(g2, dataArea, axisStateMap, parentState);
        
        // draw markers
        drawAllMarkers(g2, dataArea);
        
        // render data
        boolean foundData = renderData(g2, dataArea, state, crosshairState);
        
        // draw annotations
        drawAnnotations(g2, dataArea);
        
        // handle no data case
        if (!foundData) {
            drawNoDataMessage(g2, dataArea);
        }
        
        // update crosshairs
        updateCrosshairs(crosshairState, dataArea, anchor);
        
        // draw crosshairs
        drawCrosshairs(g2, dataArea, crosshairState, anchor);
        
    } finally {
        // restore graphics state
        g2.setClip(savedClip);
    }
    
    // draw outline
    drawPlotOutline(g2, dataArea);
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || 
           (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private PlotRenderingInfo setupPlotState(PlotRenderingInfo state, Rectangle2D area) {
    if (state == null) {
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);
    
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

private CategoryCrosshairState setupCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    
    // specify the anchor X and Y coordinates in Java2D space
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (anchor != null) {
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = calculateAnchorY(rangeAxis, anchor, dataArea);
            crosshairState.setAnchorY(y);
        }
    }
    
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private double calculateAnchorY(ValueAxis rangeAxis, Point2D anchor, Rectangle2D dataArea) {
    if (getOrientation() == PlotOrientation.VERTICAL) {
        return rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
    } else {
        return rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
    }
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, 
                          PlotState parentState) {
    drawDomainGridlines(g2, dataArea);
    
    AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
    if (rangeAxisState == null && parentState != null) {
        rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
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

private boolean renderData(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, 
                          CategoryCrosshairState crosshairState) {
    // set up the alpha-transparency...
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    
    try {
        boolean foundData = false;
        DatasetRenderingOrder order = getDatasetRenderingOrder();
        
        if (order == DatasetRenderingOrder.FORWARD) {
            for (int i = 0; i < this.datasets.size(); i++) {
                foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
            }
        } else {  // DatasetRenderingOrder.REVERSE
            for (int i = this.datasets.size() - 1; i >= 0; i--) {
                foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
            }
        }
        
        return foundData;
    } finally {
        g2.setComposite(originalComposite);
    }
}

private void updateCrosshairs(CategoryCrosshairState crosshairState, Rectangle2D dataArea, 
                             Point2D anchor) {
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
    
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
    
    // update range crosshair value if not locked
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        ValueAxis yAxis = getRangeAxisForDataset(datasetIndex);
        double y = calculateAnchorY(yAxis, anchor, dataArea);
        crosshairState.setCrosshairY(y);
    }
    
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
                           CategoryCrosshairState crosshairState, Point2D anchor) {
    // draw domain crosshair if required
    Comparable columnKey = crosshairState.getColumnKey();
    if (isDomainCrosshairVisible() && columnKey != null) {
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        int datasetIndex = crosshairState.getDatasetIndex();
        Comparable rowKey = crosshairState.getRowKey();
        drawDomainCrosshair(g2, dataArea, this.orientation, datasetIndex, 
                           rowKey, columnKey, stroke, paint);
    }
    
    // draw range crosshair if required
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        ValueAxis yAxis = getRangeAxisForDataset(crosshairState.getDatasetIndex());
        drawRangeCrosshair(g2, dataArea, getOrientation(), y, yAxis, stroke, paint);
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