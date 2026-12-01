public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    setupPlotArea(info, plotArea);

    drawBackground(g2, plotArea);
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    double gapHorizontal = calculateGap(plotArea.getWidth(), getInteriorGap(), getLabelGap(), getMaximumLabelWidth());
    double gapVertical = calculateGap(plotArea.getHeight(), getInteriorGap(), 0, 0);

    if (DEBUG_DRAW_INTERIOR) {
        drawDebugInterior(g2, plotArea, getInteriorGap());
    }

    Rectangle2D linkArea = calculateLinkArea(plotArea, gapHorizontal, gapVertical);
    if (isCircular()) {
        linkArea = adjustToCircular(linkArea);
    }

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    setupLinkArea(state, linkArea);

    if (DEBUG_DRAW_LINK_AREA) {
        drawDebugLinkArea(g2, linkArea);
    }

    Rectangle2D explodeArea = calculateExplodeArea(linkArea, getLabelLinkMargin());
    state.setExplodedPieArea(explodeArea);

    Rectangle2D pieArea = calculatePieArea(explodeArea, getMaximumExplodePercent());
    setupPieState(state, pieArea);

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    if (isCircular()) {
        plotArea = adjustToCircular(plotArea);
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.isEmpty()) {
        return;
    }

    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    if (!drawPieSections(g2, dataset, sectionKeys, pieArea, state, totalValue)) {
        return;
    }

    g2.setClip(savedClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, originalPlotArea);
}

private void setupPlotArea(PlotRenderingInfo info, Rectangle2D plotArea) {
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
}

private double calculateGap(double dimension, double gapPercent, double labelGap, double maxLabelWidth) {
    return dimension * (gapPercent + labelGap + maxLabelWidth) * 2.0;
}

private void drawDebugInterior(Graphics2D g2, Rectangle2D plotArea, double interiorGap) {
    double hGap = plotArea.getWidth() * interiorGap;
    double vGap = plotArea.getHeight() * interiorGap;
    double igx1 = plotArea.getX() + hGap;
    double igx2 = plotArea.getMaxX() - hGap;
    double igy1 = plotArea.getY() + vGap;
    double igy2 = plotArea.getMaxY() - vGap;
    g2.setPaint(Color.lightGray);
    g2.draw(new Rectangle2D.Double(igx1, igy1, igx2 - igx1, igy2 - igy1));
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, double gapHorizontal, double gapVertical) {
    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;
    return new Rectangle2D.Double(linkX, linkY, linkW, linkH);
}

private Rectangle2D adjustToCircular(Rectangle2D area) {
    double min = Math.min(area.getWidth(), area.getHeight()) / 2;
    double centerX = area.getCenterX();
    double centerY = area.getCenterY();
    return new Rectangle2D.Double(centerX - min, centerY - min, 2 * min, 2 * min);
}

private void setupLinkArea(PiePlotState state, Rectangle2D linkArea) {
    state.setLinkArea(new Rectangle2D.Double(linkArea.getX(), linkArea.getY(), linkArea.getWidth(), linkArea.getHeight() * (1 - this.depthFactor)));
}

private void drawDebugLinkArea(Graphics2D g2, Rectangle2D linkArea) {
    g2.setPaint(Color.blue);
    g2.draw(linkArea);
    g2.setPaint(Color.yellow);
    g2.draw(new Ellipse2D.Double(linkArea.getX(), linkArea.getY(), linkArea.getWidth(), linkArea.getHeight()));
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea, double linkMargin) {
    double hh = linkArea.getWidth() * linkMargin;
    double vv = linkArea.getHeight() * linkMargin;
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0, linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea, double maxExplodePercent) {
    double percent = maxExplodePercent / (1.0 + maxExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0, explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private void setupPieState(PiePlotState state, Rectangle2D pieArea) {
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
    Font sfont = new Font("dialog", Font.BOLD, 10);
    g2.setFont(sfont);
    FontMetrics fm = g2.getFontMetrics(sfont);
    int stringWidth = fm.stringWidth(text);
    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private boolean drawPieSections(Graphics2D g2, PieDataset dataset, List sectionKeys, Rectangle2D pieArea, PiePlotState state, double totalValue) {
    double runningTotal = 0;
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    if (depth < 0) {
        return false;
    }

    List<Arc2D.Double> arcList = createArcs(dataset, sectionKeys, pieArea, totalValue, runningTotal, depth);
    drawArcs(g2, arcList, sectionKeys, dataset, pieArea, depth);
    return true;
}

private List<Arc2D.Double> createArcs(PieDataset dataset, List sectionKeys, Rectangle2D pieArea, double totalValue, double runningTotal, int depth) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    for (Object keyObj : sectionKeys) {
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
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }
    return arcList;
}

private void drawArcs(Graphics2D g2, List<Arc2D.Double> arcList, List sectionKeys, PieDataset dataset, Rectangle2D pieArea, int depth) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) {
            continue;
        }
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
}