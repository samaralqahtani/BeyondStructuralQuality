public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    // Check minimum dimensions
    if (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || 
        area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW) {
        return;
    }

    // Initialize state
    PlotRenderingInfo renderInfo = initializeState(state, area);
    
    // Calculate drawing areas
    Rectangle2D dataArea = calculateDataArea(g2, area);
    renderInfo.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), renderInfo, null, null);

    // Draw background
    drawBackground(g2, dataArea, renderInfo);
    
    // Draw axes and gridlines
    Map axisStateMap = drawAxes(g2, area, dataArea, renderInfo);
    drawGridlines(g2, dataArea, axisStateMap, parentState);
    
    // Setup crosshair state
    CategoryCrosshairState crosshairState = createCrosshairState(anchor, dataArea);
    
    // Render data with clipping
    Shape savedClip = g2.getClip();
    try {
        g2.clip(dataArea);
        boolean foundData = renderData(g2, dataArea, renderInfo, crosshairState);
        
        // Draw markers and annotations
        drawMarkersAndAnnotations(g2, dataArea);
        
        if (!foundData) {
            drawNoDataMessage(g2, dataArea);
        }
        
        // Update crosshairs
        updateCrosshairs(crosshairState, renderInfo);
        drawCrosshairs(g2, dataArea, crosshairState, anchor);
        
        // Draw outline
        drawPlotOutline(g2, dataArea);
        
    } finally {
        g2.setClip(savedClip);
    }
}

private PlotRenderingInfo initializeState(PlotRenderingInfo state, Rectangle2D area) {
    PlotRenderingInfo result = state != null ? state : new PlotRenderingInfo(null);
    result.setPlotArea(area);
    return result;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    Rectangle2D trimmedArea = (Rectangle2D) area.clone();
    getInsets().trim(trimmedArea);
    
    AxisSpace space = calculateAxisSpace(g2, trimmedArea);
    Rectangle2D dataArea = space.shrink(trimmedArea, null);
    this.axisOffset.trim(dataArea);
    
    return dataArea;
}

private void drawBackground(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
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

private CategoryCrosshairState createCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    
    // Set anchor coordinates
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (anchor != null && !dataArea.contains(anchor)) {
        Point2D adjustedAnchor = ShapeUtilities.getPointInRectangle(
            anchor.getX(), anchor.getY(), dataArea);
        crosshairState.setAnchor(adjustedAnchor);
    }
    
    if (anchor != null) {
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = calculateAnchorY(anchor, dataArea, rangeAxis);
            crosshairState.setAnchorY(y);
        }
    }
    
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private double calculateAnchorY(Point2D anchor, Rectangle2D dataArea, ValueAxis rangeAxis) {
    if (getOrientation() == PlotOrientation.VERTICAL) {
        return rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
    } else {
        return rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
    }
}

private boolean renderData(Graphics2D g2, Rectangle2D dataArea, 
                          PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getForegroundAlpha()));
    
    try {
        boolean foundData = false;
        DatasetRenderingOrder order = getDatasetRenderingOrder();
        
        if (order == DatasetRenderingOrder.FORWARD) {
            for (int i = 0; i < this.datasets.size(); i++) {
                foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
            }
        } else {
            for (int i = this.datasets.size() - 1; i >= 0; i--) {
                foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
            }
        }
        
        return foundData;
    } finally {
        g2.setComposite(originalComposite);
    }
}

private void drawMarkersAndAnnotations(Graphics2D g2, Rectangle2D dataArea) {
    // Draw background markers
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    
    // Draw foreground markers
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    
    // Draw annotations
    drawAnnotations(g2, dataArea);
}

private void updateCrosshairs(CategoryCrosshairState crosshairState, 
                             PlotRenderingInfo renderInfo) {
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
    
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
                           CategoryCrosshairState crosshairState, Point2D anchor) {
    drawDomainCrosshairIfVisible(g2, dataArea, crosshairState);
    drawRangeCrosshairIfVisible(g2, dataArea, crosshairState, anchor);
}

private void drawDomainCrosshairIfVisible(Graphics2D g2, Rectangle2D dataArea, 
                                          CategoryCrosshairState crosshairState) {
    Comparable columnKey = crosshairState.getColumnKey();
    if (isDomainCrosshairVisible() && columnKey != null) {
        int datasetIndex = crosshairState.getDatasetIndex();
        Comparable rowKey = crosshairState.getRowKey();
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation, datasetIndex, 
                           rowKey, columnKey, stroke, paint);
    }
}

private void drawRangeCrosshairIfVisible(Graphics2D g2, Rectangle2D dataArea, 
                                        CategoryCrosshairState crosshairState, 
                                        Point2D anchor) {
    if (isRangeCrosshairVisible()) {
        ValueAxis yAxis = getRangeAxisForDataset(crosshairState.getDatasetIndex());
        RectangleEdge yAxisEdge = getRangeAxisEdge();
        
        double y = getRangeCrosshairValue();
        if (!this.rangeCrosshairLockedOnData && anchor != null) {
            y = calculateRangeCrosshairValue(anchor, dataArea, yAxis, yAxisEdge);
        }
        
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, getOrientation(), y, yAxis, stroke, paint);
        
        setRangeCrosshairValue(y, false);
    }
}

private double calculateRangeCrosshairValue(Point2D anchor, Rectangle2D dataArea, 
                                           ValueAxis yAxis, RectangleEdge yAxisEdge) {
    if (getOrientation() == PlotOrientation.VERTICAL) {
        return yAxis.java2DToValue(anchor.getY(), dataArea, yAxisEdge);
    } else {
        return yAxis.java2DToValue(anchor.getX(), dataArea, yAxisEdge);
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