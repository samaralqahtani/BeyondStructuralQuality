public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {

    Rectangle2D originalPlotArea = preparePlotArea(g2, plotArea, info);
    if (originalPlotArea == null) return;

    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    PiePlotState state = initialise(g2, plotArea, this, null, info);
    Rectangle2D linkArea = calculateLinkArea(plotArea, state);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);

    state.setPieArea(pieArea);
    configurePieState(state, pieArea);

    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    List<Arc2D.Double> arcList = calculateArcs(dataset, pieArea, state);
    if (arcList.isEmpty()) return;

    Area[] pieAreas = calculatePieAreas(pieArea, state);
    drawPieSides(g2, arcList, pieArea, pieAreas, false);
    drawPieSides(g2, arcList, pieArea, pieAreas, true);

    g2.setClip(savedClip);
    drawPieSections(g2, arcList, pieArea, dataset, info, state);

    drawLabels(g2, dataset, originalPlotArea, linkArea, state);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    drawOutline(g2, originalPlotArea);
}

private Rectangle2D preparePlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }

    drawBackground(g2, plotArea);
    return (Rectangle2D) plotArea.clone();
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea, PiePlotState state) {
    double gapHorizontal = plotArea.getWidth() * (getInteriorGap() + getLabelGap() + getMaximumLabelWidth()) * 2.0;
    double gapVertical = plotArea.getHeight() * getInteriorGap() * 2.0;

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

    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH * (1 - this.depthFactor));
    state.setLinkArea(linkArea);
    return linkArea;
}

private Rectangle2D calculateExplodeArea(Rectangle2D linkArea) {
    double hh = linkArea.getWidth() * getLabelLinkMargin();
    double vv = linkArea.getHeight() * getLabelLinkMargin();
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0, linkArea.getY() + vv / 2.0,
            linkArea.getWidth() - hh, linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private void configurePieState(PiePlotState state, Rectangle2D pieArea) {
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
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

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2),
            (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private List<Arc2D.Double> calculateArcs(PieDataset dataset, Rectangle2D pieArea, PiePlotState state) {
    List<Arc2D.Double> arcList = new ArrayList<>();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;

    for (Object key : dataset.getKeys()) {
        Number value = dataset.getValue((Comparable) key);
        if (value == null || value.doubleValue() <= 0) {
            arcList.add(null);
            continue;
        }

        double startAngle = getStartAngle();
        double direction = getDirection().getFactor();
        double angle1 = startAngle + (direction * (runningTotal * 360)) / totalValue;
        double angle2 = startAngle + (direction * (runningTotal + value.doubleValue()) * 360) / totalValue;

        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcList.add(new Arc2D.Double(pieArea.getX(), pieArea.getY() + state.getDepth(),
                    pieArea.getWidth(), pieArea.getHeight() - state.getDepth(),
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value.doubleValue();
    }
    return arcList;
}

private Area[] calculatePieAreas(Rectangle2D pieArea, PiePlotState state) {
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth, pieArea.getWidth(), pieArea.getHeight() - depth);

    Area front = new Area(top);
    front.subtract(new Area(bottom));

    Area back = new Area(bottom);
    back.subtract(new Area(top));

    return new Area[]{front, back};
}

private void drawPieSides(Graphics2D g2, List<Arc2D.Double> arcList, Rectangle2D pieArea, Area[] pieAreas, boolean front) {
    int categoryIndex = 0;
    for (Arc2D.Double arc : arcList) {
        if (arc == null) {
            categoryIndex++;
            continue;
        }

        Comparable key = getSectionKey(categoryIndex);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        drawSide(g2, pieArea, arc, pieAreas[0], pieAreas[1], paint, outlinePaint, outlineStroke, front, !front);
        categoryIndex++;
    }
}

private void drawPieSections(Graphics2D g2, List<Arc2D.Double> arcList, Rectangle2D pieArea, PieDataset dataset, PlotRenderingInfo info, PiePlotState state) {
    int categoryIndex = 0;
    for (Arc2D.Double arc : arcList) {
        if (arc == null) {
            categoryIndex++;
            continue;
        }

        Comparable key = getSectionKey(categoryIndex);
        Paint paint = lookupSectionPaint(key, true);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);

        Arc2D upperArc = new Arc2D.Double(pieArea.getX(), pieArea.getY(), pieArea.getWidth(),
                pieArea.getHeight() - state.getDepth(), arc.getAngleStart(), arc.getAngleExtent(), Arc2D.PIE);

        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);

        addToolTipAndEntity(info, dataset, key, upperArc, categoryIndex);
        categoryIndex++;
    }
}

private void addToolTipAndEntity(PlotRenderingInfo info, PieDataset dataset, Comparable key, Arc2D upperArc, int categoryIndex) {
    if (info == null) return;

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) return;

    String tip = null;
    PieToolTipGenerator tipster = getToolTipGenerator();
    if (tipster != null) {
        tip = tipster.generateToolTip(dataset, key);
    }

    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(dataset, key, getPieIndex());
    }

    PieSectionEntity entity = new PieSectionEntity(upperArc, dataset, getPieIndex(), categoryIndex, key, tip, url);
    entities.add(entity);
}