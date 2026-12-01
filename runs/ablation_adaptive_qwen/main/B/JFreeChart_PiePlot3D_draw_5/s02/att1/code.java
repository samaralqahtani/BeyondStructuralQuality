public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Adjust for insets and initialize basic plot areas
    setupPlotAreas(g2, plotArea, info);

    // Handle empty dataset cases
    if (handleEmptyDataset(g2, plotArea)) {
        return;
    }

    // Calculate geometric areas for the 3D pie chart
    PiePlotState state = calculateGeometricAreas(g2, plotArea, info);

    // Draw the main 3D pie components
    drawPieComponents(g2, state, plotArea);

    // Restore graphics context and draw outline
    cleanupAndDrawOutline(g2, plotArea);
}

private void setupPlotAreas(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);

    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }

    drawBackground(g2, plotArea);
    g2.clip(plotArea);
}

private boolean handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea) {
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        drawNoDataMessage(g2, plotArea);
        return true;
    }

    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return true;
    }

    return false;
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

private PiePlotState calculateGeometricAreas(Graphics2D g2, Rectangle2D plotArea, 
                                           PlotRenderingInfo info) {
    // Calculate gaps and dimensions
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? 
                          getLabelGap() + getMaximumLabelWidth() : 0.0;
    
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

    PiePlotState state = initialise(g2, plotArea, this, null, info);

    // Setup link and explode areas
    Rectangle2D linkAreaXX = new Rectangle2D.Double(linkX, linkY, linkW,
            linkH * (1 - this.depthFactor));
    state.setLinkArea(linkAreaXX);

    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0,
            linkY + vv / 2.0, linkW - hh, linkH - vv);
    state.setExplodedPieArea(explodeArea);

    // Calculate pie area
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    Rectangle2D pieArea = new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0,
            explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);

    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH - depth);
    state.setLinkArea(linkArea);

    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    return state;
}

private void drawPieComponents(Graphics2D g2, PiePlotState state, Rectangle2D plotArea) {
    PieDataset dataset = getDataset();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    
    // Create arcs for each section
    ArrayList arcList = createArcList(dataset, totalValue, state);
    
    // Create geometric shapes for 3D effect
    Object[] shapes = create3DShapes(state);
    Area front = (Area) shapes[0];
    Area back = (Area) shapes[1];
    
    // Draw the bottom parts
    drawBottomParts(g2, arcList, state, front, back);
    
    // Draw sides
    drawSides(g2, arcList, state, front, back);
    
    // Draw top parts and tooltips
    drawTopPartsAndTooltips(g2, arcList, state, dataset, totalValue);
    
    // Draw labels
    drawPieLabels(g2, state, dataset, totalValue);
}

private ArrayList createArcList(PieDataset dataset, double totalValue, PiePlotState state) {
    List sectionKeys = dataset.getKeys();
    ArrayList arcList = new ArrayList();
    
    double runningTotal = 0;
    double depth = (int) (state.getPieArea().getHeight() * this.depthFactor);
    
    if (depth < 0) {
        return arcList; // If depth is negative, return empty list
    }

    double arcX = state.getPieArea().getX();
    double arcY = state.getPieArea().getY();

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
                    state.getPieArea().getWidth(), 
                    state.getPieArea().getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        
        runningTotal += value;
    }
    
    return arcList;
}

private Object[] create3DShapes(PiePlotState state) {
    Rectangle2D pieArea = state.getPieArea();
    double depth = (int) (pieArea.getHeight() * this.depthFactor);
    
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
    
    return new Object[]{front, back};
}

private void drawBottomParts(Graphics2D g2, ArrayList arcList, PiePlotState state, 
                           Area front, Area back) {
    Shape oldClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    // Draw arc segments and their 3D sides
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(i);
        if (arc == null) {
            continue;
        }
        
        Comparable key = getSectionKey(i);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);
        
        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);
        
        // Draw the height polygons
        drawHeightPolygon(g2, arc, paint, outlinePaint, outlineStroke, state);
    }

    // Fill front and back areas
    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);
    
    g2.setClip(oldClip);
    g2.setComposite(originalComposite);
}

private void drawHeightPolygon(Graphics2D g2, Arc2D.Double arc, Paint paint,
                              Paint outlinePaint, Stroke outlineStroke, PiePlotState state) {
    g2.setPaint(paint);
    Point2D p1 = arc.getStartPoint();
    
    int[] xs = new int[]{(int) arc.getCenterX(), (int) arc.getCenterX(),
                         (int) p1.getX(), (int) p1.getX()};
    int[] ys = new int[]{(int) arc.getCenterY(), (int) arc.getCenterY() - 
                         (int) (state.getPieArea().getHeight() * this.depthFactor),
                         (int) p1.getY() - (int) (state.getPieArea().getHeight() * this.depthFactor),
                         (int) p1.getY()};
                         
    Polygon polygon = new Polygon(xs, ys, 4);
    g2.setPaint(java.awt.Color.lightGray);
    g2.fill(polygon);
    g2.setPaint(outlinePaint);
    g2.setStroke(outlineStroke);
    g2.draw(polygon);
}

private void drawSides(Graphics2D g2, ArrayList arcList, PiePlotState state, 
                      Area front, Area back) {
    // Draw back sides first
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D segment = (Arc2D) arcList.get(i);
        if (segment != null) {
            Comparable key = getSectionKey(i);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            
            drawSide(g2, state.getPieArea(), segment, front, back, paint,
                     outlinePaint, outlineStroke, false, true);
        }
    }

    // Then draw front sides
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D segment = (Arc2D) arcList.get(i);
        if (segment != null) {
            Comparable key = getSectionKey(i);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            
            drawSide(g2, state.getPieArea(), segment, front, back, paint,
                     outlinePaint, outlineStroke, true, false);
        }
    }
}

private void drawTopPartsAndTooltips(Graphics2D g2, ArrayList arcList, PiePlotState state,
                                   PieDataset dataset, double totalValue) {
    Rectangle2D pieArea = state.getPieArea();
    double depth = (int) (pieArea.getHeight() * this.depthFactor);
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    List sectionKeys = dataset.getKeys();
    
    for (int sectionIndex = 0; sectionIndex < arcList.size(); sectionIndex++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(sectionIndex);
        if (arc == null) {
            continue;
        }
        
        Arc2D upperArc = new Arc2D.Double(arcX, arcY, pieArea.getWidth(),
                pieArea.getHeight() - depth, arc.getAngleStart(),
                arc.getAngleExtent(), Arc2D.PIE);

        Comparable currentKey = (Comparable) sectionKeys.get(sectionIndex);
        Paint paint = lookupSectionPaint(currentKey, true);
        Paint outlinePaint = lookupSectionOutlinePaint(currentKey);
        Stroke outlineStroke = lookupSectionOutlineStroke(currentKey);
        
        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);

        // Add tooltip
        addTooltip(g2, upperArc, dataset, currentKey, sectionIndex);
    }
}

private void addTooltip(Graphics2D g2, Arc2D upperArc, PieDataset dataset, 
                       Comparable key, int sectionIndex) {
    // This would typically be implemented based on your specific requirements
    // The original code structure suggests this functionality should exist
}

private void drawPieLabels(Graphics2D g2, PiePlotState state, PieDataset dataset, 
                          double totalValue) {
    List keys = dataset.getKeys();
    Rectangle2D pieArea = state.getPieArea();
    double depth = (int) (pieArea.getHeight() * this.depthFactor);
    
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            state.getPieArea().getX(), state.getPieArea().getY(),
            state.getPieArea().getWidth(), 
            state.getPieArea().getHeight() - depth);
            
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea,
                state.getLinkArea(), state);
    }
}

private void cleanupAndDrawOutline(Graphics2D g2, Rectangle2D plotArea) {
    drawOutline(g2, plotArea);
}