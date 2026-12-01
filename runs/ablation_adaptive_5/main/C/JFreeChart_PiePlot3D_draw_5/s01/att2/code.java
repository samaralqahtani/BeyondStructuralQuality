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
        drawDebugInterior(g2, plotArea);

        Pie3DGeometry geometry = createPie3DGeometry(plotArea);
        PiePlotState state = initialise(g2, plotArea, this, null, info);
        configurePie3DState(state, geometry);
        drawDebugLinkArea(g2, geometry.debugLinkArea);

        PieDataset dataset = getDataset();
        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(g2, plotArea);
            return;
        }

        List sectionKeys = dataset.getKeys();
        if (sectionKeys.size() > plotArea.getWidth()) {
            drawTooManyElements(g2, plotArea);
            return;
        }
        if (sectionKeys.size() == 0 || geometry.depth < 0) {
            return;
        }

        double totalValue
                = DatasetUtilities.calculatePieDatasetTotal(dataset);
        List arcs = createPie3DArcs(
                dataset, sectionKeys, geometry, totalValue);

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        drawPie3DSections(
                g2, dataset, sectionKeys, arcs, geometry, info);
        drawPie3DLabels(
                g2, sectionKeys, totalValue, originalPlotArea,
                geometry, state);
    }
    finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
        drawOutline(g2, originalPlotArea);
    }
}

private void drawDebugInterior(Graphics2D g2, Rectangle2D plotArea) {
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

private Pie3DGeometry createPie3DGeometry(Rectangle2D plotArea) {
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
        double radius = Math.min(linkWidth, linkHeight) / 2.0;
        linkX += linkWidth / 2.0 - radius;
        linkY += linkHeight / 2.0 - radius;
        linkWidth = radius * 2.0;
        linkHeight = radius * 2.0;
    }

    Rectangle2D debugLinkArea = new Rectangle2D.Double(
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
            debugLinkArea, explodeArea, pieArea, linkArea, depth);
}

private void configurePie3DState(PiePlotState state,
                                 Pie3DGeometry geometry) {
    Rectangle2D pieArea = geometry.pieArea;

    state.setLinkArea(geometry.debugLinkArea);
    state.setExplodedPieArea(geometry.explodeArea);
    state.setLinkArea(geometry.linkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - geometry.depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius(
            (pieArea.getHeight() - geometry.depth) / 2.0);
}

private void drawDebugLinkArea(Graphics2D g2, Rectangle2D linkArea) {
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

private void drawTooManyElements(Graphics2D g2,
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

private List createPie3DArcs(PieDataset dataset, List sectionKeys,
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

private void drawPie3DSections(Graphics2D g2, PieDataset dataset,
                               List sectionKeys, List arcs,
                               Pie3DGeometry geometry,
                               PlotRenderingInfo info) {
    Area[] sideAreas = createPie3DSideAreas(geometry);
    Area front = sideAreas[0];
    Area back = sideAreas[1];

    drawPie3DBottomSections(g2, arcs, geometry);

    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);

    drawPie3DSides(
            g2, arcs, geometry.pieArea, front, back, false, true);
    drawPie3DSides(
            g2, arcs, geometry.pieArea, front, back, true, false);

    drawPie3DTopSections(
            g2, dataset, sectionKeys, arcs, geometry, info);
}

private Area[] createPie3DSideAreas(Pie3DGeometry geometry) {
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

private void drawPie3DBottomSections(Graphics2D g2, List arcs,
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
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        fillAndOutlinePie3DShape(
                g2, arc, paint, outlinePaint, outlineStroke);
        drawPie3DSectionHeight(
                g2, arc, geometry.depth, outlinePaint, outlineStroke);
    }
}

private void drawPie3DSectionHeight(Graphics2D g2, Arc2D arc,
                                    int depth, Paint outlinePaint,
                                    Stroke outlineStroke) {
    Point2D startPoint = arc.getStartPoint();

    int centerX = (int) arc.getCenterX();
    int centerY = (int) arc.getCenterY();
    int startX = (int) startPoint.getX();
    int startY = (int) startPoint.getY();

    int[] xPoints = {
        centerX, centerX, startX, startX
    };
    int[] yPoints = {
        centerY, centerY - depth, startY - depth, startY
    };

    Polygon side = new Polygon(xPoints, yPoints, 4);

    g2.setPaint(Color.lightGray);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(side);
}

private void drawPie3DSides(Graphics2D g2, List arcs,
                            Rectangle2D pieArea, Area front, Area back,
                            boolean drawFront, boolean drawBack) {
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

private void drawPie3DTopSections(Graphics2D g2, PieDataset dataset,
                                  List sectionKeys, List arcs,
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

        fillAndOutlinePie3DShape(
                g2,
                upperArc,
                lookupSectionPaint(key, true),
                lookupSectionOutlinePaint(key),
                lookupSectionOutlineStroke(key));

        addPie3DEntity(
                info, upperArc, dataset, key, sectionIndex);
    }
}

private void fillAndOutlinePie3DShape(Graphics2D g2, Shape shape,
                                      Paint paint, Paint outlinePaint,
                                      Stroke outlineStroke) {
    g2.setPaint(paint);
    g2.fill(shape);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(shape);
}

private void addPie3DEntity(PlotRenderingInfo info, Shape section,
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

private void drawPie3DLabels(Graphics2D g2, List keys,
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

    private Rectangle2D debugLinkArea;
    private Rectangle2D explodeArea;
    private Rectangle2D pieArea;
    private Rectangle2D linkArea;
    private int depth;

    Pie3DGeometry(Rectangle2D debugLinkArea,
                  Rectangle2D explodeArea,
                  Rectangle2D pieArea,
                  Rectangle2D linkArea,
                  int depth) {
        this.debugLinkArea = debugLinkArea;
        this.explodeArea = explodeArea;
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.depth = depth;
    }
}