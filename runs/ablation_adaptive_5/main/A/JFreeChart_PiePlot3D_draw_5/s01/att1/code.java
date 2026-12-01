public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    updateRenderingInfo(info, plotArea);

    Graphics2D graphics = (Graphics2D) g2.create();
    try {
        drawBackground(graphics, plotArea);
        graphics.clip(plotArea);

        PiePlotState state = initialise(
                graphics, plotArea, this, null, info);
        Pie3DGeometry geometry = createGeometry(plotArea, state);

        drawDebugAreas(graphics, plotArea, geometry);

        PieDataset dataset = getDataset();
        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(graphics, plotArea);
            return;
        }

        List sectionKeys = dataset.getKeys();
        if (sectionKeys.size() > plotArea.getWidth()) {
            drawTooManyElementsMessage(graphics, plotArea);
            return;
        }
        if (sectionKeys.isEmpty() || geometry.depth < 0) {
            return;
        }

        Composite originalComposite = graphics.getComposite();
        graphics.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        try {
            double totalValue =
                    DatasetUtilities.calculatePieDatasetTotal(dataset);
            List<Arc2D.Double> arcs = createSectionArcs(
                    dataset, sectionKeys, geometry, totalValue);

            PieSurfaces surfaces = createPieSurfaces(geometry);
            drawPieBody(graphics, geometry, arcs, surfaces);
            drawTopSections(
                    graphics, dataset, sectionKeys, arcs, geometry, info);
            drawPieLabels(
                    graphics, dataset, totalValue, originalPlotArea,
                    geometry, state);
        } finally {
            graphics.setComposite(originalComposite);
        }
    } finally {
        graphics.dispose();
        drawOutline(g2, originalPlotArea);
    }
}

private void updateRenderingInfo(PlotRenderingInfo info,
                                 Rectangle2D plotArea) {
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
}

private Pie3DGeometry createGeometry(Rectangle2D plotArea,
                                     PiePlotState state) {
    double gapPercent = getInteriorGap();
    double labelPercent = getLabelGenerator() == null
            ? 0.0
            : getLabelGap() + getMaximumLabelWidth();

    double horizontalGap = plotArea.getWidth()
            * (gapPercent + labelPercent) * 2.0;
    double verticalGap = plotArea.getHeight() * gapPercent * 2.0;

    Rectangle2D linkBounds = new Rectangle2D.Double(
            plotArea.getX() + horizontalGap / 2.0,
            plotArea.getY() + verticalGap / 2.0,
            plotArea.getWidth() - horizontalGap,
            plotArea.getHeight() - verticalGap);

    if (isCircular()) {
        linkBounds = makeSquare(linkBounds);
    }

    Rectangle2D debugLinkArea = new Rectangle2D.Double(
            linkBounds.getX(),
            linkBounds.getY(),
            linkBounds.getWidth(),
            linkBounds.getHeight() * (1.0 - this.depthFactor));
    state.setLinkArea(debugLinkArea);

    Rectangle2D explodedPieArea = shrink(
            linkBounds, getLabelLinkMargin());
    state.setExplodedPieArea(explodedPieArea);

    double maximumExplodePercent = getMaximumExplodePercent();
    double explodeMargin = maximumExplodePercent
            / (1.0 + maximumExplodePercent);
    Rectangle2D pieArea = shrink(explodedPieArea, explodeMargin);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(
            linkBounds.getX(),
            linkBounds.getY(),
            linkBounds.getWidth(),
            linkBounds.getHeight() - depth);

    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return new Pie3DGeometry(
            debugLinkArea, explodedPieArea, pieArea, linkArea, depth);
}

private Rectangle2D makeSquare(Rectangle2D area) {
    double size = Math.min(area.getWidth(), area.getHeight());
    return new Rectangle2D.Double(
            area.getCenterX() - size / 2.0,
            area.getCenterY() - size / 2.0,
            size,
            size);
}

private Rectangle2D shrink(Rectangle2D area, double margin) {
    double horizontal = area.getWidth() * margin;
    double vertical = area.getHeight() * margin;
    return new Rectangle2D.Double(
            area.getX() + horizontal / 2.0,
            area.getY() + vertical / 2.0,
            area.getWidth() - horizontal,
            area.getHeight() - vertical);
}

private void drawDebugAreas(Graphics2D g2, Rectangle2D plotArea,
                            Pie3DGeometry geometry) {
    if (DEBUG_DRAW_INTERIOR) {
        double horizontalGap = plotArea.getWidth() * getInteriorGap();
        double verticalGap = plotArea.getHeight() * getInteriorGap();

        g2.setPaint(Color.lightGray);
        g2.draw(new Rectangle2D.Double(
                plotArea.getX() + horizontalGap,
                plotArea.getY() + verticalGap,
                plotArea.getWidth() - 2.0 * horizontalGap,
                plotArea.getHeight() - 2.0 * verticalGap));
    }

    if (DEBUG_DRAW_LINK_AREA) {
        g2.setPaint(Color.blue);
        g2.draw(geometry.debugLinkArea);

        g2.setPaint(Color.yellow);
        g2.draw(new Ellipse2D.Double(
                geometry.debugLinkArea.getX(),
                geometry.debugLinkArea.getY(),
                geometry.debugLinkArea.getWidth(),
                geometry.debugLinkArea.getHeight()));
    }
}

private void drawTooManyElementsMessage(Graphics2D g2,
                                        Rectangle2D plotArea) {
    String message = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);

    FontMetrics metrics = g2.getFontMetrics(font);
    double x = plotArea.getCenterX()
            - metrics.stringWidth(message) / 2.0;
    double y = plotArea.getCenterY();

    g2.drawString(message, (float) x, (float) y);
}

private List<Arc2D.Double> createSectionArcs(
        PieDataset dataset, List sectionKeys, Pie3DGeometry geometry,
        double totalValue) {

    List<Arc2D.Double> arcs =
            new ArrayList<Arc2D.Double>(sectionKeys.size());

    double runningTotal = 0.0;
    double startAngle = getStartAngle();
    double direction = getDirection().getFactor();
    double minimumAngle = getMinimumArcAngleToDraw();

    for (Object keyObject : sectionKeys) {
        Comparable key = (Comparable) keyObject;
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

        if (Math.abs(angle2 - angle1) > minimumAngle) {
            arcs.add(new Arc2D.Double(
                    geometry.pieArea.getX(),
                    geometry.pieArea.getY() + geometry.depth,
                    geometry.pieArea.getWidth(),
                    geometry.pieArea.getHeight() - geometry.depth,
                    angle1,
                    angle2 - angle1,
                    Arc2D.PIE));
        } else {
            arcs.add(null);
        }

        runningTotal += value;
    }

    return arcs;
}

private PieSurfaces createPieSurfaces(Pie3DGeometry geometry) {
    Rectangle2D pieArea = geometry.pieArea;
    int depth = geometry.depth;
    double faceHeight = pieArea.getHeight() - depth;

    Ellipse2D top = new Ellipse2D.Double(
            pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), faceHeight);
    Ellipse2D bottom = new Ellipse2D.Double(
            pieArea.getX(), pieArea.getY() + depth,
            pieArea.getWidth(), faceHeight);

    Rectangle2D lower = new Rectangle2D.Double(
            top.getX(),
            top.getCenterY(),
            pieArea.getWidth(),
            bottom.getMaxY() - top.getCenterY());
    Rectangle2D upper = new Rectangle2D.Double(
            pieArea.getX(),
            top.getY(),
            pieArea.getWidth(),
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

    return new PieSurfaces(front, back);
}

private void drawPieBody(Graphics2D g2, Pie3DGeometry geometry,
                         List<Arc2D.Double> arcs, PieSurfaces surfaces) {
    Shape savedClip = g2.getClip();
    try {
        drawBottomSections(g2, arcs, geometry.depth);

        g2.setPaint(Color.gray);
        g2.fill(surfaces.back);
        g2.fill(surfaces.front);

        drawSectionSides(
                g2, geometry.pieArea, arcs, surfaces, false, true);
        drawSectionSides(
                g2, geometry.pieArea, arcs, surfaces, true, false);
    } finally {
        g2.setClip(savedClip);
    }
}

private void drawBottomSections(Graphics2D g2,
                                List<Arc2D.Double> arcs, int depth) {
    for (int sectionIndex = 0; sectionIndex < arcs.size(); sectionIndex++) {
        Arc2D.Double arc = arcs.get(sectionIndex);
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
    int centerX = (int) arc.getCenterX();
    int centerY = (int) arc.getCenterY();
    int startX = (int) start.getX();
    int startY = (int) start.getY();

    Polygon side = new Polygon(
            new int[] {centerX, centerX, startX, startX},
            new int[] {centerY, centerY - depth,
                    startY - depth, startY},
            4);

    g2.setPaint(Color.lightGray);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(side);
}

private void drawSectionSides(Graphics2D g2, Rectangle2D pieArea,
                              List<Arc2D.Double> arcs,
                              PieSurfaces surfaces,
                              boolean drawFront, boolean drawBack) {
    for (int sectionIndex = 0; sectionIndex < arcs.size(); sectionIndex++) {
        Arc2D segment = arcs.get(sectionIndex);
        if (segment == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        drawSide(
                g2,
                pieArea,
                segment,
                surfaces.front,
                surfaces.back,
                lookupSectionPaint(key),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key),
                drawFront,
                drawBack);
    }
}

private void drawTopSections(Graphics2D g2, PieDataset dataset,
                             List sectionKeys,
                             List<Arc2D.Double> arcs,
                             Pie3DGeometry geometry,
                             PlotRenderingInfo info) {
    for (int sectionIndex = 0; sectionIndex < arcs.size(); sectionIndex++) {
        Arc2D.Double lowerArc = arcs.get(sectionIndex);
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
                info, dataset, upperArc, sectionIndex, key);
    }
}

private void addSectionEntity(PlotRenderingInfo info, PieDataset dataset,
                              Shape area, int sectionIndex,
                              Comparable key) {
    if (info == null || info.getOwner() == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    String tooltip = null;
    PieToolTipGenerator tooltipGenerator = getToolTipGenerator();
    if (tooltipGenerator != null) {
        tooltip = tooltipGenerator.generateToolTip(dataset, key);
    }

    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(
                dataset, key, getPieIndex());
    }

    entities.add(new PieSectionEntity(
            area,
            dataset,
            getPieIndex(),
            sectionIndex,
            key,
            tooltip,
            url));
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
        drawSimpleLabels(
                g2, keys, totalValue, adjustedPlotArea,
                geometry.linkArea, state);
    } else {
        drawLabels(
                g2, keys, totalValue, adjustedPlotArea,
                geometry.linkArea, state);
    }
}

private static final class Pie3DGeometry {
    private final Rectangle2D debugLinkArea;
    private final Rectangle2D explodedPieArea;
    private final Rectangle2D pieArea;
    private final Rectangle2D linkArea;
    private final int depth;

    private Pie3DGeometry(Rectangle2D debugLinkArea,
                          Rectangle2D explodedPieArea,
                          Rectangle2D pieArea,
                          Rectangle2D linkArea,
                          int depth) {
        this.debugLinkArea = debugLinkArea;
        this.explodedPieArea = explodedPieArea;
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.depth = depth;
    }
}

private static final class PieSurfaces {
    private final Area front;
    private final Area back;

    private PieSurfaces(Area front, Area back) {
        this.front = front;
        this.back = back;
    }
}