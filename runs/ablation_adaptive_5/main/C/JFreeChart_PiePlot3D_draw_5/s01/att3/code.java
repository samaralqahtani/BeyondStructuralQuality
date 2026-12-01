public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    getInsets().trim(plotArea);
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
        drawInteriorDebugArea(g2, plotArea);

        Pie3DGeometry geometry = createGeometry(plotArea);
        PiePlotState state = initialise(g2, plotArea, this, null, info);
        configureState(state, geometry);
        drawLinkDebugArea(g2, geometry.initialLinkArea);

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
        List arcs = createSectionArcs(
                dataset, sectionKeys, geometry, totalValue);

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        drawSections(g2, dataset, sectionKeys, arcs, geometry, info);
        drawSectionLabels(
                g2, sectionKeys, totalValue, originalPlotArea,
                geometry, state);
    }
    finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
        drawOutline(g2, originalPlotArea);
    }
}

private void drawInteriorDebugArea(Graphics2D g2,
                                   Rectangle2D plotArea) {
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

private Pie3DGeometry createGeometry(Rectangle2D plotArea) {
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }

    double horizontalGap = plotArea.getWidth()
            * (getInteriorGap() + labelPercent) * 2.0;
    double verticalGap = plotArea.getHeight()
            * getInteriorGap() * 2.0;

    double linkX = plotArea.getX() + horizontalGap / 2.0;
    double linkY = plotArea.getY() + verticalGap / 2.0;
    double linkWidth = plotArea.getWidth() - horizontalGap;
    double linkHeight = plotArea.getHeight() - verticalGap;

    if (isCircular()) {
        double size = Math.min(linkWidth, linkHeight);
        linkX += (linkWidth - size) / 2.0;
        linkY += (linkHeight - size) / 2.0;
        linkWidth = size;
        linkHeight = size;
    }

    Rectangle2D initialLinkArea = new Rectangle2D.Double(
            linkX, linkY, linkWidth,
            linkHeight * (1.0 - this.depthFactor));

    double horizontalMargin = linkWidth * getLabelLinkMargin();
    double verticalMargin = linkHeight * getLabelLinkMargin();

    Rectangle2D explodeArea = new Rectangle2D.Double(
            linkX + horizontalMargin / 2.0,
            linkY + verticalMargin / 2.0,
            linkWidth - horizontalMargin,
            linkHeight - verticalMargin);

    double maximumExplode = getMaximumExplodePercent();
    double explodeRatio = maximumExplode / (1.0 + maximumExplode);
    double horizontalInset = explodeArea.getWidth() * explodeRatio;
    double verticalInset = explodeArea.getHeight() * explodeRatio;

    Rectangle2D pieArea = new Rectangle2D.Double(
            explodeArea.getX() + horizontalInset / 2.0,
            explodeArea.getY() + verticalInset / 2.0,
            explodeArea.getWidth() - horizontalInset,
            explodeArea.getHeight() - verticalInset);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);

    Rectangle2D linkArea = new Rectangle2D.Double(
            linkX, linkY, linkWidth, linkHeight - depth);

    return new Pie3DGeometry(
            initialLinkArea, explodeArea, pieArea, linkArea, depth);
}

private void configureState(PiePlotState state,
                            Pie3DGeometry geometry) {
    Rectangle2D pieArea = geometry.pieArea;

    state.setLinkArea(geometry.initialLinkArea);
    state.setExplodedPieArea(geometry.explodeArea);
    state.setLinkArea(geometry.linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - geometry.depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius(
            (pieArea.getHeight() - geometry.depth) / 2.0);
}

private void drawLinkDebugArea(Graphics2D g2,
                               Rectangle2D linkArea) {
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
    String message = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);

    FontMetrics metrics = g2.getFontMetrics(font);
    int x = (int) (plotArea.getX()
            + (plotArea.getWidth() - metrics.stringWidth(message)) / 2.0);
    int y = (int) (plotArea.getY() + plotArea.getHeight() / 2.0);

    g2.drawString(message, x, y);
}

private List createSectionArcs(PieDataset dataset,
                               List sectionKeys,
                               Pie3DGeometry geometry,
                               double totalValue) {
    List arcs = new ArrayList();
    double runningTotal = 0.0;
    double direction = getDirection().getFactor();
    double plotStartAngle = getStartAngle();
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
        double startAngle = plotStartAngle
                + direction * runningTotal * 360.0 / totalValue;
        double endAngle = plotStartAngle
                + direction * (runningTotal + value) * 360.0 / totalValue;
        double extent = endAngle - startAngle;

        if (Math.abs(extent) > getMinimumArcAngleToDraw()) {
            arcs.add(new Arc2D.Double(
                    pieArea.getX(),
                    pieArea.getY() + geometry.depth,
                    pieArea.getWidth(),
                    pieArea.getHeight() - geometry.depth,
                    startAngle,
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

private void drawSections(Graphics2D g2,
                          PieDataset dataset,
                          List sectionKeys,
                          List arcs,
                          Pie3DGeometry geometry,
                          PlotRenderingInfo info) {
    Area[] sideAreas = createSideAreas(geometry);
    Area front = sideAreas[0];
    Area back = sideAreas[1];

    drawBottomSections(g2, arcs, geometry);

    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);

    drawSectionSides(
            g2, arcs, geometry.pieArea, front, back, false, true);
    drawSectionSides(
            g2, arcs, geometry.pieArea, front, back, true, false);

    drawTopSections(
            g2, dataset, sectionKeys, arcs, geometry, info);
}

private Area[] createSideAreas(Pie3DGeometry geometry) {
    Rectangle2D pieArea = geometry.pieArea;
    double faceHeight = pieArea.getHeight() - geometry.depth;

    Ellipse2D top = new Ellipse2D.Double(
            pieArea.getX(),
            pieArea.getY(),
            pieArea.getWidth(),
            faceHeight);

    Ellipse2D bottom = new Ellipse2D.Double(
            pieArea.getX(),
            pieArea.getY() + geometry.depth,
            pieArea.getWidth(),
            faceHeight);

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

    Area body = new Area(topAndLower);
    body.intersect(bottomAndUpper);

    Area front = new Area(body);
    front.subtract(new Area(top));

    Area back = new Area(body);
    back.subtract(new Area(bottom));

    return new Area[] {front, back};
}

private void drawBottomSections(Graphics2D g2,
                                List arcs,
                                Pie3DGeometry geometry) {
    int sectionCount = arcs.size();

    for (int sectionIndex = 0;
         sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D arc = (Arc2D) arcs.get(sectionIndex);
        if (arc == null) {
            continue;
        }

        Comparable key = getSectionKey(sectionIndex);
        Paint sectionPaint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        fillAndOutline(
                g2, arc, sectionPaint, outlinePaint, outlineStroke);
        drawSectionHeight(
                g2, arc, geometry.depth, outlinePaint, outlineStroke);
    }
}

private void drawSectionHeight(Graphics2D g2,
                               Arc2D arc,
                               int depth,
                               Paint outlinePaint,
                               Stroke outlineStroke) {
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

    Polygon side = new Polygon(xPoints, yPoints, 4);

    g2.setPaint(Color.lightGray);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(side);
}

private void drawSectionSides(Graphics2D g2,
                              List arcs,
                              Rectangle2D pieArea,
                              Area front,
                              Area back,
                              boolean drawFront,
                              boolean drawBack) {
    int sectionIndex = 0;
    Iterator iterator = arcs.iterator();

    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();

        if (segment != null) {
            Comparable key = getSectionKey(sectionIndex);
            drawSide(
                    g2,
                    pieArea,
                    segment,
                    front,
                    back,
                    lookupSectionPaint(key),
                    lookupSectionOutlinePaint(key),
                    lookupSectionOutlineStroke(key),
                    drawFront,
                    drawBack);
        }

        sectionIndex++;
    }
}

private void drawTopSections(Graphics2D g2,
                             PieDataset dataset,
                             List sectionKeys,
                             List arcs,
                             Pie3DGeometry geometry,
                             PlotRenderingInfo info) {
    Rectangle2D pieArea = geometry.pieArea;
    int sectionCount = arcs.size();

    for (int sectionIndex = 0;
         sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D lowerArc = (Arc2D) arcs.get(sectionIndex);
        if (lowerArc == null) {
            continue;
        }

        Arc2D upperArc = new Arc2D.Double(
                pieArea.getX(),
                pieArea.getY(),
                pieArea.getWidth(),
                pieArea.getHeight() - geometry.depth,
                lowerArc.getAngleStart(),
                lowerArc.getAngleExtent(),
                Arc2D.PIE);

        Comparable key = (Comparable) sectionKeys.get(sectionIndex);

        fillAndOutline(
                g2,
                upperArc,
                lookupSectionPaint(key, true),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key));

        addSectionEntity(
                info, upperArc, dataset, key, sectionIndex);
    }
}

private void fillAndOutline(Graphics2D g2,
                            Shape shape,
                            Paint fillPaint,
                            Paint outlinePaint,
                            Stroke outlineStroke) {
    g2.setPaint(fillPaint);
    g2.fill(shape);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(shape);
}

private void addSectionEntity(PlotRenderingInfo info,
                              Shape section,
                              PieDataset dataset,
                              Comparable key,
                              int sectionIndex) {
    if (info == null || info.getOwner() == null) {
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
            section,
            dataset,
            getPieIndex(),
            sectionIndex,
            key,
            toolTip,
            url);

    entities.add(entity);
}

private void drawSectionLabels(Graphics2D g2,
                               List keys,
                               double totalValue,
                               Rectangle2D originalPlotArea,
                               Pie3DGeometry geometry,
                               PiePlotState state) {
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(),
            originalPlotArea.getY(),
            originalPlotArea.getWidth(),
            originalPlotArea.getHeight() - geometry.depth);

    if (getSimpleLabels()) {
        drawSimpleLabels(
                g2,
                keys,
                totalValue,
                adjustedPlotArea,
                geometry.linkArea,
                state);
    }
    else {
        drawLabels(
                g2,
                keys,
                totalValue,
                adjustedPlotArea,
                geometry.linkArea,
                state);
    }
}

private static class Pie3DGeometry {

    private Rectangle2D initialLinkArea;
    private Rectangle2D explodeArea;
    private Rectangle2D pieArea;
    private Rectangle2D linkArea;
    private int depth;

    Pie3DGeometry(Rectangle2D initialLinkArea,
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