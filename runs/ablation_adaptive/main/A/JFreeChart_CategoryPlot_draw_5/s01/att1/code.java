public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo state) {
    if (isAreaTooSmall(area)) {
        return;
    }
    state = prepareState(state, area);
    area = adjustAreaForInsets(area);
    Rectangle2D dataArea = calculateDataArea(g2, area);
    state.setDataArea(dataArea);
    drawBackground(g2, dataArea);
    Map axisStateMap = drawAxes(g2, area, dataArea, state);
    anchor = adjustAnchor(anchor, dataArea);
    CategoryCrosshairState crosshairState = prepareCrosshairState(anchor, dataArea);
    Shape savedClip = applyClip(g2, dataArea);
    drawGridlines(g2, dataArea, axisStateMap, parentState);
    drawMarkers(g2, dataArea, Layer.BACKGROUND);
    boolean foundData = renderData(g2, dataArea, state, crosshairState);
    drawMarkers(g2, dataArea, Layer.FOREGROUND);
    drawAnnotations(g2, dataArea);
    restoreGraphicsState(g2, savedClip, foundData, dataArea);
    updateCrosshairState(crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState);
    drawOutline(g2, dataArea);
}