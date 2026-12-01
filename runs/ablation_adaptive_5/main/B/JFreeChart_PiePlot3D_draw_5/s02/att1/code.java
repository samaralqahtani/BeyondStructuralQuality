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
    Composite savedComposite = g2.getComposite();
    boolean drawPlotOutline = false;

    try {
        g2.clip(plotArea);

        Pie3DLayout layout = createPie3DLayout(g2, plotArea, info);
        PieDataset dataset = getDataset();

        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(g2, plotArea);
            drawPlotOutline = true;
            return;
        }

        if (hasTooManyElements(dataset, plotArea)) {
            drawTooManyElementsMessage(g2, plotArea);
            return;
        }

        List sectionKeys = dataset.getKeys();
        if (sectionKeys.size() == 0 || layout.depth < 0) {
            return;
        }

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        double totalValue =
                DatasetUtilities.calculatePieDatasetTotal(dataset);
        List arcs = createSectionArcs(
                dataset, sectionKeys, layout.pieArea, layout.depth,
                totalValue);

        Area[] surfaces = createPieSurfaces(layout.pieArea, layout.depth);
        Area front = surfaces[0];
        Area back = surfaces[1];

        drawBottomSections(g2, arcs, layout.depth);
        g2.setPaint(Color.gray);
        g2.fill(back);
        g2.fill(front);

        drawSectionSides(g2, arcs, layout.pieArea, front, back,
                false, true);
        drawSectionSides(g2, arcs, layout.pieArea, front, back,
                true, false);

        drawTopSections(g2, arcs, sectionKeys, dataset, layout.pieArea,
                layout.depth, info);

        drawPieLabels(g2, sectionKeys, totalValue, originalPlotArea, layout);
        drawPlotOutline = true;
    }
    finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
        if (drawPlotOutline) {
            drawOutline(g2, originalPlotArea);
        }
    }
}

private Pie3DLayout createPie3DLayout(Graphics2D g2, Rectangle2D plotArea,
                                    PlotRenderingInfo info) {

    drawInteriorDebugArea(g2, plotArea);

    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }

    double gapHorizontal = plotArea.getWidth()
            * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

    double linkX = plotArea.getX() + gapHorizontal / 2.0;
    double linkY = plotArea.getY() + gapVertical / 2.0;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;

    if (isCircular()) {
        double radius = Math.min(linkW, linkH) / 2.0;
        linkX = linkX + linkW / 2.0 - radius;
        linkY = linkY + linkH / 2.0 - radius;
        linkW = radius * 2.0;
        linkH = radius * 2.0;
    }

    PiePlotState state = initialise(g2, plotArea, this, null, info);

    Rectangle2D initialLinkArea = new Rectangle2D.Double(
            linkX, linkY, linkW, linkH * (1.0 - this.depthFactor));
    state.setLinkArea(initialLinkArea);
    drawLinkAreaDebug(g2, initialLinkArea);

    double horizontalMargin = linkW * getLabelLinkMargin();
    double verticalMargin = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(
            linkX + horizontalMargin / 2.0,
            linkY + verticalMargin / 2.0,
            linkW - horizontalMargin,
            linkH - verticalMargin);
    state.setExplodedPieArea(explodeArea);

    double maximumExplodePercent = getMaximumExplodePercent();
    double explodePercent = maximumExplodePercent
            / (1.0 + maximumExplodePercent);
    double horizontalInset = explodeArea.getWidth() * explodePercent;
    double verticalInset = explodeArea.getHeight() * explodePercent;

    Rectangle2D pieArea = new Rectangle2D.Double(
            explodeArea.getX() + horizontalInset / 2.0,
            explodeArea.getY() + verticalInset / 2.0,
            explodeArea.getWidth() - horizontalInset,
            explodeArea.getHeight() - verticalInset);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(
            linkX, linkY, linkW, linkH - depth);

    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return new Pie3DLayout(state, pieArea, linkArea, depth);
}

private void drawInteriorDebugArea(Graphics2D g2, Rectangle2D plotArea) {
    if (!DEBUG_DRAW_INTERIOR) {
        return;
    }

    double horizontalGap = plotArea.getWidth() * getInteriorGap();
    double verticalGap = plotArea.getHeight() * getInteriorGap();

    Rectangle2D interior = new Rectangle2D.Double(
            plotArea.getX() + horizontalGap,
            plotArea.getY() + verticalGap,
            plotArea.getWidth() - 2.0 * horizontalGap,
            plotArea.getHeight() - 2.0 * verticalGap);

    g2.setPaint(Color.lightGray);
    g2.draw(interior);
}

private void drawLinkAreaDebug(Graphics2D g2, Rectangle2D linkArea) {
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

private boolean hasTooManyElements(PieDataset dataset,
                                   Rectangle2D plotArea) {
    return dataset.getKeys().size() > plotArea.getWidth();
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

    List arcs = new ArrayList();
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
        double extent = angle2 - angle1;

        if (Math.abs(extent) > getMinimumArcAngleToDraw()) {
            arcs.add(new Arc2D.Double(
                    pieArea.getX(),
                    pieArea.getY() + depth,
                    pieArea.getWidth(),
                    pieArea.getHeight() - depth,
                    angle1,
                    extent,
                    Arc2D.PIE));
        }
        else {
            arcs.add(null);
        }

        runningTotal += value;
    }

    return arcs;
}

private Area[] createPieSurfaces(Rectangle2D pieArea, int depth) {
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

        drawSectionHeight(
                g2, arc, depth, outlinePaint, outlineStroke);
    }
}

private void drawSectionHeight(Graphics2D g2, Arc2D arc, int depth,
                               Paint outlinePaint, Stroke outlineStroke) {
    Point2D start = arc.getStartPoint();

    int[] xPoints = new int[] {
        (int) arc.getCenterX(),
        (int) arc.getCenterX(),
        (int) start.getX(),
        (int) start.getX()
    };
    int[] yPoints = new int[] {
        (int) arc.getCenterY(),
        (int) arc.getCenterY() - depth,
        (int) start.getY() - depth,
        (int) start.getY()
    };

    Polygon side = new Polygon(xPoints, yPoints, 4);
    g2.setPaint(Color.lightGray);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(side);
}

private void drawSectionSides(Graphics2D g2, List arcs,
                              Rectangle2D pieArea, Area front, Area back,
                              boolean drawFront, boolean drawBack) {
    int sectionCount = arcs.size();

    for (int sectionIndex = 0; sectionIndex < sectionCount; sectionIndex++) {
        Arc2D arc = (Arc2D) arcs.get(sectionIndex);
        if (arc == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        drawSide(g2, pieArea, arc, front, back,
                lookupSectionPaint(key),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key),
                drawFront, drawBack);
    }
}

private void drawTopSections(Graphics2D g2, List arcs, List sectionKeys,
                             PieDataset dataset, Rectangle2D pieArea,
                             int depth, PlotRenderingInfo info) {
    int sectionCount = arcs.size();

    for (int sectionIndex = 0; sectionIndex < sectionCount; sectionIndex++) {
        Arc2D lowerArc = (Arc2D) arcs.get(sectionIndex);
        if (lowerArc == null) {
            continue;
        }

        Arc2D upperArc = new Arc2D.Double(
                pieArea.getX(),
                pieArea.getY(),
                pieArea.getWidth(),
                pieArea.getHeight() - depth,
                lowerArc.getAngleStart(),
                lowerArc.getAngleExtent(),
                Arc2D.PIE);

        Comparable key = (Comparable) sectionKeys.get(sectionIndex);
        Paint paint = lookupSectionPaint(key, true);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);

        addSectionEntity(
                info, upperArc, dataset, key, sectionIndex);
    }
}

private void addSectionEntity(PlotRenderingInfo info, Shape section,
                              PieDataset dataset, Comparable key,
                              int sectionIndex) {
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

    PieSectionEntity entity = new PieSectionEntity(
            section, dataset, getPieIndex(), sectionIndex,
            key, toolTip, url);
    entities.add(entity);
}

private void drawPieLabels(Graphics2D g2, List keys, double totalValue,
                           Rectangle2D originalPlotArea,
                           Pie3DLayout layout) {
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(),
            originalPlotArea.getY(),
            originalPlotArea.getWidth(),
            originalPlotArea.getHeight() - layout.depth);

    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                layout.linkArea, layout.state);
    }
    else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea,
                layout.linkArea, layout.state);
    }
}

private static class Pie3DLayout {

    private final PiePlotState state;
    private final Rectangle2D pieArea;
    private final Rectangle2D linkArea;
    private final int depth;

    private Pie3DLayout(PiePlotState state, Rectangle2D pieArea,
                        Rectangle2D linkArea, int depth) {
        this.state = state;
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.depth = depth;
    }
}