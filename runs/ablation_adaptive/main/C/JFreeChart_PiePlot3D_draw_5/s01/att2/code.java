public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    Rectangle2D originalPlotArea = adjustPlotArea(g2, plotArea, info);
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    Rectangle2D linkArea = calculateLinkArea(plotArea, state);

    state.setPieArea(calculatePieArea(linkArea, state));

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        drawNoDataMessage(g2, plotArea);
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    if (isCircular()) {
        plotArea = adjustPlotAreaForCircular(plotArea);
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.size() == 0) {
        return;
    }

    drawPie(g2, plotArea, linkArea, state, sectionKeys);

    drawOutline(g2, originalPlotArea);
}

private Rectangle2D adjustPlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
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

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, PiePlotState state) {
    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }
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

    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH - depth);
    state.setLinkArea(linkArea);
    return linkArea;
}

private Rectangle2D calculatePieArea(Rectangle2D linkArea, PiePlotState state) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    Rectangle2D pieArea = new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);

    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return pieArea;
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

private Rectangle2D adjustPlotAreaForCircular(Rectangle2D plotArea) {
    double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
    return new Rectangle2D.Double(plotArea.getCenterX() - min, plotArea.getCenterY() - min, 2 * min, 2 * min);
}

private void drawPie(Graphics2D g2, Rectangle2D plotArea, Rectangle2D linkArea, PiePlotState state, List sectionKeys) {
    Shape oldClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(getDataset());
    int categoryCount = sectionKeys.size();
    for (int sectionIndex = 0; sectionIndex < categoryCount; sectionIndex++) {
        drawPieSection(g2, sectionIndex, totalValue, plotArea, linkArea, state, oldClip);
    }

    g2.setClip(oldClip);
    g2.setComposite(originalComposite);
}

private void drawPieSection(Graphics2D g2, int sectionIndex, double totalValue, Rectangle2D plotArea, Rectangle2D linkArea, PiePlotState state, Shape oldClip) {
    Number dataValue = getDataset().getValue(sectionIndex);
    if (dataValue == null) {
        return;
    }
    double value = dataValue.doubleValue();
    if (value <= 0) {
        return;
    }
    double angle1 = calculateStartAngle(totalValue, value);
    double angle2 = calculateEndAngle(totalValue, value);

    if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
        double ep = 0.0;
        if (getExplodePercent(getSectionKey(sectionIndex)) != null) {
            ep = getExplodePercent(getSectionKey(sectionIndex)).doubleValue();
        }
        Rectangle2D arcBounds = getArcBounds(state.getPieArea(), state.getExplodedPieArea(), angle1, angle2, ep);
        Arc2D.Double arc = new Arc2D.Double(arcBounds, angle1, angle2 - angle1, Arc2D.PIE);

        if (getShadowPaint() != null) {
            Shape shadowArc = ShapeUtilities.createTranslatedShape(arc, (float) getShadowXOffset(), (float) getShadowYOffset());
            g2.setPaint(getShadowPaint());
            g2.fill(shadowArc);
        }

        Comparable key = getSectionKey(sectionIndex);
        g2.setPaint(lookupSectionPaint(key));
        g2.fill(arc);
        g2.setPaint(lookupSectionOutlinePaint(key));
        g2.setStroke(lookupSectionOutlineStroke(key));
        g2.draw(arc);

        if (state.getInfo() != null) {
            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                addItemEntity(entities, getDataset(), sectionIndex, arc, state.getPieIndex(), getSectionKey(sectionIndex));
            }
        }
    }
}

private double calculateStartAngle(double totalValue, double value) {
    return getStartAngle() + (getDirection().getFactor() * (runningTotal * 360)) / totalValue;
}

private double calculateEndAngle(double totalValue, double value) {
    return getStartAngle() + (getDirection().getFactor() * (runningTotal + value) * 360) / totalValue;
}

private void addItemEntity(EntityCollection entities, PieDataset dataset, int sectionIndex, Shape hotSpot, int pieIndex, Comparable key) {
    String tip = null;
    PieToolTipGenerator generator = getToolTipGenerator();
    if (generator != null) {
        tip = generator.generateToolTip(dataset, key);
    }
    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(dataset, key, pieIndex);
    }
    PieSectionEntity entity = new PieSectionEntity(hotSpot, dataset, pieIndex, sectionIndex, key, tip, url);
    entities.add(entity);
}