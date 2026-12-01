```java
public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    Rectangle2D adjustedPlotArea = adjustPlotArea(plotArea, info);
    Shape savedClip = saveClip(g2, plotArea);

    PiePlotState state = initialiseDrawing(g2, plotArea, info);
    PieDataset dataset = getDataset();

    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        handleTooManyElements(g2, plotArea);
        return;
    }

    if (isCircular()) {
        plotArea = adjustPlotAreaForCircular(plotArea);
    }

    List sectionKeys = dataset.getKeys();
    if (sectionKeys.size() == 0) {
        return;
    }

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    ArrayList arcList = generateArcList(dataset, totalValue, plotArea);

    Shape oldClip = g2.getClip();
    Area[] pieAreas = generatePieAreas(plotArea);

    drawBottomCircle(g2, plotArea, arcList);
    drawSides(g2, arcList, pieAreas, plotArea);

    g2.setClip(oldClip);

    drawTopSections(g2, arcList, sectionKeys, info, plotArea);
    drawLabels(g2, sectionKeys, totalValue, adjustedPlotArea, state.getLinkArea(), state);

    g2.setClip(savedClip);
    drawOutline(g2, adjustedPlotArea);
}

private Rectangle2D adjustPlotArea(Rectangle2D plotArea, PlotRenderingInfo info) {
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

private Shape saveClip(Graphics2D g2, Rectangle2D plotArea) {
    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    return savedClip;
}

private PiePlotState initialiseDrawing(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    // adjust the plot area by the interior spacing value
    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }
    double gapHorizontal = plotArea.getWidth() * (gapPercent
            + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;

    // make the link area a square if the pie chart is to be circular...
    if (isCircular()) { // is circular?
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }

    PiePlotState state = initialise(g2, plotArea, this, null, info);

    // the link area defines the dog leg points for the linking lines to
    // the labels
    Rectangle2D linkAreaXX = new Rectangle2D.Double(linkX, linkY, linkW,
            linkH * (1 - this.depthFactor));
    state.setLinkArea(linkAreaXX);

    // the explode area defines the max circle/ellipse for the exploded pie
    // sections.
    // it is defined by shrinking the linkArea by the linkMargin factor.
    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0,
            linkY + vv / 2.0, linkW - hh, linkH - vv);

    state.setExplodedPieArea(explodeArea);

    // the pie area defines the circle/ellipse for regular pie sections.
    // it is defined by shrinking the explodeArea by the explodeMargin
    // factor.
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);

    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    Rectangle2D pieArea = new Rectangle2D.Double(explodeArea.getX()
            + h1 / 2.0, explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);

    // the link area defines the dog-leg point for the linking lines to
    // the labels
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW,
            linkH - depth);
    state.setLinkArea(linkArea);

    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return state;
}

private void handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    drawNoDataMessage(g2, plotArea);
    g2.setClip(savedClip);
    drawOutline(g2, plotArea);
}

private void handleTooManyElements(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font sfont = new Font("dialog", Font.BOLD, 10);
    g2.setFont(sfont);
    FontMetrics fm = g2.getFontMetrics(sfont);
    int stringWidth = fm.stringWidth(text);

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth()
            - stringWidth) / 2), (int) (plotArea.getY()
            + (plotArea.getHeight() / 2)));
}

private Rectangle2D adjustPlotAreaForCircular(Rectangle2D plotArea) {
    double min = Math.min(plotArea.getWidth(),
            plotArea.getHeight()) / 2;
    return new Rectangle2D.Double(plotArea.getCenterX() - min,
            plotArea.getCenterY() - min, 2 * min, 2 * min);
}

private ArrayList generateArcList(PieDataset dataset, double totalValue, Rectangle2D plotArea) {
    ArrayList arcList = new ArrayList();
    double runningTotal = 0;
    int depth = (int) (plotArea.getHeight() * this.depthFactor);

    if (depth < 0) {
        return arcList;  // if depth is negative don't draw anything
    }

    // establish the coordinates of the top left corner of the drawing area
    double arcX = plotArea.getX();
    double arcY = plotArea.getY();

    // get a list of keys...
    List sectionKeys = dataset.getKeys();

    for (int i = 0; i < sectionKeys.size(); i++) {
        Comparable currentKey = (Comparable) sectionKeys.get(i);
        Number dataValue = dataset.getValue(currentKey);
        if (dataValue == null) {
            arcList.add(null);
            continue;
        }
        double value = dataValue.doubleValue();
        if (value <= 0) {
            arcList.add(null);
            continue;
        }
        double startAngle = getStartAngle();
        double direction = getDirection().getFactor();
        double angle1 = startAngle + (direction * (runningTotal * 360))
                / totalValue;
        double angle2 = startAngle + (direction * (runningTotal + value)
        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcList.add(new Arc2D.Double(arcX, arcY + depth,
                    plotArea.getWidth(), plotArea.getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        }
        else {
            arcList.add(null);
        }
        runningTotal += value;
    }

    return arcList;
}

private Area[] generatePieAreas(Rectangle2D plotArea) {
    Ellipse2D top = new Ellipse2D.Double(plotArea.getX(), plotArea.getY(),
            plotArea.getWidth(), plotArea.getHeight() - depth);

    Ellipse2D bottom = new Ellipse2D.Double(plotArea.getX(), plotArea.getY()
            + depth, plotArea.getWidth(), plotArea.getHeight() - depth);

    Rectangle2D lower = new Rectangle2D.Double(top.getX(),
            top.getCenterY(), plotArea.getWidth(), bottom.getMaxY()
            - top.getCenterY());

    Rectangle2D upper = new Rectangle2D.Double(plotArea.getX(), top.getY(),
            plotArea.getWidth(), bottom.getCenterY() - top.getY());

    Area a = new Area(top);
    a.add(new Area(lower));
    Area b = new Area(bottom);
    b.add(new Area(upper));
    Area pie = new Area(a);
    pie.intersect(b);

    Area front = new Area(pie);
    front.subtract(new Area(top));

    Area back = new Area(pie);
    back.subtract(new Area(bottom));

    return new Area[]{front, back};
}

private void drawBottomCircle(Graphics2D g2, Rectangle2D plotArea, ArrayList arcList) {
    // draw the bottom circle
    int[] xs;
    int[] ys;
    Arc2D.Double arc = new Arc2D.Double(plotArea.getX(), plotArea.getY() + depth, plotArea.getWidth(),
            plotArea.getHeight() - depth, 0, 360, Arc2D.PIE);

    int categoryCount = arcList.size();
    for (int categoryIndex = 0; categoryIndex < categoryCount;
         categoryIndex++) {
        arc = (Arc2D.Double) arcList.get(categoryIndex);
        if (arc == null) {
            continue;
        }
        Comparable key = getSectionKey(categoryIndex);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);
        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);
        g2.setPaint(paint);

        Point2D p1 = arc.getStartPoint();

        // draw the height
        xs = new int[]{(int) arc.getCenterX(), (int) arc.getCenterX(),
                (int) p1.getX(), (int) p1.getX()};
        ys = new int[]{(int) arc.getCenterY(), (int) arc.getCenterY()
                - depth, (int) p1.getY() - depth, (int) p1.getY()};
        Polygon polygon = new Polygon(xs, ys, 4);
        g2.setPaint(java.awt.Color.lightGray);
        g2.fill(polygon);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(polygon);
        g2.setPaint(paint);

    }
}

private void drawSides(Graphics2D g2, ArrayList arcList, Area[] pieAreas, Rectangle2D plotArea) {
    g2.setPaint(Color.gray);
    g2.fill(pieAreas[1]);
    g2.fill(pieAreas[0]);

    // cycle through once drawing only the sides at the back...
    int cat = 0;
    Iterator iterator = arcList.iterator();
    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(cat);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, plot