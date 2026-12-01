public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    if (originalPlotArea == null) return;

    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    Rectangle2D linkArea = calculateLinkArea(plotArea);
    if (linkArea == null) return;

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);

    configureState(state, pieArea, explodeArea);

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleNoData(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.isEmpty()) return;

    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    List<Arc2D.Double> arcList = calculateArcs(sectionKeys, dataset, pieArea, totalValue);

    drawPie(g2, pieArea, arcList, sectionKeys, dataset, state, totalValue, savedClip, originalComposite, originalPlotArea);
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

private Rectangle2D calculateLinkArea(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = getLabelGenerator() != null ? getLabelGap() + getMaximumLabelWidth() : 0.0;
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

private void configureState(PiePlotState state, Rectangle2D pieArea, Rectangle2D explodeArea) {
    int depth = calculateDepth(pieArea);
    state.setExplodedPieArea(explodeArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
}

private int calculateDepth(Rectangle2D pieArea) {
    return (int) (pieArea.getHeight() * this.depthFactor);
}

private void handleNoData(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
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

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2),
            (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private List<Arc2D.Double> calculateArcs(List sectionKeys, PieDataset dataset, Rectangle2D pieArea, double totalValue) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double runningTotal = 0;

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
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY() + calculateDepth(pieArea),
                    pieArea.getWidth(), pieArea.getHeight() - calculateDepth(pieArea),
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }

    return arcList;
}

private void drawPie(Graphics2D g2, Rectangle2D pieArea, List<Arc2D.Double> arcList, List sectionKeys,
                     PieDataset dataset, PiePlotState state, double totalValue, Shape savedClip,
                     Composite originalComposite, Rectangle2D originalPlotArea) {

    drawArcs(g2, pieArea, arcList, sectionKeys);
    drawLabelsAndTooltips(g2, dataset, arcList, sectionKeys, state, totalValue);

    g2.setClip(savedClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, originalPlotArea);
}

private void drawArcs(Graphics2D g2, Rectangle2D pieArea, List<Arc2D.Double> arcList, List sectionKeys) {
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
}

private void drawLabelsAndTooltips(Graphics2D g2, PieDataset dataset, List<Arc2D.Double> arcList,
                                   List sectionKeys, PiePlotState state, double totalValue) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = (Comparable) sectionKeys.get(i);
        addToolTipAndURL(g2, dataset, arc, key, i);
    }

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, sectionKeys, totalValue, state.getPieArea(), state.getLinkArea(), state);
    } else {
        drawLabels(g2, sectionKeys, totalValue, state.getPieArea(), state.getLinkArea(), state);
    }
}

private void addToolTipAndURL(Graphics2D g2, PieDataset dataset, Arc2D.Double arc, Comparable key, int index) {
    if (getToolTipGenerator() != null || getURLGenerator() != null) {
        String tooltip = getToolTipGenerator() != null ? getToolTipGenerator().generateToolTip(dataset, key) : null;
        String url = getURLGenerator() != null ? getURLGenerator().generateURL(dataset, key, getPieIndex()) : null;

        PieSectionEntity entity = new PieSectionEntity(arc, dataset, getPieIndex(), index, key, tooltip, url);
        if (getPlotRenderingInfo() != null && getPlotRenderingInfo().getOwner() != null) {
            EntityCollection entities = getPlotRenderingInfo().getOwner().getEntityCollection();
            if (entities != null) entities.add(entity);
        }
    }
}