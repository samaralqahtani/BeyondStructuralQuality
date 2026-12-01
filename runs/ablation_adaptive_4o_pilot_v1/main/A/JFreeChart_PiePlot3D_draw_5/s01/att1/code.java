public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    double gapHorizontal, gapVertical;
    Rectangle2D linkArea = calculateLinkArea(plotArea, savedClip);

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    setupLinkAndExplodeAreas(state, linkArea);

    PieDataset dataset = getDataset();
    if (handleEmptyDataset(g2, plotArea, savedClip, dataset)) return;

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    adjustForCircularPlot(plotArea);
    List sectionKeys = dataset.getKeys();
    if (sectionKeys.isEmpty()) return;

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    if (state.getDepth() < 0) return;

    List<Arc2D.Double> arcList = calculateArcs(dataset, sectionKeys, totalValue, state, plotArea);
    drawPie(g2, arcList, state, plotArea, savedClip, dataset, sectionKeys, totalValue, originalPlotArea);
}

private Rectangle2D preparePlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
    drawBackground(g2, plotArea);
    return originalPlotArea;
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, Shape savedClip) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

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

private void setupLinkAndExplodeAreas(PiePlotState state, Rectangle2D linkArea) {
    Rectangle2D linkAreaXX = new Rectangle2D.Double(linkArea.getX(), linkArea.getY(), linkArea.getWidth(),
            linkArea.getHeight() * (1 - this.depthFactor));
    state.setLinkArea(linkAreaXX);

    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0,
            linkArea.getWidth() - hh, linkArea.getHeight() - vv);
    state.setExplodedPieArea(explodeArea);

    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    Rectangle2D pieArea = new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D adjustedLinkArea = new Rectangle2D.Double(linkArea.getX(), linkArea.getY(), linkArea.getWidth(),
            linkArea.getHeight() - depth);
    state.setLinkArea(adjustedLinkArea);

    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
}

private boolean handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip, PieDataset dataset) {
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        drawNoDataMessage(g2, plotArea);
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return true;
    }
    return false;
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font sfont = new Font("dialog", Font.BOLD, 10);
    g2.setFont(sfont);
    FontMetrics fm = g2.getFontMetrics(sfont);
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

private List<Arc2D.Double> calculateArcs(PieDataset dataset, List sectionKeys, double totalValue, PiePlotState state, Rectangle2D plotArea) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double runningTotal = 0;
    double arcX = state.getPieArea().getX();
    double arcY = state.getPieArea().getY();
    double depth = state.getDepth();

    for (Object key : sectionKeys) {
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
            arcList.add(new Arc2D.Double(arcX, arcY + depth, plotArea.getWidth(), plotArea.getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }
    return arcList;
}

private void drawPie(Graphics2D g2, List<Arc2D.Double> arcList, PiePlotState state, Rectangle2D plotArea, Shape savedClip,
                     PieDataset dataset, List sectionKeys, double totalValue, Rectangle2D originalPlotArea) {
    Shape oldClip = g2.getClip();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    drawArcs(g2, arcList, dataset, sectionKeys, state, plotArea);
    drawLabelsAndTooltips(g2, dataset, sectionKeys, totalValue, originalPlotArea, state);

    g2.setClip(savedClip);
    drawOutline(g2, originalPlotArea);
}

private void drawArcs(Graphics2D g2, List<Arc2D.Double> arcList, PieDataset dataset, List sectionKeys, PiePlotState state,
                      Rectangle2D plotArea) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = sectionKeys.get(i);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);
    }
}

private void drawLabelsAndTooltips(Graphics2D g2, PieDataset dataset, List sectionKeys, double totalValue,
                                   Rectangle2D originalPlotArea, PiePlotState state) {
    List keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight() - state.getDepth());

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea, state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea, state.getLinkArea(), state);
    }
}