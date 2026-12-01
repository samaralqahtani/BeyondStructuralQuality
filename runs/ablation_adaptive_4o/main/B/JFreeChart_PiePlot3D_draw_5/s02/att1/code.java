public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    // Adjust plot area for insets
    plotArea = adjustPlotAreaForInsets(plotArea, info);

    // Draw background and set clipping
    drawBackground(g2, plotArea);
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    // Calculate interior and label gaps
    double[] gaps = calculateGaps(plotArea);
    double gapHorizontal = gaps[0];
    double gapVertical = gaps[1];

    // Adjust for circular pie chart
    Rectangle2D linkArea = adjustForCircular(plotArea, gapHorizontal, gapVertical);

    // Initialize plot state
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    setupLinkArea(state, linkArea);

    // Draw debug visuals if enabled
    drawDebugVisuals(g2, plotArea, linkArea);

    // Calculate explode and pie areas
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);

    // Update state with pie dimensions
    updatePieState(state, pieArea);

    // Handle empty or null dataset
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    // Handle too many elements
    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    // Adjust for circular pie chart
    plotArea = adjustCircularPlotArea(plotArea);

    // Prepare arcs for pie sections
    List<Arc2D.Double> arcList = preparePieArcs(dataset, pieArea);

    // Draw pie sections and sides
    drawPieSectionsAndSides(g2, pieArea, arcList, state);

    // Draw labels
    drawLabels(g2, dataset, state, plotArea, linkArea);

    // Restore original graphics state
    g2.setClip(savedClip);
    drawOutline(g2, plotArea);
}

// Helper methods

private Rectangle2D adjustPlotAreaForInsets(Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
    return plotArea;
}

private double[] calculateGaps(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;
    return new double[]{gapHorizontal, gapVertical};
}

private Rectangle2D adjustForCircular(Rectangle2D plotArea, double gapHorizontal, double gapVertical) {
    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;

    if (isCircular()) {
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }
    return new Rectangle2D.Double(linkX, linkY, linkW, linkH);
}

private void setupLinkArea(PiePlotState state, Rectangle2D linkArea) {
    Rectangle2D adjustedLinkArea = new Rectangle2D.Double(linkArea.getX(), linkArea.getY(),
            linkArea.getWidth(), linkArea.getHeight() * (1 - this.depthFactor));
    state.setLinkArea(adjustedLinkArea);
}

private void drawDebugVisuals(Graphics2D g2, Rectangle2D plotArea, Rectangle2D linkArea) {
    if (DEBUG_DRAW_INTERIOR) {
        g2.setPaint(Color.lightGray);
        g2.draw(plotArea);
    }
    if (DEBUG_DRAW_LINK_AREA) {
        g2.setPaint(Color.blue);
        g2.draw(linkArea);
    }
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea) {
    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0,
            linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private void updatePieState(PiePlotState state, Rectangle2D pieArea) {
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
}

private void handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    drawNoDataMessage(g2, plotArea);
    g2.setClip(savedClip);
    drawOutline(g2, plotArea);
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);
    int stringWidth = fm.stringWidth(text);
    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2),
            (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private Rectangle2D adjustCircularPlotArea(Rectangle2D plotArea) {
    if (isCircular()) {
        double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
        return new Rectangle2D.Double(plotArea.getCenterX() - min, plotArea.getCenterY() - min,
                2 * min, 2 * min);
    }
    return plotArea;
}

private List<Arc2D.Double> preparePieArcs(PieDataset dataset, Rectangle2D pieArea) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    for (Object keyObj : dataset.getKeys()) {
        Comparable key = (Comparable) keyObj;
        Number dataValue = dataset.getValue(key);
        if (dataValue == null || dataValue.doubleValue() <= 0) {
            arcList.add(null);
            continue;
        }
        double value = dataValue.doubleValue();
        double startAngle = getStartAngle();
        double direction = getDirection().getFactor();
        double angle1 = startAngle + (direction * (runningTotal * 360)) / totalValue;
        double angle2 = startAngle + (direction * (runningTotal + value) * 360) / totalValue;

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY(),
                    pieArea.getWidth(), pieArea.getHeight(), angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }
    return arcList;
}

private void drawPieSectionsAndSides(Graphics2D g2, Rectangle2D pieArea, List<Arc2D.Double> arcList, PiePlotState state) {
    // Draw bottom, sides, and top sections
    drawBottomAndSides(g2, pieArea, arcList);
    drawTopSections(g2, pieArea, arcList, state);
}

private void drawBottomAndSides(Graphics2D g2, Rectangle2D pieArea, List<Arc2D.Double> arcList) {
    // Implementation for drawing bottom and sides
}

private void drawTopSections(Graphics2D g2, Rectangle2D pieArea, List<Arc2D.Double> arcList, PiePlotState state) {
    // Implementation for drawing top sections
}

private void drawLabels(Graphics2D g2, PieDataset dataset, PiePlotState state, Rectangle2D plotArea, Rectangle2D linkArea) {
    List keys = dataset.getKeys();
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), plotArea, linkArea, state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), plotArea, linkArea, state);
    }
}