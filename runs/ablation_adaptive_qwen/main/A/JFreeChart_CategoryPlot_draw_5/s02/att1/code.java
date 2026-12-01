public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state) {

    // Check minimum dimensions
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    // Initialize state
    PlotRenderingInfo plotState = initializePlotState(state, area);
    
    // Calculate drawing areas
    RectangleInsets insets = getInsets();
    insets.trim(area);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    plotState.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), plotState, null, null);

    // Draw background
    drawPlotBackground(g2, dataArea);

    // Draw axes and gridlines
    Map axisStateMap = drawAxes(g2, area, dataArea, plotState);
    drawGridlines(g2, dataArea, axisStateMap, parentState);

    // Handle crosshair state
    CategoryCrosshairState crosshairState = createCrosshairState(anchor, dataArea);
    
    // Render data with clipping
    renderPlotData(g2, dataArea, plotState, crosshairState);

    // Draw crosshairs
    drawCrosshairs(g2, dataArea, crosshairState, anchor);

    // Draw outline
    drawPlotOutline(g2, dataArea);
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || 
           (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private PlotRenderingInfo initializePlotState(PlotRenderingInfo state, Rectangle2D area) {
    PlotRenderingInfo plotState = state;
    if (plotState == null) {
        plotState = new PlotRenderingInfo(null);
    }
    plotState.setPlotArea(area);
    return plotState;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void drawPlotBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
    }
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, 
                          PlotState parentState) {
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);
    
    try {
        drawDomainGridlines(g2, dataArea);
        
        AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
        if (rangeAxisState == null && parentState != null) {
            rangeAxisState = (AxisState) parentState.getSharedAxisStates()
                    .get(getRangeAxis());
        }
        if (rangeAxisState != null) {
            drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
            drawZeroRangeBaseline(g2, dataArea);
        }
    } finally {
        g2.setClip(savedClip);
    }
}

private CategoryCrosshairState createCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    
    // Set anchor coordinates
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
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

private void renderPlotData(Graphics2D g2, Rectangle2D dataArea, 
                           PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);
    
    try {
        // Draw markers
        drawAllMarkers(g2, dataArea, Layer.BACKGROUND);
        
        // Render data items
        boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);
        
        // Draw foreground markers
        drawAllMarkers(g2, dataArea, Layer.FOREGROUND);
        
        // Draw annotations
        drawAnnotations(g2, dataArea);
        
        if (!foundData) {
            drawNoDataMessage(g2, dataArea);
        }
    } finally {
        g2.setClip(savedClip);
    }
}

private void drawAllMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        if (layer == Layer.BACKGROUND) {
            drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
            drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
        } else {
            drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
            drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
        }
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, 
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

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
                           CategoryCrosshairState crosshairState, Point2D anchor) {
    // Update dataset index
    int datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
    
    // Draw domain crosshair
    drawDomainCrosshairIfVisible(g2, dataArea, crosshairState, datasetIndex);
    
    // Draw range crosshair
    drawRangeCrosshairIfVisible(g2, dataArea, crosshairState, anchor, datasetIndex);
}

private void drawDomainCrosshairIfVisible(Graphics2D g2, Rectangle2D dataArea,
                                         CategoryCrosshairState crosshairState, 
                                         int datasetIndex) {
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
}

private void drawRangeCrosshairIfVisible(Graphics2D g2, Rectangle2D dataArea,
                                         CategoryCrosshairState crosshairState, 
                                         Point2D anchor, int datasetIndex) {
    ValueAxis yAxis = getRangeAxisForDataset(datasetIndex);
    RectangleEdge yAxisEdge = getRangeAxisEdge();
    
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        double yy = calculateRangeCrosshairValue(anchor, dataArea, yAxis, yAxisEdge);
        crosshairState.setCrosshairY(yy);
    }
    
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
    
    if (isRangeCrosshairVisible()) {
        double y = getRangeCrosshairValue();
        Paint paint = getRangeCrosshairPaint();
        Stroke stroke = getRangeCrosshairStroke();
        drawRangeCrosshair(g2, dataArea, getOrientation(), y, yAxis, stroke, paint);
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