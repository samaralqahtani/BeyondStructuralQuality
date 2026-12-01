public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    if (originalPlotArea == null) return;

    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    PiePlotState state = initialisePlotState(g2, plotArea, info);
    if (state == null) {
        g2.setClip(savedClip);
        return;
    }

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleNoData(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    Rectangle2D pieArea = calculatePieArea(plotArea, state);
    if (pieArea == null) return;

    ArrayList arcList = calculateArcs(dataset, pieArea, state);
    if (arcList.isEmpty()) return;

    drawPieComponents(g2, pieArea, state, arcList);

    drawLabelsAndTooltips(g2, dataset, originalPlotArea, state, arcList, info);

    g2.setClip(savedClip);
    drawOutline(g2, originalPlotArea);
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

private PiePlotState initialisePlotState(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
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

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    state.setLinkArea(new Rectangle2D.Double(linkX, linkY, linkW, linkH * (1 - getDepthFactor())));
    return state;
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

private Rectangle2D calculatePieArea(Rectangle2D plotArea, PiePlotState state) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

    Rectangle2D explodeArea = calculateExplodeArea(state.getLinkArea());
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;

    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea) {
    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0,
            linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private ArrayList calculateArcs(PieDataset dataset, Rectangle2D pieArea, PiePlotState state) {
    ArrayList arcList = new ArrayList();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    Iterator keys = dataset.getKeys().iterator();
    while (keys.hasNext()) {
        Comparable key = (Comparable) keys.next();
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
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(),
                    pieArea.getHeight(), angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }

    return arcList;
}

private void drawPieComponents(Graphics2D g2, Rectangle2D pieArea, PiePlotState state, ArrayList arcList) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    drawArcs(g2, pieArea, arcList);
    drawSides(g2, pieArea, arcList, state);

    g2.setComposite(originalComposite);
}

private void drawArcs(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(i);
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
}

private void drawSides(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, PiePlotState state) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(i);
        if (arc == null) continue;

        Comparable key = getSectionKey(i);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        drawSide(g2, pieArea, arc, state.getLinkArea(), state.getLinkArea(), paint, outlinePaint, outlineStroke, false, true);
        drawSide(g2, pieArea, arc, state.getLinkArea(), state.getLinkArea(), paint, outlinePaint, outlineStroke, true, false);
    }
}

private void drawLabelsAndTooltips(Graphics2D g2, PieDataset dataset, Rectangle2D originalPlotArea, PiePlotState state,
                                   ArrayList arcList, PlotRenderingInfo info) {
    List keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight() - (state.getLinkArea().getHeight() * getDepthFactor()));

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), adjustedPlotArea, state.getLinkArea(), state);
    }

    if (info != null) {
        addTooltips(info, dataset, arcList);
    }
}

private void addTooltips(PlotRenderingInfo info, PieDataset dataset, ArrayList arcList) {
    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) return;

    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(i);
        if (arc == null) continue;

        Comparable key = getSectionKey(i);
        String tooltip = getToolTipGenerator() != null ? getToolTipGenerator().generateToolTip(dataset, key) : null;
        String url = getURLGenerator() != null ? getURLGenerator().generateURL(dataset, key, getPieIndex()) : null;

        entities.add(new PieSectionEntity(arc, dataset, getPieIndex(), i, key, tooltip, url));
    }
}