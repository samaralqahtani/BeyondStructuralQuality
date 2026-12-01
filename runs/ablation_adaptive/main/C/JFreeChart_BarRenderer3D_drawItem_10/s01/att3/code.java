private void drawBar3D(Rectangle2D bar, PlotOrientation orientation, int row, int column, Graphics2D g2, double barLength, CategoryItemRendererState state) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath bar3dRight = null;
    GeneralPath bar3dTop = null;
    if (barLength > 0.0) {
        bar3dRight = createRightPath(x2, y3, x2, y1, x3, y0, x3, y2);
        g2.setPaint(getDarkerPaint(row, column));
        g2.fill(bar3dRight);
    }

    bar3dTop = createTopPath(x0, y1, x1, y0, x3, y0, x2, y1);
    g2.fill(bar3dTop);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, bar3dRight, bar3dTop, row, column);
    }
}