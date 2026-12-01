public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state)
{
    if (isPlotAreaTooSmall(area)) {
        return;
    }

    PlotRenderingInfo renderingState = initializeRenderingState(state, area);
    Rectangle2D dataArea = calculateDataArea(g2, area, renderingState);
    
    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, renderingState);
    
    CategoryCrosshairState crosshairState = createCrosshairState(anchor, dataArea);
    
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);
    
    try {
        drawGridlines(g2, dataArea, axisStateMap, parentState);
        drawMarkers(g2, dataArea, Layer.BACKGROUND);
        
        boolean foundData = renderData(g2, dataArea, renderingState, crosshairState);
        
        drawMarkers(g2, dataArea, Layer.FOREGROUND);
        drawAnnotations(g2, dataArea);
        
        if (!foundData) {
            drawNoDataMessage(g2, dataArea);
        }
        
        updateCrosshairs(crosshairState, datasetIndex, anchor, dataArea);
        drawCrosshairs(g2, dataArea, crosshairState, anchor);
        
        drawPlotOutline(g2, dataArea);
    } finally {
        g2.setClip(savedClip);
    }
}

private boolean isPlotAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || 
           (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private PlotRenderingInfo initializeRenderingState(PlotRenderingInfo state, Rectangle2D area) {
    PlotRenderingInfo result = (state != null) ? state : new PlotRenderingInfo(null);
    result.setPlotArea(area);
    return result;
}

private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area, PlotRenderingInfo state) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);
    
    return dataArea;
}

private void drawBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        drawBackground(g2, dataArea);
    }
}

private CategoryCrosshairState createCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    
    if (anchor != null) {
        if (!dataArea.contains(anchor)) {
            anchor = ShapeUtilities.getPointInRectangle(anchor.getX(),
                    anchor.getY(), dataArea);
        }
        
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y = calculateRangeAxisValue(rangeAxis, anchor, dataArea);
            crosshairState.setAnchorY(y);
        }
    }
    
    crosshairState.setRowKey(getDomainCrosshairRowKey());
    crosshairState.setColumnKey(getDomainCrosshairColumnKey());
    crosshairState.setCrosshairY(getRangeCrosshairValue());
    
    return crosshairState;
}

private double calculateRangeAxisValue(ValueAxis rangeAxis, Point2D anchor, Rectangle2D dataArea) {
    if (getOrientation() == PlotOrientation.VERTICAL) {
        return rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
    } else {
        return rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
    }
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, 
        PlotState parentState) {
    drawDomainGridlines(g2, dataArea);
    
    AxisState rangeAxisState = getRangeAxisState(axisStateMap, parentState);
    if (rangeAxisState != null) {
        drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
        drawZeroRangeBaseline(g2, dataArea);
    }
}

private AxisState getRangeAxisState(Map axisStateMap, PlotState parentState) {
    AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
    if (rangeAxisState == null && parentState != null) {
        rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
    }
    return rangeAxisState;
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    int rendererCount = this.renderers.size();
    for (int i = 0; i < rendererCount; i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (int i = 0; i < rendererCount; i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderData(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state,
        CategoryCrosshairState crosshairState) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    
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

private void updateCrosshairs(CategoryCrosshairState crosshairState, int datasetIndex,
        Point2D anchor, Rectangle2D dataArea) {
    datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);
    
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
    
    if (!this.rangeCrosshairLockedOnData && anchor != null) {
        ValueAxis yAxis = getRangeAxisForDataset(datasetIndex);
        RectangleEdge yAxisEdge = getRangeAxisEdge();
        double yy = calculateRangeAxisValue(yAxis, anchor, dataArea);
        crosshairState.setCrosshairY(yy);
    }
    
    setRangeCrosshairValue(crosshairState.getCrosshairY(), false);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
        CategoryCrosshairState crosshairState, Point2D anchor) {
    // Draw domain crosshair
    Comparable columnKey = crosshairState.getColumnKey();
    if (isDomainCrosshairVisible() && columnKey != null) {
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation,
                crosshairState.getDatasetIndex(), crosshairState.getRowKey(), 
                columnKey, stroke, paint);
    }
    
    // Draw range crosshair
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