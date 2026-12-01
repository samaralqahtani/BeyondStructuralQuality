public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    if (originalPlotArea == null) return;

    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    double[] gaps = calculateGaps(plotArea);
    Rectangle2D linkArea = calculateLinkArea(plotArea, gaps);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);

    int depth = calculateDepth(pieArea);
    if (depth < 0) {
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return;
    }

    PiePlotState state = initialiseState(g2, plotArea, info, linkArea, explodeArea, pieArea, depth);

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    if (isTooManyElements(dataset, plotArea)) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.isEmpty()) return;

    ArrayList arcList = calculateArcs(dataset, pieArea, depth, sectionKeys);
    if (arcList.isEmpty()) return;

    drawPie(g2, pieArea, depth, arcList, sectionKeys, state);

    drawLabelsAndOutline(g2, dataset, sectionKeys, originalPlotArea, linkArea, state, savedClip);
}

private Rectangle2D preparePlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }

    drawBackground(g2, plotArea);
    return (Rectangle2D) plotArea.clone();
}

private double[] calculateGaps(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;
    return new double[]{gapHorizontal, gapVertical};
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, double[] gaps) {
    double linkX = plotArea.getX() + gaps[0] / 2;
    double linkY = plotArea.getY() + gaps[1] / 2;
    double linkW = plotArea.getWidth() - gaps[0];
    double linkH = plotArea.getHeight() - gaps[1];

    if (isCircular()) {
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }

    return new Rectangle2D.Double(linkX, linkY, linkW, linkH);
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea) {
    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0, linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea) {
    double maxExplodePercent = getMaximumExplodePercent();
    double percent = maxExplodePercent / (1.0 + maxExplodePercent);

    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0, explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private int calculateDepth(Rectangle2D pieArea) {
    return (int) (pieArea.getHeight() * this.depthFactor);
}

private PiePlotState initialiseState(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info, Rectangle2D linkArea, Rectangle2D explodeArea, Rectangle2D pieArea, int depth) {
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    state.setLinkArea(new Rectangle2D.Double(linkArea.getX(), linkArea.getY(), linkArea.getWidth(), linkArea.getHeight() - depth));
    state.setExplodedPieArea(explodeArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
    return state;
}

private void handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    drawNoDataMessage(g2, plotArea);
    g2.setClip(savedClip);
    drawOutline(g2, plotArea);
}

private boolean isTooManyElements(PieDataset dataset, Rectangle2D plotArea) {
    return dataset.getKeys().size() > plotArea.getWidth();
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);
    int stringWidth = fm.stringWidth(text);

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private ArrayList calculateArcs(PieDataset dataset, Rectangle2D pieArea, int depth, List sectionKeys) {
    ArrayList arcList = new ArrayList();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    for (int i = 0; i < sectionKeys.size(); i++) {
        Comparable key = (Comparable) sectionKeys.get(i);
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

private void drawPie(Graphics2D g2, Rectangle2D pieArea, int depth, ArrayList arcList, List sectionKeys, PiePlotState state) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(i);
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

private void drawLabelsAndOutline(Graphics2D g2, PieDataset dataset, List sectionKeys, Rectangle2D originalPlotArea, Rectangle2D linkArea, PiePlotState state, Shape savedClip) {
    List keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(originalPlotArea.getX(), originalPlotArea.getY(), originalPlotArea.getWidth(), originalPlotArea.getHeight() - state.getPieArea().getHeight() * this.depthFactor);

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, linkArea, state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, linkArea, state);
    }

    g2.setClip(savedClip);
    drawOutline(g2, originalPlotArea);
}