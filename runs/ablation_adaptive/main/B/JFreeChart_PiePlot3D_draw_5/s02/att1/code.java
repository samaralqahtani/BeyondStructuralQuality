public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    Rectangle2D adjustedPlotArea = adjustPlotAreaForInsets(plotArea);
    if (info != null) {
        updatePlotAndDataArea(info, plotArea, adjustedPlotArea);
    }

    drawBackground(g2, adjustedPlotArea);
    g2.clip(adjustedPlotArea);

    double gapPercent = getInteriorGap();
    double labelPercent = getLabelGenerator() != null ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = adjustedPlotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = adjustedPlotArea.getHeight() * gapPercent * 2.0;

    double linkX = adjustedPlotArea.getX() + gapHorizontal / 2;
    double linkY = adjustedPlotArea.getY() + gapVertical / 2;
    double linkW = adjustedPlotArea.getWidth() - gapHorizontal;
    double linkH = adjustedPlotArea.getHeight() - gapVertical;

    if (isCircular()) {
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }

    PiePlotState state = initialise(g2, adjustedPlotArea, this, null, info);
    Rectangle2D linkArea = calculateLinkArea(linkX, linkY, linkW, linkH, state);
    Rectangle2D explodeArea = calculateExplodeArea(linkX, linkY, linkW, linkH, state);
    Rectangle2D pieArea = calculatePieArea(explodeArea, state);

    drawPieArea(g2, pieArea, state, adjustedPlotArea);

    g2.setClip(savedClip);
    drawOutline(g2, adjustedPlotArea);
}

private Rectangle2D adjustPlotAreaForInsets(Rectangle2D plotArea) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    return (Rectangle2D) plotArea.clone();
}

private void updatePlotAndDataArea(PlotRenderingInfo info, Rectangle2D plotArea, Rectangle2D adjustedPlotArea) {
    info.setPlotArea(plotArea);
    info.setDataArea(adjustedPlotArea);
}

private Rectangle2D calculateLinkArea(double linkX, double linkY, double linkW, double linkH, PiePlotState state) {
    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH * (1 - this.depthFactor));
    state.setLinkArea(linkArea);
    return linkArea;
}

private Rectangle2D calculateExplodeArea(double linkX, double linkY, double linkW, double linkH, PiePlotState state) {
    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0, linkY + vv / 2.0, linkW - hh, linkH - vv);
    state.setExplodedPieArea(explodeArea);
    return explodeArea;
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea, PiePlotState state) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    Rectangle2D pieArea = new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0, explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
    return pieArea;
}

private void drawPieArea(Graphics2D g2, Rectangle2D pieArea, PiePlotState state, Rectangle2D adjustedPlotArea) {
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(getDataset())) {
        drawNoDataMessage(g2, adjustedPlotArea);
        return;
    }

    if (dataset.getKeys().size() > adjustedPlotArea.getWidth()) {
        drawTooManyElementsMessage(g2, adjustedPlotArea);
        return;
    }

    if (isCircular()) {
        double min = Math.min(adjustedPlotArea.getWidth(), adjustedPlotArea.getHeight()) / 2;
        adjustedPlotArea = new Rectangle2D.Double(adjustedPlotArea.getCenterX() - min, adjustedPlotArea.getCenterY() - min, 2 * min, 2 * min);
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.size() == 0) {
        return;
    }

    drawPieSections(g2, pieArea, state, sectionKeys);
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D adjustedPlotArea) {
    String text = "Too many elements";
    Font sfont = new Font("dialog", Font.BOLD, 10);
    g2.setFont(sfont);
    FontMetrics fm = g2.getFontMetrics(sfont);
    int stringWidth = fm.stringWidth(text);
    g2.drawString(text, (int) (adjustedPlotArea.getX() + (adjustedPlotArea.getWidth() - stringWidth) / 2), (int) (adjustedPlotArea.getY() + (adjustedPlotArea.getHeight() / 2)));
}

private void drawPieSections(Graphics2D g2, Rectangle2D pieArea, PiePlotState state, List sectionKeys) {
    // (implementation of drawing pie sections)
}