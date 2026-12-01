public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo state) {
    if (isAreaTooSmall(area)) {
        return;
    }

    state = initializeState(state, area);
    area = adjustAreaForInsets(area);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    state.setDataArea(dataArea);
    createAndAddEntity((Rectangle2D) dataArea.clone(), state, null, null);

    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);
    anchor = adjustAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState = initializeCrosshairState(anchor);
    adjustCrosshairStateForAnchor(crosshairState, anchor, dataArea);

    Shape savedClip = g2.getClip();
    g2.clip(dataArea);

    drawDomainGridlines(g2, dataArea);
    adjustRangeAxisState(g2, dataArea, parentState, axisStateMap);
    drawMarkers(g2, dataArea);
    boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);
    drawAnnotations(g2, dataArea);

    g2.setClip(savedClip);
    g2.setComposite(originalComposite);

    handleNoData(g2, dataArea, foundData);
    updateCrosshairState(crosshairState);
    drawCrosshairs(g2, dataArea, anchor, crosshairState);

    if (isOutlineVisible()) {
        drawOutline(g2, dataArea);
    }
}