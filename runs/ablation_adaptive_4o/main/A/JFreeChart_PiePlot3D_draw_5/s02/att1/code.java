public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    PiePlotState state = initializePlotState(g2, plotArea, info);

    if (DatasetUtilities.isEmptyOrNull(getDataset())) {
        handleNoData(g2, plotArea, originalPlotArea);
        return;
    }

    PieDataset dataset = getDataset();
    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    adjustForCircularPlot(plotArea);
    List<Arc2D.Double> arcList = calculateArcs(dataset, plotArea, state);

    drawPie(g2, plotArea, state, arcList);
    drawLabelsAndTooltips(g2, dataset, originalPlotArea, state, arcList, info);

    finalizeDrawing(g2, originalPlotArea);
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
    g2.clip(plotArea);
    return originalPlotArea;
}

private PiePlotState initializePlotState(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    double gapHorizontal = calculateGap(plotArea.getWidth(), getInteriorGap(), getLabelGap(), getMaximumLabelWidth());
    double gapVertical = calculateGap(plotArea.getHeight(), getInteriorGap(), 0, 0);

    Rectangle2D linkArea = calculateLinkArea(plotArea, gapHorizontal, gapVertical);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    state.setLinkArea(linkArea);
    state.setExplodedPieArea(explodeArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - calculateDepth(pieArea));
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - calculateDepth(pieArea)) / 2.0);

    return state;
}

private double calculateGap(double dimension, double interiorGap, double labelGap, double maxLabelWidth) {
    return dimension * (interiorGap + labelGap + maxLabelWidth) * 2.0;
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, double gapHorizontal, double gapVertical) {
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

    return new Rectangle2D.Double(linkX, linkY, linkW, linkH * (1 - this.depthFactor));
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea) {
    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0, linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0, explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private void handleNoData(Graphics2D g2, Rectangle2D plotArea, Rectangle2D originalPlotArea) {
    drawNoDataMessage(g2, plotArea);
    g2.setClip(null);
    drawOutline(g2, originalPlotArea);
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);
    int stringWidth = fm.stringWidth(text);

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private void adjustForCircularPlot(Rectangle2D plotArea) {
    if (isCircular()) {
        double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
        plotArea.setRect(plotArea.getCenterX() - min, plotArea.getCenterY() - min, 2 * min, 2 * min);
    }
}

private List<Arc2D.Double> calculateArcs(PieDataset dataset, Rectangle2D plotArea, PiePlotState state) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    for (Comparable key : dataset.getKeys()) {
        Number value = dataset.getValue(key);
        if (value == null || value.doubleValue() <= 0) {
            arcList.add(null);
            continue;
        }

        double startAngle = getStartAngle();
        double direction = getDirection().getFactor();
        double angle1 = startAngle + (direction * runningTotal * 360) / totalValue;
        double angle2 = startAngle + (direction * (runningTotal + value.doubleValue()) * 360) / totalValue;

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcList.add(new Arc2D.Double(plotArea.getX(), plotArea.getY() + calculateDepth(plotArea), plotArea.getWidth(), plotArea.getHeight() - calculateDepth(plotArea), angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }

        runningTotal += value.doubleValue();
    }

    return arcList;
}

private void drawPie(Graphics2D g2, Rectangle2D plotArea, PiePlotState state, List<Arc2D.Double> arcList) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = getSectionKey(i);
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

private void drawLabelsAndTooltips(Graphics2D g2, PieDataset dataset, Rectangle2D originalPlotArea, PiePlotState state, List<Arc2D.Double> arcList, PlotRenderingInfo info) {
    List keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(originalPlotArea.getX(), originalPlotArea.getY(), originalPlotArea.getWidth(), originalPlotArea.getHeight() - calculateDepth(originalPlotArea));

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, state.getLinkArea(), state);
    }

    if (info != null) {
        addTooltips(info, dataset, arcList);
    }
}

private void addTooltips(PlotRenderingInfo info, PieDataset dataset, List<Arc2D.Double> arcList) {
    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) return;

    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = dataset.getKeys().get(i);
        String tooltip = getToolTipGenerator() != null ? getToolTipGenerator().generateToolTip(dataset, key) : null;
        String url = getURLGenerator() != null ? getURLGenerator().generateURL(dataset, key, getPieIndex()) : null;

        entities.add(new PieSectionEntity(arc, dataset, getPieIndex(), i, key, tooltip, url));
    }
}

private void finalizeDrawing(Graphics2D g2, Rectangle2D originalPlotArea) {
    g2.setClip(null);
    drawOutline(g2, originalPlotArea);
}

private double calculateDepth(Rectangle2D plotArea) {
    return plotArea.getHeight() * this.depthFactor;
}