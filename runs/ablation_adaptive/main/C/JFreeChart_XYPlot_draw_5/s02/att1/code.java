public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
            PlotState parentState, PlotRenderingInfo info) {

    if (isAreaTooSmall(area)) {
        return;
    }

    Rectangle2D dataArea = calculateDataArea(area, info);
    Map axisStateMap = drawBackgroundAndAxes(g2, area, dataArea, info);
    CrosshairState crosshairState = calculateCrosshairState(dataArea, anchor);
    Shape originalClip = g2.getClip();
    Composite originalComposite = g2.getComposite();

    g2.clip(dataArea);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    AxisState domainAxisState = getAxisState(axisStateMap, parentState, getDomainAxis());
    AxisState rangeAxisState = getAxisState(axisStateMap, parentState, getRangeAxis());

    drawTickBandsAndGridlines(g2, dataArea, domainAxisState, rangeAxisState);
    drawMarkers(g2, dataArea);
    boolean foundData = drawAnnotationsAndRenderDataItems(g2, dataArea, info, crosshairState);
    drawCrosshairs(g2, dataArea, crosshairState, foundData);

    g2.setClip(originalClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, dataArea);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private Rectangle2D calculateDataArea(Rectangle2D area, PlotRenderingInfo info) {
    // existing code to calculate dataArea
}

private Map drawBackgroundAndAxes(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info) {
    // existing code to draw background and axes
}

private CrosshairState calculateCrosshairState(Rectangle2D dataArea, Point2D anchor) {
    // existing code to calculate crosshairState
}

private AxisState getAxisState(Map axisStateMap, PlotState parentState, ValueAxis axis) {
    // existing code to get axis state
}

private void drawTickBandsAndGridlines(Graphics2D g2, Rectangle2D dataArea, AxisState domainAxisState, AxisState rangeAxisState) {
    // existing code to draw tick bands and gridlines
}

private void drawMarkers(Graphics2D g2, Rectangle2D dataArea) {
    // existing code to draw markers
}

private boolean drawAnnotationsAndRenderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, CrosshairState crosshairState) {
    // existing code to draw annotations and render data items
}

private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CrosshairState crosshairState, boolean foundData) {
    // existing code to draw crosshairs
}