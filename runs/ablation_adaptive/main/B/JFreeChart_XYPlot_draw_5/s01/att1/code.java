public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
        PlotState parentState, PlotRenderingInfo info) {

    if (isAreaTooSmall(area)) {
        return;
    }

    setupPlotArea(info, area);
    Rectangle2D dataArea = calculateDataArea(area, g2);
    setupCrosshairState(anchor, dataArea, g2);
    drawPlot(g2, area, dataArea, info, anchor);
}

private boolean isAreaTooSmall(Rectangle2D area) {
    return (area.getWidth() <= MINIMUM_WIDTH_TO_DRAW) || (area.getHeight() <= MINIMUM_HEIGHT_TO_DRAW);
}

private void setupPlotArea(PlotRenderingInfo info, Rectangle2D area) {
    if (info != null) {
        info.setPlotArea(area);
    }
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private Rectangle2D calculateDataArea(Rectangle2D area, Graphics2D g2) {
    AxisSpace space = calculateAxisSpace(g2, area);
    Rectangle2D dataArea = space.shrink(area, null);
    this.axisOffset.trim(dataArea);
    return dataArea;
}

private void setupCrosshairState(Point2D anchor, Rectangle2D dataArea, Graphics2D g2) {
    CrosshairState crosshairState = new CrosshairState();
    crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
    crosshairState.setAnchor(anchor);
    setCrosshairStateValues(crosshairState, dataArea, g2);
}

private void setCrosshairStateValues(CrosshairState crosshairState, Rectangle2D dataArea, Graphics2D g2) {
    // the rest of the code for setting up the crosshair state
}

private void drawPlot(Graphics2D g2, Rectangle2D area, Rectangle2D dataArea, PlotRenderingInfo info, Point2D anchor) {
    // the rest of the code for drawing the plot
}