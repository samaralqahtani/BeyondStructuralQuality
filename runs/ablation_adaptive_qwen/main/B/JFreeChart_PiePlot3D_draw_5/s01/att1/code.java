public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Adjust for insets and setup initial state
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }

    drawBackground(g2, plotArea);

    Shape savedClip = g2.getClip();
    g2.clip(plotArea);

    // Calculate dimensions and areas
    Rectangle2D linkAreaXX = calculateLinkArea(plotArea);
    Rectangle2D explodeArea = calculateExplodeArea(linkAreaXX);
    Rectangle2D pieArea = calculatePieArea(explodeArea);
    int depth = calculateDepth(pieArea);
    
    PiePlotState state = initialisePlotState(g2, plotArea, info, linkAreaXX, explodeArea, pieArea, depth);

    // Validate dataset and handle edge cases
    if (!validateAndHandleDataset(g2, plotArea, state)) {
        cleanupDrawing(g2, savedClip, originalPlotArea);
        return;
    }

    // Prepare arc calculations
    PieDataset dataset = getDataset();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    ArrayList arcList = createArcList(dataset, pieArea, depth, totalValue);

    // Draw 3D pie components
    draw3DPieComponents(g2, pieArea, arcList, depth, state);

    // Draw top sections and labels
    drawTopSectionsAndLabels(g2, pieArea, arcList, dataset, totalValue, 
                           originalPlotArea, depth, state);

    cleanupDrawing(g2, savedClip, originalPlotArea);
}

private Rectangle2D calculateLinkArea(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }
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
    return new Rectangle2D.Double(linkArea.getX() + hh / 2.0,
            linkArea.getY() + vv / 2.0, 
            linkArea.getWidth() - hh, 
            linkArea.getHeight() - vv);
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea) {
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0,
            explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, 
            explodeArea.getHeight() - v1);
}

private int calculateDepth(Rectangle2D pieArea) {
    return (int) (pieArea.getHeight() * this.depthFactor);
}

private PiePlotState initialisePlotState(Graphics2D g2, Rectangle2D plotArea,
                                       PlotRenderingInfo info, 
                                       Rectangle2D linkAreaXX,
                                       Rectangle2D explodeArea,
                                       Rectangle2D pieArea, 
                                       int depth) {
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    state.setLinkArea(linkAreaXX);
    state.setExplodedPieArea(explodeArea);
    
    Rectangle2D linkArea = new Rectangle2D.Double(
        linkAreaXX.getX(), linkAreaXX.getY(), 
        linkAreaXX.getWidth(), linkAreaXX.getHeight() + depth);
    state.setLinkArea(linkArea);
    
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
    
    return state;
}

private boolean validateAndHandleDataset(Graphics2D g2, Rectangle2D plotArea, 
                                       PiePlotState state) {
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        drawNoDataMessage(g2, plotArea);
        return false;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return false;
    }
    
    return true;
}

private void drawTooManyElementsMessage(Graphics2D g2, Rectangle2D plotArea) {
    String text = "Too many elements";
    Font sfont = new Font("dialog", Font.BOLD, 10);
    g2.setFont(sfont);
    FontMetrics fm = g2.getFontMetrics(sfont);
    int stringWidth = fm.stringWidth(text);
    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), 
                  (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
}

private ArrayList createArcList(PieDataset dataset, Rectangle2D pieArea, 
                               int depth, double totalValue) {
    List sectionKeys = dataset.getKeys();
    ArrayList arcList = new ArrayList();
    double runningTotal = 0;
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();

    Iterator iterator = sectionKeys.iterator();
    while (iterator.hasNext()) {
        Comparable currentKey = (Comparable) iterator.next();
        Number dataValue = dataset.getValue(currentKey);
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
            arcList.add(new Arc2D.Double(arcX, arcY + depth,
                    pieArea.getWidth(), pieArea.getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }
    
    return arcList;
}

private void draw3DPieComponents(Graphics2D g2, Rectangle2D pieArea, 
                                ArrayList arcList, int depth,
                                PiePlotState state) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    Shape oldClip = g2.getClip();
    drawBottomCircle(g2, pieArea, arcList, depth);
    
    Area[] areas = create3DAreas(pieArea, depth);
    g2.setPaint(Color.gray);
    g2.fill(areas[1]); // back
    g2.fill(areas[0]); // front

    drawSides(g2, pieArea, arcList, areas, false, true);  // back sides
    drawSides(g2, pieArea, arcList, areas, true, false); // front sides
    
    g2.setClip(oldClip);
    g2.setComposite(originalComposite);
}

private Area[] create3DAreas(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth,
            pieArea.getWidth(), pieArea.getHeight() - depth);

    Rectangle2D lower = new Rectangle2D.Double(top.getX(), top.getCenterY(),
            pieArea.getWidth(), bottom.getMaxY() - top.getCenterY());
    Rectangle2D upper = new Rectangle2D.Double(pieArea.getX(), top.getY(),
            pieArea.getWidth(), bottom.getCenterY() - top.getY());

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

private void drawBottomCircle(Graphics2D g2, Rectangle2D pieArea, 
                             ArrayList arcList, int depth) {
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(i);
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
        g2.setPaint(paint);

        Point2D p1 = arc.getStartPoint();
        int[] xs = new int[]{(int) arc.getCenterX(), (int) arc.getCenterX(),
                (int) p1.getX(), (int) p1.getX()};
        int[] ys = new int[]{(int) arc.getCenterY(), (int) arc.getCenterY() - depth,
                (int) p1.getY() - depth, (int) p1.getY()};
                
        Polygon polygon = new Polygon(xs, ys, 4);
        g2.setPaint(java.awt.Color.lightGray);
        g2.fill(polygon);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(polygon);
        g2.setPaint(paint);
    }
}

private void drawSides(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList,
                      Area[] areas, boolean front, boolean back) {
    int cat = 0;
    Iterator iterator = arcList.iterator();
    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(cat);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, pieArea, segment, areas[0], areas[1], paint,
                    outlinePaint, outlineStroke, front, back);
        }
        cat++;
    }
}

private void drawTopSectionsAndLabels(Graphics2D g2, Rectangle2D pieArea,
                                    ArrayList arcList, PieDataset dataset,
                                    double totalValue, Rectangle2D originalPlotArea,
                                    int depth, PiePlotState state) {
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    for (int sectionIndex = 0; sectionIndex < arcList.size(); sectionIndex++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(sectionIndex);
        if (arc == null) continue;
        
        Arc2D upperArc = new Arc2D.Double(arcX, arcY, pieArea.getWidth(),
                pieArea.getHeight() - depth, arc.getAngleStart(),
                arc.getAngleExtent(), Arc2D.PIE);

        Comparable currentKey = getSectionKey(sectionIndex);
        Paint paint = lookupSectionPaint(currentKey, true);
        Paint outlinePaint = lookupSectionOutlinePaint(currentKey);
        Stroke outlineStroke = lookupSectionOutlineStroke(currentKey);
        
        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);

        // Add tooltip/entity information
        addEntityInfo(g2, upperArc, dataset, sectionIndex, currentKey);
    }

    // Draw labels
    List keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight() - depth);
            
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea, state.getLinkArea(), state);
    }
}

private void addEntityInfo(Graphics2D g2, Arc2D upperArc, PieDataset dataset,
                          int sectionIndex, Comparable currentKey) {
    // This would typically be implemented with proper entity collection handling
    // Implementation details depend on the specific requirements
}

private void cleanupDrawing(Graphics2D g2, Shape savedClip, Rectangle2D originalPlotArea) {
    g2.setClip(savedClip);
    drawOutline(g2, originalPlotArea);
}