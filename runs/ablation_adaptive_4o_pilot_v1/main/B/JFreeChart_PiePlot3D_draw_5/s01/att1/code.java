public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    if (originalPlotArea == null) return;

    double depth = calculateDepth(plotArea);
    if (depth < 0) return;

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleNoData(g2, plotArea);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    adjustForCircularPlot(plotArea);

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    Rectangle2D linkArea = calculateLinkArea(plotArea, depth);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);

    setupState(state, linkArea, pieArea, depth);

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.isEmpty()) return;

    List<Arc2D.Double> arcList = calculateArcs(dataset, pieArea, depth);
    if (arcList.isEmpty()) return;

    drawPie(g2, pieArea, depth, arcList, sectionKeys, state);

    drawLabelsAndOutline(g2, originalPlotArea, dataset, sectionKeys, state, linkArea, depth);
}

private Rectangle2D preparePlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }

    drawBackground(g2, plotArea);
    g2.clip(plotArea);

    return (Rectangle2D) plotArea.clone();
}

private double calculateDepth(Rectangle2D plotArea) {
    double depth = plotArea.getHeight() * this.depthFactor;
    return depth;
}

private void handleNoData(Graphics2D g2, Rectangle2D plotArea) {
    drawNoDataMessage(g2, plotArea);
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

private void adjustForCircularPlot(Rectangle2D plotArea) {
    if (isCircular()) {
        double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
        plotArea.setRect(plotArea.getCenterX() - min, plotArea.getCenterY() - min, 2 * min, 2 * min);
    }
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, double depth) {
    double gapHorizontal = plotArea.getWidth() * getInteriorGap() * 2.0;
    double gapVertical = plotArea.getHeight() * getInteriorGap() * 2.0;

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

    return new Rectangle2D.Double(linkX, linkY, linkW, linkH - depth);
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

private void setupState(PiePlotState state, Rectangle2D linkArea, Rectangle2D pieArea, double depth) {
    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
}

private List<Arc2D.Double> calculateArcs(PieDataset dataset, Rectangle2D pieArea, double depth) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    for (Object key : dataset.getKeys()) {
        Number dataValue = dataset.getValue((Comparable) key);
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
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY() + depth,
                    pieArea.getWidth(), pieArea.getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }

    return arcList;
}

private void drawPie(Graphics2D g2, Rectangle2D pieArea, double depth, List<Arc2D.Double> arcList, List sectionKeys, PiePlotState state) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = (Comparable) sectionKeys.get(i);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);
    }

    g2.setComposite(originalComposite);
}

private void drawLabelsAndOutline(Graphics2D g2, Rectangle2D originalPlotArea, PieDataset dataset, List sectionKeys, PiePlotState state, Rectangle2D linkArea, double depth) {
    List keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight() - depth);

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, linkArea, state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, linkArea, state);
    }

    drawOutline(g2, originalPlotArea);
}