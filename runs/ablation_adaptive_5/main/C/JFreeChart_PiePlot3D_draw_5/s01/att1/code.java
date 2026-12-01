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

    try {
        g2.clip(plotArea);

        drawInteriorArea(g2, plotArea);

        Pie3DGeometry geometry = createGeometry(plotArea);
        PiePlotState state = initialise(g2, plotArea, this, null, info);
        configureState(state, geometry);

        drawLinkArea(g2, geometry.initialLinkArea);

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
        List arcs = createSectionArcs(dataset, sectionKeys, geometry,
                totalValue);

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        drawPie(g2, dataset, sectionKeys, arcs, geometry, info);
        drawPieLabels(g2, dataset, totalValue, originalPlotArea,
                geometry, state);
    }
    finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
        drawOutline(g2, originalPlotArea);
    }
}

private void drawInteriorArea(Graphics2D g2, Rectangle2D plotArea) {
    if (!DEBUG_DRAW_INTERIOR) {
        return;
    }

    double hGap = plotArea.getWidth() * getInteriorGap();
    double vGap = plotArea.getHeight() * getInteriorGap();
    Rectangle2D interior = new Rectangle2D.Double(
            plotArea.getX() + hGap,
            plotArea.getY() + vGap,
            plotArea.getWidth() - 2.0 * hGap,
            plotArea.getHeight() - 2.0 * vGap);

    g2.setPaint(Color.lightGray);
    g2.draw(interior);
}

private Pie3DGeometry createGeometry(Rectangle2D plotArea) {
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

    Rectangle2D initialLinkArea = new Rectangle2D.Double(
            linkX, linkY, linkW, linkH * (1.0 - this.depthFactor));

    double hMargin = linkW * getLabelLinkMargin();
    double vMargin = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(
            linkX + hMargin / 2.0,
            linkY + vMargin / 2.0,
            linkW - hMargin,
            linkH - vMargin);

    double maximumExplodePercent = getMaximumExplodePercent();
    double explodePercent = maximumExplodePercent
            / (1.0 + maximumExplodePercent);
    double hInset = explodeArea.getWidth() * explodePercent;
    double vInset = explodeArea.getHeight() * explodePercent;

    Rectangle2D pieArea = new Rectangle2D.Double(
            explodeArea.getX() + hInset / 2.0,
            explodeArea.getY() + vInset / 2.0,
            explodeArea.getWidth() - hInset,
            explodeArea.getHeight() - vInset);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(
            linkX, linkY, linkW, linkH - depth);

    return new Pie3DGeometry(initialLinkArea, explodeArea, pieArea,
            linkArea, depth);
}

private void configureState(PiePlotState state, Pie3DGeometry geometry) {
    Rectangle2D pieArea = geometry.pieArea;

    state.setLinkArea(geometry.linkArea);
    state.setExplodedPieArea(geometry.explodeArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - geometry.depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius(
            (pieArea.getHeight() - geometry.depth) / 2.0);
}

private void drawLinkArea(Graphics2D g2, Rectangle2D linkArea) {
    if (!DEBUG_DRAW_LINK_AREA) {
        return;
    }

    g2.setPaint(Color.blue);
    g2.draw(linkArea);
    g2.setPaint(Color.yellow);
    g2.draw(new Ellipse2D.Double(
            linkArea.getX(),
            linkArea.getY(),
            linkArea.getWidth(),
            linkArea.getHeight()));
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
                               Pie3DGeometry geometry,
                               double totalValue) {
    List arcs = new ArrayList();
    double runningTotal = 0.0;
    double direction = getDirection().getFactor();
    double startAngle = getStartAngle();
    Rectangle2D pieArea = geometry.pieArea;

    Iterator iterator = sectionKeys.iterator();
    while (iterator.hasNext()) {
        Comparable key = (Comparable) iterator.next();
        Number dataValue = dataset.getValue(key);

        if (dataValue == null || dataValue.doubleValue() <= 0.0) {
            arcs.add(null);
            continue;
        }

        double value = dataValue.doubleValue();
        double angle1 = startAngle
                + direction * runningTotal * 360.0 / totalValue;
        double angle2 = startAngle
                + direction * (runningTotal + value) * 360.0 / totalValue;

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcs.add(new Arc2D.Double(
                    pieArea.getX(),
                    pieArea.getY() + geometry.depth,
                    pieArea.getWidth(),
                    pieArea.getHeight() - geometry.depth,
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

private void drawPie(Graphics2D g2, PieDataset dataset, List sectionKeys,
                     List arcs, Pie3DGeometry geometry,
                     PlotRenderingInfo info) {
    Shape oldClip = g2.getClip();
    try {
        Area[] sides = createPieSides(geometry);
        Area front = sides[0];
        Area back = sides[1];

        drawBottomSections(g2, arcs, geometry);
        g2.setPaint(Color.gray);
        g2.fill(back);
        g2.fill(front);

        drawSectionSides(g2, arcs, geometry.pieArea, front, back,
                false, true);
        drawSectionSides(g2, arcs, geometry.pieArea, front, back,
                true, false);
    }
    finally {
        g2.setClip(oldClip);
    }

    drawTopSections(g2, dataset, sectionKeys, arcs, geometry, info);
}

private Area[] createPieSides(Pie3DGeometry geometry) {
    Rectangle2D pieArea = geometry.pieArea;
    double visibleHeight = pieArea.getHeight() - geometry.depth;

    Ellipse2D top = new Ellipse2D.Double(
            pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), visibleHeight);
    Ellipse2D bottom = new Ellipse2D.Double(
            pieArea.getX(), pieArea.getY() + geometry.depth,
            pieArea.getWidth(), visibleHeight);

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

private void drawBottomSections(Graphics2D g2, List arcs,
                                Pie3DGeometry geometry) {
    int sectionCount = arcs.size();
    for (int sectionIndex = 0; sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D arc = (Arc2D) arcs.get(sectionIndex);
        if (arc == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        fillAndOutline(g2, arc, paint, outlinePaint, outlineStroke);
        drawSectionHeight(g2, arc, geometry.depth,
                outlinePaint, outlineStroke);
    }
}

private void drawSectionHeight(Graphics2D g2, Arc2D arc, int depth,
                               Paint outlinePaint,
                               Stroke outlineStroke) {
    Point2D start = arc.getStartPoint();
    int centerX = (int) arc.getCenterX();
    int centerY = (int) arc.getCenterY();
    int startX = (int) start.getX();
    int startY = (int) start.getY();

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
    int sectionIndex = 0;
    Iterator iterator = arcs.iterator();

    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(sectionIndex);
            drawSide(g2, pieArea, segment, front, back,
                    lookupSectionPaint(key),
                    lookupSectionOutlinePaint(key),
                    lookupSectionOutlineStroke(key),
                    drawFront, drawBack);
        }
        sectionIndex++;
    }
}

private void drawTopSections(Graphics2D g2, PieDataset dataset,
                             List sectionKeys, List arcs,
                             Pie3DGeometry geometry,
                             PlotRenderingInfo info) {
    Rectangle2D pieArea = geometry.pieArea;
    int sectionCount = arcs.size();

    for (int sectionIndex = 0; sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D bottomArc = (Arc2D) arcs.get(sectionIndex);
        if (bottomArc == null) {
            continue;
        }

        Arc2D upperArc = new Arc2D.Double(
                pieArea.getX(),
                pieArea.getY(),
                pieArea.getWidth(),
                pieArea.getHeight() - geometry.depth,
                bottomArc.getAngleStart(),
                bottomArc.getAngleExtent(),
                Arc2D.PIE);

        Comparable key = (Comparable) sectionKeys.get(sectionIndex);
        fillAndOutline(g2, upperArc,
                lookupSectionPaint(key, true),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key));

        addSectionEntity(info, upperArc, dataset, key, sectionIndex);
    }
}

private void fillAndOutline(Graphics2D g2, Shape shape, Paint paint,
                            Paint outlinePaint, Stroke outlineStroke) {
    g2.setPaint(paint);
    g2.fill(shape);
    g2.setStroke(outlineStroke);
    g2.setPaint(outlinePaint);
    g2.draw(shape);
}

private void addSectionEntity(PlotRenderingInfo info, Shape section,
                              PieDataset dataset, Comparable key,
                              int sectionIndex) {
    if (info == null || info.getOwner() == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    String toolTip = null;
    PieToolTipGenerator generator = getToolTipGenerator();
    if (generator != null) {
        toolTip = generator.generateToolTip(dataset, key);
    }

    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(dataset, key, getPieIndex());
    }

    entities.add(new PieSectionEntity(
            section, dataset, getPieIndex(), sectionIndex,
            key, toolTip, url));
}

private void drawPieLabels(Graphics2D g2, PieDataset dataset,
                           double totalValue,
                           Rectangle2D originalPlotArea,
                           Pie3DGeometry geometry,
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

private static final class Pie3DGeometry {

    private final Rectangle2D initialLinkArea;
    private final Rectangle2D explodeArea;
    private final Rectangle2D pieArea;
    private final Rectangle2D linkArea;
    private final int depth;

    private Pie3DGeometry(Rectangle2D initialLinkArea,
                          Rectangle2D explodeArea,
                          Rectangle2D pieArea,
                          Rectangle2D linkArea,
                          int depth) {
        this.initialLinkArea = initialLinkArea;
        this.explodeArea = explodeArea;
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.depth = depth;
    }
}