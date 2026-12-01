public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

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
    try {
        PiePlotState state = initialise(g2, plotArea, this, null, info);
        Pie3DGeometry geometry = createGeometry(g2, plotArea, state);

        PieDataset dataset = getDataset();
        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(g2, plotArea);
            return;
        }

        List sectionKeys = dataset.getKeys();
        if (sectionKeys.size() > plotArea.getWidth()) {
            drawTooManyElementsMessage(g2, plotArea);
            return;
        }
        if (sectionKeys.size() == 0 || geometry.depth < 0) {
            return;
        }

        double totalValue
                = DatasetUtilities.calculatePieDatasetTotal(dataset);
        List arcs = createSectionArcs(dataset, sectionKeys, geometry.pieArea,
                geometry.depth, totalValue);

        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));
        try {
            drawPie(g2, dataset, sectionKeys, arcs, geometry, info);
            drawPieLabels(g2, sectionKeys, totalValue, originalPlotArea,
                    geometry, state);
        }
        finally {
            g2.setComposite(originalComposite);
        }
    }
    finally {
        g2.setClip(savedClip);
        drawOutline(g2, originalPlotArea);
    }
}

private Pie3DGeometry createGeometry(Graphics2D g2, Rectangle2D plotArea,
                                     PiePlotState state) {
    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }

    double horizontalGap = plotArea.getWidth()
            * (gapPercent + labelPercent) * 2.0;
    double verticalGap = plotArea.getHeight() * gapPercent * 2.0;

    drawInteriorArea(g2, plotArea);

    Rectangle2D linkBounds = new Rectangle2D.Double(
            plotArea.getX() + horizontalGap / 2.0,
            plotArea.getY() + verticalGap / 2.0,
            plotArea.getWidth() - horizontalGap,
            plotArea.getHeight() - verticalGap);

    if (isCircular()) {
        linkBounds = makeSquare(linkBounds);
    }

    Rectangle2D initialLinkArea = new Rectangle2D.Double(
            linkBounds.getX(), linkBounds.getY(), linkBounds.getWidth(),
            linkBounds.getHeight() * (1.0 - this.depthFactor));
    state.setLinkArea(initialLinkArea);
    drawLinkArea(g2, initialLinkArea);

    Rectangle2D explodeArea = createExplodeArea(linkBounds);
    state.setExplodedPieArea(explodeArea);

    Rectangle2D pieArea = createPieArea(explodeArea);
    int depth = (int) (pieArea.getHeight() * this.depthFactor);

    Rectangle2D linkArea = new Rectangle2D.Double(
            linkBounds.getX(), linkBounds.getY(), linkBounds.getWidth(),
            linkBounds.getHeight() - depth);

    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return new Pie3DGeometry(pieArea, linkArea, depth);
}

private void drawInteriorArea(Graphics2D g2, Rectangle2D plotArea) {
    if (!DEBUG_DRAW_INTERIOR) {
        return;
    }

    double horizontalGap = plotArea.getWidth() * getInteriorGap();
    double verticalGap = plotArea.getHeight() * getInteriorGap();
    Rectangle2D interiorArea = new Rectangle2D.Double(
            plotArea.getX() + horizontalGap,
            plotArea.getY() + verticalGap,
            plotArea.getWidth() - 2.0 * horizontalGap,
            plotArea.getHeight() - 2.0 * verticalGap);

    g2.setPaint(Color.lightGray);
    g2.draw(interiorArea);
}

private void drawLinkArea(Graphics2D g2, Rectangle2D linkArea) {
    if (!DEBUG_DRAW_LINK_AREA) {
        return;
    }

    g2.setPaint(Color.blue);
    g2.draw(linkArea);
    g2.setPaint(Color.yellow);
    g2.draw(new Ellipse2D.Double(
            linkArea.getX(), linkArea.getY(),
            linkArea.getWidth(), linkArea.getHeight()));
}

private Rectangle2D makeSquare(Rectangle2D area) {
    double halfSize = Math.min(area.getWidth(), area.getHeight()) / 2.0;
    return new Rectangle2D.Double(
            area.getCenterX() - halfSize,
            area.getCenterY() - halfSize,
            halfSize * 2.0,
            halfSize * 2.0);
}

private Rectangle2D createExplodeArea(Rectangle2D linkArea) {
    double horizontalMargin
            = linkArea.getWidth() * getLabelLinkMargin();
    double verticalMargin
            = linkArea.getHeight() * getLabelLinkMargin();

    return new Rectangle2D.Double(
            linkArea.getX() + horizontalMargin / 2.0,
            linkArea.getY() + verticalMargin / 2.0,
            linkArea.getWidth() - horizontalMargin,
            linkArea.getHeight() - verticalMargin);
}

private Rectangle2D createPieArea(Rectangle2D explodeArea) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent
            / (1.0 + maximumExplodePercent);
    double horizontalMargin = explodeArea.getWidth() * percent;
    double verticalMargin = explodeArea.getHeight() * percent;

    return new Rectangle2D.Double(
            explodeArea.getX() + horizontalMargin / 2.0,
            explodeArea.getY() + verticalMargin / 2.0,
            explodeArea.getWidth() - horizontalMargin,
            explodeArea.getHeight() - verticalMargin);
}

private void drawTooManyElementsMessage(Graphics2D g2,
                                        Rectangle2D plotArea) {
    String text = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);

    FontMetrics metrics = g2.getFontMetrics(font);
    int x = (int) (plotArea.getX()
            + (plotArea.getWidth() - metrics.stringWidth(text)) / 2.0);
    int y = (int) (plotArea.getY() + plotArea.getHeight() / 2.0);
    g2.drawString(text, x, y);
}

private List createSectionArcs(PieDataset dataset, List sectionKeys,
                               Rectangle2D pieArea, int depth,
                               double totalValue) {
    List arcs = new ArrayList(sectionKeys.size());
    double runningTotal = 0.0;
    double direction = getDirection().getFactor();

    Iterator iterator = sectionKeys.iterator();
    while (iterator.hasNext()) {
        Comparable key = (Comparable) iterator.next();
        Number dataValue = dataset.getValue(key);

        if (dataValue == null || dataValue.doubleValue() <= 0.0) {
            arcs.add(null);
            continue;
        }

        double value = dataValue.doubleValue();
        double angle1 = getStartAngle()
                + direction * runningTotal * 360.0 / totalValue;
        double angle2 = getStartAngle()
                + direction * (runningTotal + value) * 360.0 / totalValue;

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcs.add(new Arc2D.Double(
                    pieArea.getX(), pieArea.getY() + depth,
                    pieArea.getWidth(), pieArea.getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        }
        else {
            arcs.add(null);
        }
        runningTotal += value;
    }

    return arcs;
}

private void drawPie(Graphics2D g2, PieDataset dataset, List sectionKeys,
                     List arcs, Pie3DGeometry geometry,
                     PlotRenderingInfo info) {
    Area[] sideAreas = createSideAreas(geometry.pieArea, geometry.depth);
    Shape oldClip = g2.getClip();
    try {
        drawBottomSections(g2, arcs, geometry.depth);
        g2.setPaint(Color.gray);
        g2.fill(sideAreas[1]);
        g2.fill(sideAreas[0]);

        drawSectionSides(g2, arcs, geometry.pieArea,
                sideAreas[0], sideAreas[1], false, true);
        drawSectionSides(g2, arcs, geometry.pieArea,
                sideAreas[0], sideAreas[1], true, false);
    }
    finally {
        g2.setClip(oldClip);
    }

    drawTopSections(g2, dataset, sectionKeys, arcs, geometry, info);
}

private Area[] createSideAreas(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(
            pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(
            pieArea.getX(), pieArea.getY() + depth,
            pieArea.getWidth(), pieArea.getHeight() - depth);

    Rectangle2D lower = new Rectangle2D.Double(
            top.getX(), top.getCenterY(), pieArea.getWidth(),
            bottom.getMaxY() - top.getCenterY());
    Rectangle2D upper = new Rectangle2D.Double(
            pieArea.getX(), top.getY(), pieArea.getWidth(),
            bottom.getCenterY() - top.getY());

    Area topAndLower = new Area(top);
    topAndLower.add(new Area(lower));

    Area bottomAndUpper = new Area(bottom);
    bottomAndUpper.add(new Area(upper));

    Area pie = new Area(topAndLower);
    pie.intersect(bottomAndUpper);

    Area front = new Area(pie);
    front.subtract(new Area(top));

    Area back = new Area(pie);
    back.subtract(new Area(bottom));

    return new Area[] {front, back};
}

private void drawBottomSections(Graphics2D g2, List arcs, int depth) {
    int sectionCount = arcs.size();
    for (int sectionIndex = 0; sectionIndex < sectionCount; sectionIndex++) {
        Arc2D arc = (Arc2D) arcs.get(sectionIndex);
        if (arc == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);

        drawSectionHeight(g2, arc, depth, outlinePaint, outlineStroke);
    }
}

private void drawSectionHeight(Graphics2D g2, Arc2D arc, int depth,
                               Paint outlinePaint, Stroke outlineStroke) {
    Point2D startPoint = arc.getStartPoint();
    int centerX = (int) arc.getCenterX();
    int centerY = (int) arc.getCenterY();
    int startX = (int) startPoint.getX();
    int startY = (int) startPoint.getY();

    int[] xPoints = new int[] {
        centerX, centerX, startX, startX
    };
    int[] yPoints = new int[] {
        centerY, centerY - depth, startY - depth, startY
    };

    Polygon polygon = new Polygon(xPoints, yPoints, 4);
    g2.setPaint(Color.lightGray);
    g2.fill(polygon);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(polygon);
}

private void drawSectionSides(Graphics2D g2, List arcs,
                              Rectangle2D pieArea, Area front, Area back,
                              boolean drawFront, boolean drawBack) {
    int sectionCount = arcs.size();
    for (int sectionIndex = 0; sectionIndex < sectionCount; sectionIndex++) {
        Arc2D segment = (Arc2D) arcs.get(sectionIndex);
        if (segment == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        drawSide(g2, pieArea, segment, front, back,
                lookupSectionPaint(key),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key),
                drawFront, drawBack);
    }
}

private void drawTopSections(Graphics2D g2, PieDataset dataset,
                             List sectionKeys, List arcs,
                             Pie3DGeometry geometry,
                             PlotRenderingInfo info) {
    int sectionCount = arcs.size();
    for (int sectionIndex = 0; sectionIndex < sectionCount; sectionIndex++) {
        Arc2D lowerArc = (Arc2D) arcs.get(sectionIndex);
        if (lowerArc == null) {
            continue;
        }

        Arc2D upperArc = new Arc2D.Double(
                geometry.pieArea.getX(),
                geometry.pieArea.getY(),
                geometry.pieArea.getWidth(),
                geometry.pieArea.getHeight() - geometry.depth,
                lowerArc.getAngleStart(),
                lowerArc.getAngleExtent(),
                Arc2D.PIE);

        Comparable key = (Comparable) sectionKeys.get(sectionIndex);
        g2.setPaint(lookupSectionPaint(key, true));
        g2.fill(upperArc);
        g2.setStroke(lookupSectionOutlineStroke(key));
        g2.setPaint(lookupSectionOutlinePaint(key));
        g2.draw(upperArc);

        addSectionEntity(info, dataset, key, sectionIndex, upperArc);
    }
}

private void addSectionEntity(PlotRenderingInfo info, PieDataset dataset,
                              Comparable key, int sectionIndex,
                              Shape sectionArea) {
    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    String toolTip = null;
    PieToolTipGenerator toolTipGenerator = getToolTipGenerator();
    if (toolTipGenerator != null) {
        toolTip = toolTipGenerator.generateToolTip(dataset, key);
    }

    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(dataset, key, getPieIndex());
    }

    entities.add(new PieSectionEntity(
            sectionArea, dataset, getPieIndex(), sectionIndex,
            key, toolTip, url));
}

private void drawPieLabels(Graphics2D g2, List keys, double totalValue,
                           Rectangle2D originalPlotArea,
                           Pie3DGeometry geometry, PiePlotState state) {
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(),
            originalPlotArea.getY(),
            originalPlotArea.getWidth(),
            originalPlotArea.getHeight() - geometry.depth);

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                geometry.linkArea, state);
    }
    else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea,
                geometry.linkArea, state);
    }
}

private static class Pie3DGeometry {

    private final Rectangle2D pieArea;
    private final Rectangle2D linkArea;
    private final int depth;

    Pie3DGeometry(Rectangle2D pieArea, Rectangle2D linkArea, int depth) {
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.depth = depth;
    }
}