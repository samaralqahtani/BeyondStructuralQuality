public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    double gapHorizontal, gapVertical;
    Rectangle2D linkArea = calculateLinkArea(plotArea, originalPlotArea);
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);
    int depth = calculateDepth(pieArea);

    state.setLinkArea(linkArea);
    state.setExplodedPieArea(explodeArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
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

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    List<Arc2D.Double> arcList = calculateArcs(sectionKeys, dataset, pieArea, depth, totalValue);

    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    Area pie = createPieShape(pieArea, depth);
    Area front = createFrontArea(pie, pieArea, depth);
    Area back = createBackArea(pie, pieArea, depth);

    drawBottomCircle(g2, pieArea, depth);
    drawPieSections(g2, arcList, front, back, pieArea, depth);
    drawFrontAndBackSides(g2, arcList, front, back, pieArea);

    g2.setClip(savedClip);
    drawTopSectionsAndTooltips(g2, arcList, sectionKeys, dataset, pieArea, depth, info);

    drawLabels(g2, sectionKeys, totalValue, originalPlotArea, linkArea, state);
    g2.setComposite(originalComposite);
    drawOutline(g2, originalPlotArea);
}

private Rectangle2D preparePlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
    drawBackground(g2, plotArea);
    return originalPlotArea;
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, Rectangle2D originalPlotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;

    if (isCircular()) {
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }

    return new Rectangle2D.Double(linkX, linkY, linkW, linkH * (1 - this.depthFactor));
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea) {
    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0, linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0, explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private int calculateDepth(Rectangle2D pieArea) {
    return (int) (pieArea.getHeight() * this.depthFactor);
}

private void handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    drawNoDataMessage(g2, plotArea);
    g2.setClip(savedClip);
    drawOutline(g2, plotArea);
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font font = new Font("dialog", Font.BOLD, 10);
    g2.setFont(font);
    FontMetrics fm = g2.getFontMetrics(font);
    int stringWidth = fm.stringWidth(text);

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private Rectangle2D adjustForCircularPlot(Rectangle2D plotArea) {
    double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
    return new Rectangle2D.Double(plotArea.getCenterX() - min, plotArea.getCenterY() - min, 2 * min, 2 * min);
}

private List<Arc2D.Double> calculateArcs(List sectionKeys, PieDataset dataset, Rectangle2D pieArea, int depth, double totalValue) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double runningTotal = 0;

    for (Object key : sectionKeys) {
        Number dataValue = dataset.getValue((Comparable) key);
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
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }

        runningTotal += value;
    }

    return arcList;
}

private Area createPieShape(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth);

    Area pie = new Area(top);
    pie.add(new Area(new Rectangle2D.Double(top.getX(), top.getCenterY(), pieArea.getWidth(), bottom.getMaxY() - top.getCenterY())));
    pie.intersect(new Area(bottom));

    return pie;
}

private Area createFrontArea(Area pie, Rectangle2D pieArea, int depth) {
    Area front = new Area(pie);
    front.subtract(new Area(new Ellipse2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth)));
    return front;
}

private Area createBackArea(Area pie, Rectangle2D pieArea, int depth) {
    Area back = new Area(pie);
    back.subtract(new Area(new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth)));
    return back;
}

private void drawBottomCircle(Graphics2D g2, Rectangle2D pieArea, int depth) {
    Arc2D.Double arc = new Arc2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth, 0, 360, Arc2D.PIE);
    g2.setPaint(Color.gray);
    g2.fill(arc);
}

private void drawPieSections(Graphics2D g2, List<Arc2D.Double> arcList, Area front, Area back, Rectangle2D pieArea, int depth) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = getSectionKey(i);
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

private void drawSectionHeight(Graphics2D g2, Arc2D.Double arc, int depth, Paint outlinePaint, Stroke outlineStroke) {
    Point2D p1 = arc.getStartPoint();
    int[] xs = {(int) arc.getCenterX(), (int) arc.getCenterX(), (int) p1.getX(), (int) p1.getX()};
    int[] ys = {(int) arc.getCenterY(), (int) arc.getCenterY() - depth, (int) p1.getY() - depth, (int) p1.getY()};
    Polygon polygon = new Polygon(xs, ys, 4);

    g2.setPaint(Color.lightGray);
    g2.fill(polygon);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(polygon);
}

private void drawFrontAndBackSides(Graphics2D g2, List<Arc2D.Double> arcList, Area front, Area back, Rectangle2D pieArea) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Comparable key = getSectionKey(i);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        drawSide(g2, pieArea, arc, front, back, paint, outlinePaint, outlineStroke, false, true);
        drawSide(g2, pieArea, arc, front, back, paint, outlinePaint, outlineStroke, true, false);
    }
}

private void drawTopSectionsAndTooltips(Graphics2D g2, List<Arc2D.Double> arcList, List sectionKeys, PieDataset dataset, Rectangle2D pieArea, int depth, PlotRenderingInfo info) {
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = arcList.get(i);
        if (arc == null) continue;

        Arc2D.Double upperArc = new Arc2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth, arc.getAngleStart(), arc.getAngleExtent(), Arc2D.PIE);
        Comparable key = (Comparable) sectionKeys.get(i);

        Paint paint = lookupSectionPaint(key, true);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);

        if (info != null) {
            addTooltip(info, dataset, key, upperArc);
        }
    }
}

private void addTooltip(PlotRenderingInfo info, PieDataset dataset, Comparable key, Arc2D.Double upperArc) {
    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        String tip = null;
        PieToolTipGenerator tipster = getToolTipGenerator();
        if (tipster != null) {
            tip = tipster.generateToolTip(dataset, key);
        }
        String url = null;
        if (getURLGenerator() != null) {
            url = getURLGenerator().generateURL(dataset, key, getPieIndex());
        }
        PieSectionEntity entity = new PieSectionEntity(upperArc, dataset, getPieIndex(), key, tip, url);
        entities.add(entity);
    }
}