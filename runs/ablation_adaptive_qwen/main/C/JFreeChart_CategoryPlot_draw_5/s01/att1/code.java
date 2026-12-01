public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo state)
{

    // if the plot area is too small, just return...
    if (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW || 
        area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW) {
        return;
    }

    // record the plot area...
    if (state == null) {
        // if the incoming state is null, no information will be passed
        // back to the caller - but we create a temporary state to record
        // the plot area, since that is used later by the axes
        state = new PlotRenderingInfo(null);
    }
    state.setPlotArea(area);

    // adjust the drawing area for the plot insets (if any)...
    RectangleInsets insets = getInsets();
    insets.trim(area);

    // calculate the data area...
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);

    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);

    drawBackgroundAndAxes(g2, area, dataArea, state, anchor);

    // don't let anyone draw outside the data area
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    drawGridlines(g2, dataArea, state, parentState);

    // draw the markers...
    drawMarkers(g2, dataArea, Layer.BACKGROUND);

    // now render data items...
    boolean foundData = renderDataItems(g2, dataArea, state);

    // draw the foreground markers...
    drawMarkers(g2, dataArea, Layer.FOREGROUND);

    // draw the annotations (if any)...
    drawAnnotations(g2, dataArea);

    g2.setClip(savedClip);

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    handleCrosshairs(g2, dataArea, state, anchor);

    // draw an outline around the plot area...
    drawOutlineIfNeeded(g2, dataArea);

}

private void drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, 
        Rectangle2D dataArea, PlotRenderingInfo state, Point2D anchor) {
        
    // if there is a renderer, it draws the background, otherwise use the
    // default background...
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    }
    else {
        drawBackground(g2, dataArea);
    }
}

private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, 
        PlotRenderingInfo state, PlotState parentState) {
    
    drawDomainGridlines(g2, dataArea);

    Map axisStateMap = state.getAxisStateMap();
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

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea, Layer layer) {
    for (int i = 0; i < this.renderers.size(); i++) {
        drawDomainMarkers(g2, dataArea, i, layer);
    }
    for (int i = 0; i < this.renderers.size(); i++) {
        drawRangeMarkers(g2, dataArea, i, layer);
    }
}

private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, 
        PlotRenderingInfo state) {
        
    boolean foundData = false;

    // set up the alpha-transparency...
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getForegroundAlpha()));

    DatasetRenderingOrder order = getDatasetRenderingOrder();
    if (order == DatasetRenderingOrder.FORWARD) {
        for (int i = 0; i < this.datasets.size(); i++) {
            foundData = render(g2, dataArea, i, state, createCrosshairState(anchor, dataArea))
                || foundData;
        }
    }
    else {  // DatasetRenderingOrder.REVERSE
        for (int i = this.datasets.size() - 1; i >= 0; i--) {
            foundData = render(g2, dataArea, i, state, createCrosshairState(anchor, dataArea))
                || foundData;
        }
    }
    
    g2.setComposite(originalComposite);
    return foundData;
}

private CategoryCrosshairState createCrosshairState(Point2D anchor, Rectangle2D dataArea) {
    CategoryCrosshairState crosshairState = new CategoryCrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);

    // specify the anchor X and Y coordinates in Java2D space, for the
    // cases where these are not updated during rendering (i.e. no lock
    // on data)
    crosshairState.setAnchorX(Double.NaN);
    crosshairState.setAnchorY(Double.NaN);
    if (anchor != null) {
        ValueAxis rangeAxis = getRangeAxis();
        if (rangeAxis != null) {
            double y;
            if (getOrientation() == PlotOrientation.VERTICAL) {
                y = rangeAxis.java2DToValue(anchor.getY(), dataArea,
                        getRangeAxisEdge());
            }
            else {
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

private void handleCrosshairs(Graphics2D g2, Rectangle2D dataArea, 
        PlotRenderingInfo state, Point2D anchor) {
        
    CategoryCrosshairState crosshairState = state.getCrosshairState();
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
        }
        else {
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

private void drawOutlineIfNeeded(Graphics2D g2, Rectangle2D dataArea) {
    if (isOutlineVisible()) {
        if (getRenderer() != null) {
            getRenderer().drawOutline(g2, this, dataArea);
        }
        else {
            drawOutline(g2, dataArea);
        }
    }
}