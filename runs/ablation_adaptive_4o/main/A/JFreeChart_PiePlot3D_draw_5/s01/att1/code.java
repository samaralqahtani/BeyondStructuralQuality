public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    PiePlotState state = initializeState(g2, plotArea, info);
    if (state == null) {
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return;
    }

    Rectangle2D pieArea = calculatePieArea(plotArea, state);
    if (pieArea == null) {
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return;
    }

    List<Arc2D.Double> arcList = calculateArcs(state, pieArea);
    if (arcList.isEmpty()) {
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return;
    }

    drawPie(g2, state, pieArea, arcList);
    drawLabelsAndTooltips(g2, state, originalPlotArea, pieArea, arcList, info);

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

private PiePlotState initializeState(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        drawNoDataMessage(g2, plotArea);
        return null;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return null;
    }

    return initialise(g2, plotArea, this, null, info);
}

private Rectangle2D calculatePieArea(Rectangle2D plotArea, PiePlotState state) {
    double gapHorizontal = calculateGap(plotArea.getWidth());
    double gapVertical = calculateGap(plotArea.getHeight());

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

    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH * (1 - this.depthFactor));
    state.setLinkArea(linkArea);

    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0, linkY + vv / 2.0, linkW - hh, linkH - vv);
    state.setExplodedPieArea(explodeArea);

    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;

    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private double calculateGap(double dimension) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    return dimension * (gapPercent + labelPercent) * 2.0;
}

private List<Arc2D.Double> calculateArcs(PiePlotState state, Rectangle2D pieArea) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    PieDataset dataset = getDataset();
    List<?> sectionKeys = dataset.getKeys();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    for (Object key : sectionKeys) {
        Number dataValue = dataset.getValue((Comparable<?>) key);
        if (dataValue == null || dataValue.doubleValue() <= 0) {
            arcList.add(null);
            continue;
        }

        double startAngle = getStartAngle();
        double direction = getDirection().getFactor();
        double angle1 = startAngle + (direction * (runningTotal * 360)) / totalValue;
        double angle2 = startAngle + (direction * (runningTotal + dataValue.doubleValue()) * 360) / totalValue;

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight(),
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += dataValue.doubleValue();
    }
    return arcList;
}

private void drawPie(Graphics2D g2, PiePlotState state, Rectangle2D pieArea, List<Arc2D.Double> arcList) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable<?> key = getSectionKey(i);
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

private void drawLabelsAndTooltips(Graphics2D g2, PiePlotState state, Rectangle2D originalPlotArea, Rectangle2D pieArea,
                                   List<Arc2D.Double> arcList, PlotRenderingInfo info) {
    PieDataset dataset = getDataset();
    List<?> keys = dataset.getKeys();

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), originalPlotArea, state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), originalPlotArea, state.getLinkArea(), state);
    }

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            for (int i = 0; i < arcList.size(); i++) {
                Arc2D.Double arc = arcList.get(i);
                if (arc == null) continue;

                Comparable<?> key = (Comparable<?>) keys.get(i);
                String tooltip = (getToolTipGenerator() != null) ? getToolTipGenerator().generateToolTip(dataset, key) : null;
                String url = (getURLGenerator() != null) ? getURLGenerator().generateURL(dataset, key, getPieIndex()) : null;

                entities.add(new PieSectionEntity(arc, dataset, getPieIndex(), i, key, tooltip, url));
            }
        }
    }
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font font = new Font("Dialog", Font.BOLD, 10);
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);
    int stringWidth = fm.stringWidth(text);

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2),
            (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}