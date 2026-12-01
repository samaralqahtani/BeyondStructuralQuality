public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    // Check minimum size requirements
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    // Initialize plot rendering state
    PlotRenderingInfo renderState = initializePlotState(state, area);
    
    // Calculate drawing areas
    Rectangle2D dataArea = calculateDataArea(g2, area);
    renderState.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), renderState, null, null);

    // Draw background
    drawBackground(g2, dataArea);
    
    // Draw axes and gridlines
    Map axisStateMap = drawAxesAndGridlines(g2, area, dataArea, renderState);
    
    // Setup crosshair state
    CategoryCrosshairState crosshairState = setupCrosshairState(anchor, dataArea);
    
    // Render data with clipping
    renderWithDataClipping(g2, dataArea, renderState, crosshairState, parentState, axisStateMap);
    
    // Draw crosshairs
    drawCrosshairs(g2, dataArea, crosshairState);
    
    // Draw outline
    drawPlotOutline(g2, dataArea);
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || 
           area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW;
}

private PlotRenderingInfo initializePlotState(PlotRenderingInfo state, Rectangle2D area) {
    PlotRenderingInfo result = state;
    if (result == null) {
        result = new PlotRenderingInfo(null);
    }
    result.setPlotArea(area);
    
    RectangleInsets insets = getInsets();
    insets.trim(area);
    
    return result;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void drawBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
    }
}

private Map drawAxesAndGridlines(Graphics2D g2, Rectangle2D area, 
        Rectangle2D dataArea, PlotRenderingInfo state) {
    Map axisStateMap = drawAxes(g2, area, dataArea, state);
    drawDomainGridlines(g2, dataArea);
    return axisStateMap;
}

private CategoryCrosshairState setupCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    Point2D adjustedAnchor = adjustAnchorPoint(anchor, dataArea);
    
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(adjustedAnchor);
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (adjustedAnchor != null) {
        setValueAxisAnchor(crosshairState, adjustedAnchor, dataArea);
    }
    
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private Point2D adjustAnchorPoint(Point2D anchor, Rectangle2D dataArea) {
    if (anchor != null && !dataArea.contains(anchor)) {
        return ShapeUtilities.getPointInRectangle(anchor.getX(),
                anchor.getY(), dataArea);
    }
    return anchor;
}

private void setValueAxisAnchor(CategoryCrosshairState crosshairState, 
        Point2D anchor, Rectangle2D dataArea) {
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

private void renderWithDataClipping(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state, CategoryCrosshairState crosshairState,
        PlotState parentState, Map axisStateMap) {
    
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);
    
    try {
        // Set transparency
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));
        
        try {
            // Draw markers
            drawAllMarkers(g2, dataArea);
            
            // Render data
            boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);
            
            // Draw annotations
            drawAnnotations(g2, dataArea);
            
            if (!foundData) {
                drawNoDataMessage(g2, dataArea);
            }
            
            updateCrosshairDatasetIndex(crosshairState);
            
        } finally {
            g2.setComposite(originalComposite);
        }
    } finally {
        g2.setClip(savedClip);
    }
}

private void drawAllMarkers(Graphics2D g2, Rectangle2D dataArea) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea,
        PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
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
}

private void updateCrosshairDatasetIndex(CategoryCrosshairState crosshairState) {
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
        CategoryCrosshairState crosshairState) {
    drawDomainCrosshair(g2, dataArea, crosshairState);
    drawRangeCrosshair(g2, dataArea, crosshairState);
}

private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, 
        CategoryCrosshairState crosshairState) {
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
    
    if (isDomainCrosshairVisible() && columnKey != null) {
        int datasetIndex = crosshairState.getDatasetIndex();
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation,
                datasetIndex, rowKey, columnKey, stroke, paint);
    }
}

private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea,
        CategoryCrosshairState crosshairState) {
    // Implementation would continue here following the same pattern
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