public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    updateRenderingInfo(info, plotArea);
    drawBackground(g2, plotArea);

    Shape savedClip = g2.getClip();
    Composite savedComposite = g2.getComposite();

    try {
        g2.clip(plotArea);

        PiePlotState state = initialise(g2, plotArea, this, null, info);
        PieGeometry geometry = createPieGeometry(plotArea);

        state.setLinkArea(geometry.initialLinkArea);
        state.setExplodedPieArea(geometry.explodeArea);

        drawDebugAreas(g2, plotArea, geometry);

        Rectangle2D pieArea = geometry.pieArea;
        int depth = (int) (pieArea.getHeight() * this.depthFactor);
        if (depth < 0) {
            return;
        }

        Rectangle2D linkArea = new Rectangle2D.Double(
                geometry.linkArea.getX(),
                geometry.linkArea.getY(),
                geometry.linkArea.getWidth(),
                geometry.linkArea.getHeight() - depth
        );
        configureState(state, pieArea, linkArea, depth);

        PieDataset dataset = getDataset();
        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(g2, plotArea);
            return;
        }

        List sectionKeys = dataset.getKeys();
        if (sectionKeys.isEmpty()) {
            return;
        }

        if (sectionKeys.size() > plotArea.getWidth()) {
            drawTooManyElementsMessage(g2, plotArea);
            return;
        }

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
        List<Arc2D.Double> arcs = createSectionArcs(
                dataset, sectionKeys, pieArea, depth, totalValue);

        PieFaces faces = createPieFaces(pieArea, depth);

        drawBottomSections(g2, arcs, depth);
        drawPieWalls(g2, arcs, pieArea, faces);
        drawTopSections(g2, arcs, sectionKeys, dataset, pieArea, depth, info);

        Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
                originalPlotArea.getX(),
                originalPlotArea.getY(),
                originalPlotArea.getWidth(),
                originalPlotArea.getHeight() - depth
        );

        drawPieLabels(
                g2, sectionKeys, totalValue, adjustedPlotArea, linkArea, state);

    } finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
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

private PieGeometry createPieGeometry(Rectangle2D plotArea) {
    double labelPercent = getLabelGenerator() == null
            ? 0.0
            : getLabelGap() + getMaximumLabelWidth();

    double horizontalGap = plotArea.getWidth()
            * (getInteriorGap() + labelPercent) * 2.0;
    double verticalGap = plotArea.getHeight()
            * getInteriorGap() * 2.0;

    Rectangle2D linkArea = new Rectangle2D.Double(
            plotArea.getX() + horizontalGap / 2.0,
            plotArea.getY() + verticalGap / 2.0,
            plotArea.getWidth() - horizontalGap,
            plotArea.getHeight() - verticalGap
    );

    if (isCircular()) {
        linkArea = makeSquare(linkArea);
    }

    Rectangle2D initialLinkArea = new Rectangle2D.Double(
            linkArea.getX(),
            linkArea.getY(),
            linkArea.getWidth(),
            linkArea.getHeight() * (1.0 - this.depthFactor)
    );

    double horizontalMargin =
            linkArea.getWidth() * getLabelLinkMargin();
    double verticalMargin =
            linkArea.getHeight() * getLabelLinkMargin();

    Rectangle2D explodeArea = new Rectangle2D.Double(
            linkArea.getX() + horizontalMargin / 2.0,
            linkArea.getY() + verticalMargin / 2.0,
            linkArea.getWidth() - horizontalMargin,
            linkArea.getHeight() - verticalMargin
    );

    double maximumExplodePercent = getMaximumExplodePercent();
    double shrinkPercent =
            maximumExplodePercent / (1.0 + maximumExplodePercent);

    double horizontalShrink = explodeArea.getWidth() * shrinkPercent;
    double verticalShrink = explodeArea.getHeight() * shrinkPercent;

    Rectangle2D pieArea = new Rectangle2D.Double(
            explodeArea.getX() + horizontalShrink / 2.0,
            explodeArea.getY() + verticalShrink / 2.0,
            explodeArea.getWidth() - horizontalShrink,
            explodeArea.getHeight() - verticalShrink
    );

    return new PieGeometry(
            linkArea, initialLinkArea, explodeArea, pieArea);
}

private Rectangle2D makeSquare(Rectangle2D area) {
    double diameter = Math.min(area.getWidth(), area.getHeight());

    return new Rectangle2D.Double(
            area.getCenterX() - diameter / 2.0,
            area.getCenterY() - diameter / 2.0,
            diameter,
            diameter
    );
}

private void configureState(PiePlotState state, Rectangle2D pieArea,
                            Rectangle2D linkArea, int depth) {
    state.setLinkArea(linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
}

private void drawDebugAreas(Graphics2D g2, Rectangle2D plotArea,
                            PieGeometry geometry) {
    if (DEBUG_DRAW_INTERIOR) {
        double horizontalGap =
                plotArea.getWidth() * getInteriorGap();
        double verticalGap =
                plotArea.getHeight() * getInteriorGap();

        Rectangle2D interiorArea = new Rectangle2D.Double(
                plotArea.getX() + horizontalGap,
                plotArea.getY() + verticalGap,
                plotArea.getWidth() - 2.0 * horizontalGap,
                plotArea.getHeight() - 2.0 * verticalGap
        );

        g2.setPaint(Color.lightGray);
        g2.draw(interiorArea);
    }

    if (DEBUG_DRAW_LINK_AREA) {
        Rectangle2D linkArea = geometry.initialLinkArea;

        g2.setPaint(Color.blue);
        g2.draw(linkArea);

        g2.setPaint(Color.yellow);
        g2.draw(new Ellipse2D.Double(
                linkArea.getX(),
                linkArea.getY(),
                linkArea.getWidth(),
                linkArea.getHeight()
        ));
    }
}

private void drawTooManyElementsMessage(Graphics2D g2,
                                        Rectangle2D plotArea) {
    String message = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);

    g2.setFont(font);
    FontMetrics metrics = g2.getFontMetrics(font);

    double x = plotArea.getX()
            + (plotArea.getWidth() - metrics.stringWidth(message)) / 2.0;
    double y = plotArea.getY() + plotArea.getHeight() / 2.0;

    g2.drawString(message, (int) x, (int) y);
}

private List<Arc2D.Double> createSectionArcs(
        PieDataset dataset, List sectionKeys, Rectangle2D pieArea,
        int depth, double totalValue) {

    List<Arc2D.Double> arcs =
            new ArrayList<Arc2D.Double>(sectionKeys.size());

    double runningTotal = 0.0;
    double startAngle = getStartAngle();
    double direction = getDirection().getFactor();

    for (Object sectionKey : sectionKeys) {
        Comparable key = (Comparable) sectionKey;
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
                    pieArea.getY() + depth,
                    pieArea.getWidth(),
                    pieArea.getHeight() - depth,
                    angle1,
                    angle2 - angle1,
                    Arc2D.PIE
            ));
        } else {
            arcs.add(null);
        }

        runningTotal += value;
    }

    return arcs;
}

private PieFaces createPieFaces(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(
            pieArea.getX(),
            pieArea.getY(),
            pieArea.getWidth(),
            pieArea.getHeight() - depth
    );

    Ellipse2D bottom = new Ellipse2D.Double(
            pieArea.getX(),
            pieArea.getY() + depth,
            pieArea.getWidth(),
            pieArea.getHeight() - depth
    );

    Rectangle2D lower = new Rectangle2D.Double(
            top.getX(),
            top.getCenterY(),
            pieArea.getWidth(),
            bottom.getMaxY() - top.getCenterY()
    );

    Rectangle2D upper = new Rectangle2D.Double(
            pieArea.getX(),
            top.getY(),
            pieArea.getWidth(),
            bottom.getCenterY() - top.getY()
    );

    Area topBody = new Area(top);
    topBody.add(new Area(lower));

    Area bottomBody = new Area(bottom);
    bottomBody.add(new Area(upper));

    Area pie = new Area(topBody);
    pie.intersect(bottomBody);

    Area front = new Area(pie);
    front.subtract(new Area(top));

    Area back = new Area(pie);
    back.subtract(new Area(bottom));

    return new PieFaces(front, back);
}

private void drawBottomSections(Graphics2D g2,
                                List<Arc2D.Double> arcs, int depth) {
    for (int sectionIndex = 0; sectionIndex < arcs.size(); sectionIndex++) {
        Arc2D.Double arc = arcs.get(sectionIndex);
        if (arc == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        Paint sectionPaint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(sectionPaint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);

        drawSectionHeight(
                g2, arc, depth, outlinePaint, outlineStroke);
    }
}

private void drawSectionHeight(Graphics2D g2, Arc2D arc, int depth,
                               Paint outlinePaint,
                               Stroke outlineStroke) {
    Point2D startPoint = arc.getStartPoint();

    int centerX = (int) arc.getCenterX();
    int centerY = (int) arc.getCenterY();
    int startX = (int) startPoint.getX();
    int startY = (int) startPoint.getY();

    Polygon side = new Polygon(
            new int[] {centerX, centerX, startX, startX},
            new int[] {
                    centerY,
                    centerY - depth,
                    startY - depth,
                    startY
            },
            4
    );

    g2.setPaint(Color.lightGray);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(side);
}

private void drawPieWalls(Graphics2D g2, List<Arc2D.Double> arcs,
                          Rectangle2D pieArea, PieFaces faces) {
    g2.setPaint(Color.gray);
    g2.fill(faces.back);
    g2.fill(faces.front);

    drawPieWallPass(
            g2, arcs, pieArea, faces, false, true);
    drawPieWallPass(
            g2, arcs, pieArea, faces, true, false);
}

private void drawPieWallPass(Graphics2D g2,
                             List<Arc2D.Double> arcs,
                             Rectangle2D pieArea,
                             PieFaces faces,
                             boolean drawFront,
                             boolean drawBack) {
    for (int sectionIndex = 0;
         sectionIndex < arcs.size();
         sectionIndex++) {

        Arc2D segment = arcs.get(sectionIndex);
        if (segment == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);

        drawSide(
                g2,
                pieArea,
                segment,
                faces.front,
                faces.back,
                lookupSectionPaint(key),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key),
                drawFront,
                drawBack
        );
    }
}

private void drawTopSections(Graphics2D g2,
                             List<Arc2D.Double> arcs,
                             List sectionKeys,
                             PieDataset dataset,
                             Rectangle2D pieArea,
                             int depth,
                             PlotRenderingInfo info) {
    for (int sectionIndex = 0;
         sectionIndex < arcs.size();
         sectionIndex++) {

        Arc2D.Double bottomArc = arcs.get(sectionIndex);
        if (bottomArc == null) {
            continue;
        }

        Arc2D.Double topArc = new Arc2D.Double(
                pieArea.getX(),
                pieArea.getY(),
                pieArea.getWidth(),
                pieArea.getHeight() - depth,
                bottomArc.getAngleStart(),
                bottomArc.getAngleExtent(),
                Arc2D.PIE
        );

        Comparable key = (Comparable) sectionKeys.get(sectionIndex);

        g2.setPaint(lookupSectionPaint(key, true));
        g2.fill(topArc);
        g2.setStroke(lookupSectionOutlineStroke(key));
        g2.setPaint(lookupSectionOutlinePaint(key));
        g2.draw(topArc);

        addSectionEntity(
                info, dataset, key, sectionIndex, topArc);
    }
}

private void addSectionEntity(PlotRenderingInfo info,
                              PieDataset dataset,
                              Comparable key,
                              int sectionIndex,
                              Shape sectionArea) {
    if (info == null || info.getOwner() == null) {
        return;
    }

    EntityCollection entities =
            info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    PieToolTipGenerator toolTipGenerator =
            getToolTipGenerator();
    String toolTip = toolTipGenerator == null
            ? null
            : toolTipGenerator.generateToolTip(dataset, key);

    String url = getURLGenerator() == null
            ? null
            : getURLGenerator().generateURL(
                    dataset, key, getPieIndex());

    entities.add(new PieSectionEntity(
            sectionArea,
            dataset,
            getPieIndex(),
            sectionIndex,
            key,
            toolTip,
            url
    ));
}

private void drawPieLabels(Graphics2D g2, List keys,
                           double totalValue,
                           Rectangle2D adjustedPlotArea,
                           Rectangle2D linkArea,
                           PiePlotState state) {
    if (getSimpleLabels()) {
        drawSimpleLabels(
                g2, keys, totalValue,
                adjustedPlotArea, linkArea, state);
    } else {
        drawLabels(
                g2, keys, totalValue,
                adjustedPlotArea, linkArea, state);
    }
}

private static final class PieGeometry {
    private final Rectangle2D linkArea;
    private final Rectangle2D initialLinkArea;
    private final Rectangle2D explodeArea;
    private final Rectangle2D pieArea;

    private PieGeometry(Rectangle2D linkArea,
                        Rectangle2D initialLinkArea,
                        Rectangle2D explodeArea,
                        Rectangle2D pieArea) {
        this.linkArea = linkArea;
        this.initialLinkArea = initialLinkArea;
        this.explodeArea = explodeArea;
        this.pieArea = pieArea;
    }
}

private static final class PieFaces {
    private final Area front;
    private final Area back;

    private PieFaces(Area front, Area back) {
        this.front = front;
        this.back = back;
    }
}