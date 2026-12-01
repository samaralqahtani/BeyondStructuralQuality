public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state)
{

    // if the plot area is too small, just return...
    if (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || 
        area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW) {
        return;
    }

    // record the plot area...
    setupPlotState(g2, area, state);

    // adjust the drawing area for the plot insets (if any)...
    RectangleInsets insets = getInsets();
    insets.trim(area);

    // calculate the data area...
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);

    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);

    drawPlotBackground(g2, dataArea);
    
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    CategoryCrosshairState crosshairState = setupCrosshairState(anchor, dataArea);
    
    // don't let anyone draw outside the data area
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    drawGridlines(g2, dataArea, axisStateMap, parentState);

    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    // now render data items...
    boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);

    drawMarkers(g2, dataArea, Layer.FOREGROUND);

    // draw the annotations (if any)...
    drawAnnotations(g2, dataArea);

    g2.setClip(savedClip);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    updateCrosshairState(crosshairState, datasetIndex);
    
    drawCrosshairs(g2, dataArea, crosshairState, anchor, yAxisEdge);

    // draw an outline around the plot area...
    drawPlotOutline(g2, dataArea);

}

private void setupPlotState(Graphics2D g2, Rectangle2D area, PlotRenderingInfo state) {
    if (state == null) {
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);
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

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap, PlotState parentState) {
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

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        if (layer == Layer.BACKGROUND) {
            drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
        } else {
            drawDomainMarkers(g2, dataArea, i, Layer.FOREGROUND);
        }
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        if (layer == Layer.BACKGROUND) {
            drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
        } else {
            drawRangeMarkers(g2, dataArea, i, Layer.FOREGROUND);
        }
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, 
                                CategoryCrosshairState crosshairState) {
    boolean foundData = false;

    // set up the alpha-transparency...
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getForegroundAlpha()));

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

private void updateCrosshairState(CategoryCrosshairState crosshairState, int datasetIndex) {
    datasetIndex = crosshairState.getDatasetIndex();
    setCrosshairDatasetIndex(datasetIndex, false);

    // draw domain crosshair if required...
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    setDomainCrosshairRowKey(rowKey, false);
    setDomainCrosshairColumnKey(columnKey, false);
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState, 
                           Point2D anchor, RectangleEdge yAxisEdge) {
    // draw domain crosshair if required...
    Comparable rowKey = crosshairState.getRowKey();
    Comparable columnKey = crosshairState.getColumnKey();
    if (isDomainCrosshairVisible() && columnKey != null) {
        Paint paint = getDomainCrosshairPaint();
        Stroke stroke = getDomainCrosshairStroke();
        drawDomainCrosshair(g2, dataArea, this.orientation,
                crosshairState.getDatasetIndex(), rowKey, columnKey, stroke, paint);
    }

    // draw range crosshair if required...
    ValueAxis yAxis = getRangeAxisForDataset(crosshairState.getDatasetIndex());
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