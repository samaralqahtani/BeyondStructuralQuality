public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    getInsets().trim(plotArea);
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();

    updatePlotInfo(info, plotArea);
    drawBackground(g2, plotArea);

    Shape savedClip = g2.getClip();
    Composite savedComposite = g2.getComposite();

    try {
        g2.clip(plotArea);
        drawInteriorDebugArea(g2, plotArea);

        PiePlotState state = initialise(g2, plotArea, this, null, info);
        int depth = initialisePieGeometry(g2, plotArea, state);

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
        if (sectionKeys.size() == 0 || depth < 0) {
            return;
        }

        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getForegroundAlpha()));

        double totalValue =
                DatasetUtilities.calculatePieDatasetTotal(dataset);
        Rectangle2D pieArea = state.getPieArea();
        List arcs = createSectionArcs(
                dataset, sectionKeys, pieArea, depth, totalValue);

        drawPieBody(g2, arcs, pieArea, depth);
        drawTopSections(
                g2, dataset, sectionKeys, arcs, pieArea, depth, info);
        drawPieLabels(
                g2, sectionKeys, totalValue, originalPlotArea,
                state.getLinkArea(), depth, state);
    }
    finally {
        g2.setClip(savedClip);
        g2.setComposite(savedComposite);
        drawOutline(g2, originalPlotArea);
    }
}

private void updatePlotInfo(PlotRenderingInfo info,
                            Rectangle2D plotArea) {
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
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

private int initialisePieGeometry(Graphics2D g2,
                                  Rectangle2D plotArea,
                                  PiePlotState state) {
    double gapPercent = getInteriorGap();
    double labelPercent = getLabelPercent();

    double horizontalGap = plotArea.getWidth()
            * (gapPercent + labelPercent) * 2.0;
    double verticalGap = plotArea.getHeight() * gapPercent * 2.0;

    Rectangle2D linkBounds = createLinkBounds(
            plotArea, horizontalGap, verticalGap);

    Rectangle2D debugLinkArea = new Rectangle2D.Double(
            linkBounds.getX(),
            linkBounds.getY(),
            linkBounds.getWidth(),
            linkBounds.getHeight() * (1.0 - this.depthFactor));
    state.setLinkArea(debugLinkArea);
    drawLinkAreaDebug(g2, debugLinkArea);

    Rectangle2D explodeArea = createExplodeArea(linkBounds);
    state.setExplodedPieArea(explodeArea);

    Rectangle2D pieArea = createPieArea(explodeArea);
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

    return depth;
}

private double getLabelPercent() {
    if (getLabelGenerator() == null) {
        return 0.0;
    }
    return getLabelGap() + getMaximumLabelWidth();
}

private Rectangle2D createLinkBounds(Rectangle2D plotArea,
                                     double horizontalGap,
                                     double verticalGap) {
    double x = plotArea.getX() + horizontalGap / 2.0;
    double y = plotArea.getY() + verticalGap / 2.0;
    double width = plotArea.getWidth() - horizontalGap;
    double height = plotArea.getHeight() - verticalGap;

    if (isCircular()) {
        double radius = Math.min(width, height) / 2.0;
        x = x + width / 2.0 - radius;
        y = y + height / 2.0 - radius;
        width = radius * 2.0;
        height = radius * 2.0;
    }

    return new Rectangle2D.Double(x, y, width, height);
}

private Rectangle2D createExplodeArea(Rectangle2D linkBounds) {
    double horizontalMargin =
            linkBounds.getWidth() * getLabelLinkMargin();
    double verticalMargin =
            linkBounds.getHeight() * getLabelLinkMargin();

    return new Rectangle2D.Double(
            linkBounds.getX() + horizontalMargin / 2.0,
            linkBounds.getY() + verticalMargin / 2.0,
            linkBounds.getWidth() - horizontalMargin,
            linkBounds.getHeight() - verticalMargin);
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

private void drawLinkAreaDebug(Graphics2D g2,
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
    String text = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);

    FontMetrics metrics = g2.getFontMetrics(font);
    int x = (int) (plotArea.getX()
            + (plotArea.getWidth() - metrics.stringWidth(text)) / 2.0);
    int y = (int) (plotArea.getY() + plotArea.getHeight() / 2.0);

    g2.drawString(text, x, y);
}

private List createSectionArcs(PieDataset dataset,
                               List sectionKeys,
                               Rectangle2D pieArea,
                               int depth,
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

        arcs.add(createSectionArc(
                pieArea, depth, angle1, angle2));
        runningTotal += value;
    }

    return arcs;
}

private Arc2D createSectionArc(Rectangle2D pieArea,
                               int depth,
                               double angle1,
                               double angle2) {
    if (Math.abs(angle2 - angle1) <= getMinimumArcAngleToDraw()) {
        return null;
    }

    return new Arc2D.Double(
            pieArea.getX(),
            pieArea.getY() + depth,
            pieArea.getWidth(),
            pieArea.getHeight() - depth,
            angle1,
            angle2 - angle1,
            Arc2D.PIE);
}

private void drawPieBody(Graphics2D g2,
                         List arcs,
                         Rectangle2D pieArea,
                         int depth) {
    Ellipse2D top = new Ellipse2D.Double(
            pieArea.getX(),
            pieArea.getY(),
            pieArea.getWidth(),
            pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(
            pieArea.getX(),
            pieArea.getY() + depth,
            pieArea.getWidth(),
            pieArea.getHeight() - depth);

    Area pie = createPieBodyArea(pieArea, top, bottom);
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

        drawSectionSides(
                g2, arcs, pieArea, front, back, false, true);
        drawSectionSides(
                g2, arcs, pieArea, front, back, true, false);
    }
    finally {
        g2.setClip(savedClip);
    }
}

private Area createPieBodyArea(Rectangle2D pieArea,
                               Ellipse2D top,
                               Ellipse2D bottom) {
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

    topAndLower.intersect(bottomAndUpper);
    return topAndLower;
}

private void drawBottomSections(Graphics2D g2,
                                List arcs,
                                int depth) {
    int sectionCount = arcs.size();

    for (int sectionIndex = 0;
         sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D arc = (Arc2D) arcs.get(sectionIndex);
        if (arc != null) {
            drawBottomSection(g2, arc, sectionIndex, depth);
        }
    }
}

private void drawBottomSection(Graphics2D g2,
                               Arc2D arc,
                               int sectionIndex,
                               int depth) {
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

    int[] xPoints = {
        centerX, centerX, startX, startX
    };
    int[] yPoints = {
        centerY, centerY - depth, startY - depth, startY
    };

    Polygon polygon = new Polygon(xPoints, yPoints, 4);
    g2.setPaint(Color.lightGray);
    g2.fill(polygon);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(polygon);
}

private void drawSectionSides(Graphics2D g2,
                              List arcs,
                              Rectangle2D pieArea,
                              Area front,
                              Area back,
                              boolean drawFront,
                              boolean drawBack) {
    int sectionCount = arcs.size();

    for (int sectionIndex = 0;
         sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D segment = (Arc2D) arcs.get(sectionIndex);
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
    }
}

private void drawTopSections(Graphics2D g2,
                             PieDataset dataset,
                             List sectionKeys,
                             List arcs,
                             Rectangle2D pieArea,
                             int depth,
                             PlotRenderingInfo info) {
    int sectionCount = arcs.size();

    for (int sectionIndex = 0;
         sectionIndex < sectionCount;
         sectionIndex++) {
        Arc2D lowerArc = (Arc2D) arcs.get(sectionIndex);
        if (lowerArc != null) {
            drawTopSection(
                    g2,
                    dataset,
                    sectionKeys,
                    lowerArc,
                    pieArea,
                    depth,
                    sectionIndex,
                    info);
        }
    }
}

private void drawTopSection(Graphics2D g2,
                            PieDataset dataset,
                            List sectionKeys,
                            Arc2D lowerArc,
                            Rectangle2D pieArea,
                            int depth,
                            int sectionIndex,
                            PlotRenderingInfo info) {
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
            info, dataset, key, sectionIndex, upperArc);
}

private void addSectionEntity(PlotRenderingInfo info,
                              PieDataset dataset,
                              Comparable key,
                              int sectionIndex,
                              Shape sectionArea) {
    if (info == null) {
        return;
    }

    EntityCollection entities =
            info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    String toolTip = createToolTip(dataset, key);
    String url = createSectionURL(dataset, key);

    PieSectionEntity entity = new PieSectionEntity(
            sectionArea,
            dataset,
            getPieIndex(),
            sectionIndex,
            key,
            toolTip,
            url);
    entities.add(entity);
}

private String createToolTip(PieDataset dataset,
                             Comparable key) {
    PieToolTipGenerator generator = getToolTipGenerator();
    if (generator == null) {
        return null;
    }
    return generator.generateToolTip(dataset, key);
}

private String createSectionURL(PieDataset dataset,
                                Comparable key) {
    if (getURLGenerator() == null) {
        return null;
    }
    return getURLGenerator().generateURL(
            dataset, key, getPieIndex());
}

private void drawPieLabels(Graphics2D g2,
                           List keys,
                           double totalValue,
                           Rectangle2D originalPlotArea,
                           Rectangle2D linkArea,
                           int depth,
                           PiePlotState state) {
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(),
            originalPlotArea.getY(),
            originalPlotArea.getWidth(),
            originalPlotArea.getHeight() - depth);

    if (getSimpleLabels()) {
        drawSimpleLabels(
                g2,
                keys,
                totalValue,
                adjustedPlotArea,
                linkArea,
                state);
    }
    else {
        drawLabels(
                g2,
                keys,
                totalValue,
                adjustedPlotArea,
                linkArea,
                state);
    }
}