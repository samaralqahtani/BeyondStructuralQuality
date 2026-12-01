public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    updatePlotInfo(info, plotArea);
    drawBackground(g2, plotArea);

    Shape savedClip = g2.getClip();
    Composite savedComposite = g2.getComposite();

    try {
        g2.clip(plotArea);
        drawInteriorDebugArea(g2, plotArea);

        PiePlotState state = initialise(g2, plotArea, this, null, info);
        PieGeometry geometry = createPieGeometry(g2, plotArea, state);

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

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        double totalValue
                = DatasetUtilities.calculatePieDatasetTotal(dataset);
        List arcs = createSectionArcs(
                dataset, sectionKeys, geometry.pieArea,
                geometry.depth, totalValue);

        drawPieBody(g2, arcs, geometry.pieArea, geometry.depth);
        drawTopSections(g2, dataset, sectionKeys, arcs, geometry, info);
        drawPieLabels(g2, dataset, totalValue, originalPlotArea,
                geometry, state);
    }
    finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
        drawOutline(g2, originalPlotArea);
    }
}

private void updatePlotInfo(PlotRenderingInfo info, Rectangle2D plotArea) {
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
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

private PieGeometry createPieGeometry(Graphics2D g2, Rectangle2D plotArea,
                                      PiePlotState state) {

    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }

    double horizontalGap = plotArea.getWidth()
            * (gapPercent + labelPercent) * 2.0;
    double verticalGap = plotArea.getHeight() * gapPercent * 2.0;

    double linkX = plotArea.getX() + horizontalGap / 2.0;
    double linkY = plotArea.getY() + verticalGap / 2.0;
    double linkWidth = plotArea.getWidth() - horizontalGap;
    double linkHeight = plotArea.getHeight() - verticalGap;

    if (isCircular()) {
        double radius = Math.min(linkWidth, linkHeight) / 2.0;
        linkX = linkX + linkWidth / 2.0 - radius;
        linkY = linkY + linkHeight / 2.0 - radius;
        linkWidth = radius * 2.0;
        linkHeight = radius * 2.0;
    }

    Rectangle2D debugLinkArea = new Rectangle2D.Double(
            linkX, linkY, linkWidth,
            linkHeight * (1.0 - this.depthFactor));
    state.setLinkArea(debugLinkArea);
    drawLinkAreaDebug(g2, debugLinkArea);

    double horizontalMargin = linkWidth * getLabelLinkMargin();
    double verticalMargin = linkHeight * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(
            linkX + horizontalMargin / 2.0,
            linkY + verticalMargin / 2.0,
            linkWidth - horizontalMargin,
            linkHeight - verticalMargin);
    state.setExplodedPieArea(explodeArea);

    double maximumExplodePercent = getMaximumExplodePercent();
    double explodePercent = maximumExplodePercent
            / (1.0 + maximumExplodePercent);
    double explodeWidth = explodeArea.getWidth() * explodePercent;
    double explodeHeight = explodeArea.getHeight() * explodePercent;

    Rectangle2D pieArea = new Rectangle2D.Double(
            explodeArea.getX() + explodeWidth / 2.0,
            explodeArea.getY() + explodeHeight / 2.0,
            explodeArea.getWidth() - explodeWidth,
            explodeArea.getHeight() - explodeHeight);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(
            linkX, linkY, linkWidth, linkHeight - depth);

    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return new PieGeometry(pieArea, linkArea, depth);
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

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcs.add(new Arc2D.Double(
                    pieArea.getX(),
                    pieArea.getY() + depth,
                    pieArea.getWidth(),
                    pieArea.getHeight() - depth,
                    angle1,
                    angle2 - angle1,
                    Arc2D.PIE));
        }
        else {
            arcs.add(null);
        }

        runningTotal += value;
    }

    return arcs;
}

private void drawPieBody(Graphics2D g2, List arcs,
                         Rectangle2D pieArea, int depth) {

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

    Shape savedClip = g2.getClip();
    try {
        drawBottomSections(g2, arcs, depth);

        g2.setPaint(Color.gray);
        g2.fill(back);
        g2.fill(front);

        drawSectionSides(g2, arcs, pieArea, front, back, false, true);
        drawSectionSides(g2, arcs, pieArea, front, back, true, false);
    }
    finally {
        g2.setClip(savedClip);
    }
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
                             PieGeometry geometry,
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
        Paint paint = lookupSectionPaint(key, true);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);

        addSectionEntity(
                info, dataset, key, sectionIndex, upperArc);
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
        url = getURLGenerator().generateURL(
                dataset, key, getPieIndex());
    }

    PieSectionEntity entity = new PieSectionEntity(
            sectionArea, dataset, getPieIndex(), sectionIndex,
            key, toolTip, url);
    entities.add(entity);
}

private void drawPieLabels(Graphics2D g2, PieDataset dataset,
                           double totalValue,
                           Rectangle2D originalPlotArea,
                           PieGeometry geometry,
                           PiePlotState state) {

    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(),
            originalPlotArea.getY(),
            originalPlotArea.getWidth(),
            originalPlotArea.getHeight() - geometry.depth);

    List keys = dataset.getKeys();
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                geometry.linkArea, state);
    }
    else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea,
                geometry.linkArea, state);
    }
}

private static final class PieGeometry {

    private final Rectangle2D pieArea;
    private final Rectangle2D linkArea;
    private final int depth;

    private PieGeometry(Rectangle2D pieArea, Rectangle2D linkArea,
                        int depth) {
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.depth = depth;
    }
}