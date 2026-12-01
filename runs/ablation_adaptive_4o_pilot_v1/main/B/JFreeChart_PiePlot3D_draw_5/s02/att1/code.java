public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }

    drawBackground(g2, plotArea);
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    adjustPlotAreaForInteriorSpacing(plotArea);
    Rectangle2D linkArea = calculateLinkArea(plotArea);
    PiePlotState state = initialise(g2, plotArea, this, null, info);

    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);
    int depth = calculateDepth(pieArea);

    setupPieState(state, linkArea, pieArea, depth);

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleNoData(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    if (isCircular()) {
        plotArea = adjustForCircularPlot(plotArea);
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.isEmpty()) {
        return;
    }

    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    ArrayList arcList = calculateArcs(dataset, sectionKeys, pieArea, depth, totalValue);

    drawPieSides(g2, pieArea, arcList, depth, sectionKeys);
    drawPieSections(g2, pieArea, arcList, depth, sectionKeys, dataset, info);

    drawLabelsIfNeeded(g2, sectionKeys, totalValue, originalPlotArea, linkArea, state);

    g2.setClip(savedClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, originalPlotArea);
}

private void adjustPlotAreaForInteriorSpacing(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

    plotArea.setRect(plotArea.getX() + gapHorizontal / 2, plotArea.getY() + gapVertical / 2,
            plotArea.getWidth() - gapHorizontal, plotArea.getHeight() - gapVertical);
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea) {
    double linkX = plotArea.getX();
    double linkY = plotArea.getY();
    double linkW = plotArea.getWidth();
    double linkH = plotArea.getHeight();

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

private int calculateDepth(Rectangle2D pieArea) {
    return (int) (pieArea.getHeight() * this.depthFactor);
}

private void setupPieState(PiePlotState state, Rectangle2D linkArea, Rectangle2D pieArea, int depth) {
    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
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

private Rectangle2D adjustForCircularPlot(Rectangle2D plotArea) {
    double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
    return new Rectangle2D.Double(plotArea.getCenterX() - min, plotArea.getCenterY() - min, 2 * min, 2 * min);
}

private ArrayList calculateArcs(PieDataset dataset, List sectionKeys, Rectangle2D pieArea, int depth, double totalValue) {
    ArrayList arcList = new ArrayList();
    double runningTotal = 0;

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
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(),
                    pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }

        runningTotal += value;
    }

    return arcList;
}

private void drawPieSides(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, int depth, List sectionKeys) {
    Area front = createFrontArea(pieArea, depth);
    Area back = createBackArea(pieArea, depth);

    drawSides(g2, arcList, pieArea, front, back, false);
    drawSides(g2, arcList, pieArea, front, back, true);
}

private Area createFrontArea(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth);

    Area pie = new Area(top);
    pie.add(new Area(new Rectangle2D.Double(top.getX(), top.getCenterY(), pieArea.getWidth(), bottom.getMaxY() - top.getCenterY())));
    pie.intersect(new Area(bottom));

    Area front = new Area(pie);
    front.subtract(new Area(top));
    return front;
}

private Area createBackArea(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth);

    Area pie = new Area(bottom);
    pie.add(new Area(new Rectangle2D.Double(pieArea.getX(), top.getY(), pieArea.getWidth(), bottom.getCenterY() - top.getY())));
    pie.intersect(new Area(top));

    Area back = new Area(pie);
    back.subtract(new Area(bottom));
    return back;
}

private void drawSides(Graphics2D g2, ArrayList arcList, Rectangle2D pieArea, Area front, Area back, boolean drawFront) {
    int categoryIndex = 0;
    for (Object arcObj : arcList) {
        Arc2D arc = (Arc2D) arcObj;
        if (arc != null) {
            Comparable key = getSectionKey(categoryIndex);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);

            drawSide(g2, pieArea, arc, front, back, paint, outlinePaint, outlineStroke, drawFront, !drawFront);
        }
        categoryIndex++;
    }
}

private void drawPieSections(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, int depth, List sectionKeys, PieDataset dataset, PlotRenderingInfo info) {
    int categoryIndex = 0;
    for (Object arcObj : arcList) {
        Arc2D arc = (Arc2D) arcObj;
        if (arc != null) {
            Arc2D upperArc = new Arc2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth,
                    arc.getAngleStart(), arc.getAngleExtent(), Arc2D.PIE);

            Comparable key = (Comparable) sectionKeys.get(categoryIndex);
            Paint paint = lookupSectionPaint(key, true);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);

            g2.setPaint(paint);
            g2.fill(upperArc);
            g2.setStroke(outlineStroke);
            g2.setPaint(outlinePaint);
            g2.draw(upperArc);

            addTooltipIfNeeded(info, dataset, key, upperArc, categoryIndex);
        }
        categoryIndex++;
    }
}

private void addTooltipIfNeeded(PlotRenderingInfo info, PieDataset dataset, Comparable key, Arc2D upperArc, int categoryIndex) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            String tip = null;
            PieToolTipGenerator tipster = getToolTipGenerator();
            if (tipster != null) {
                tip = tipster.generateToolTip(dataset, key);
            }
            String url = (getURLGenerator() != null) ? getURLGenerator().generateURL(dataset, key, getPieIndex()) : null;
            PieSectionEntity entity = new PieSectionEntity(upperArc, dataset, getPieIndex(), categoryIndex, key, tip, url);
            entities.add(entity);
        }
    }
}

private void drawLabelsIfNeeded(Graphics2D g2, List sectionKeys, double totalValue, Rectangle2D originalPlotArea, Rectangle2D linkArea, PiePlotState state) {
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight() - calculateDepth(state.getPieArea()));

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, sectionKeys, totalValue, adjustedPlotArea, linkArea, state);
    } else {
        drawLabels(g2, sectionKeys, totalValue, adjustedPlotArea, linkArea, state);
    }
}