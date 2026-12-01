public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo state) {
    if (isAreaTooSmall(area)) {
        return;
    }

    state = initializePlotArea(state, area);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);

    drawPlotBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);

    anchor = adjustAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState = initializeCrosshairState(anchor);
    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    drawGridlines(g2, dataArea, axisStateMap, parentState);
    drawMarkers(g2, dataArea);
    boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);

    drawAnnotations(g2, dataArea);
    g2.setClip(savedClip);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    if (!foundData) {
        drawNoDataMessage(g2, dataArea);
    }

    updateCrosshairValues(crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState);

    if (isOutlineVisible()) {
        drawPlotOutline(g2, dataArea);
    }
}

private void drawPlotBackground(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawBackground(g2, this, dataArea);
    } else {
        super.drawBackground(g2, dataArea);
    }
}

private void drawPlotOutline(Graphics2D g2, Rectangle2D dataArea) {
    if (getRenderer() != null) {
        getRenderer().drawOutline(g2, this, dataArea);
    } else {
        super.drawOutline(g2, dataArea);
    }
}