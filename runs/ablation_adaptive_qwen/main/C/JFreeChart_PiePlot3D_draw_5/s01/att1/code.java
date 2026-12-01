public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Adjust for insets and initialize
    prepareDrawing(g2, plotArea, info);
    
    // Calculate dimensions and areas
    Rectangle2D linkArea = calculateLinkArea(plotArea);
    Rectangle2D explodeArea = calculateExplodeArea(linkArea);
    Rectangle2D pieArea = calculatePieArea(explodeArea);
    
    // Initialize state
    PiePlotState state = initializeState(g2, plotArea, linkArea, explodeArea, pieArea, info);
    
    // Validate data and handle edge cases
    if (!validateAndHandleEdgeCases(g2, plotArea, state)) {
        return;
    }
    
    // Prepare arc list
    PieDataset dataset = getDataset();
    List sectionKeys = dataset.getKeys();
    ArrayList arcList = createArcList(dataset, sectionKeys, pieArea, 
                                     getStartAngle(), getDirection().getFactor());
    
    // Draw 3D pie components
    draw3DPieComponents(g2, pieArea, arcList, sectionKeys, dataset, state);
    
    // Draw labels
    drawPieLabels(g2, plotArea, pieArea, dataset, sectionKeys, state, info);
    
    // Cleanup
    cleanupDrawing(g2, state);
}

private void prepareDrawing(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
    
    drawBackground(g2, plotArea);
    g2.clip(plotArea);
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

    return new Rectangle2D.Double(linkX, linkY, linkW, linkH);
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

private PiePlotState initializeState(Graphics2D g2, Rectangle2D plotArea, 
                                    Rectangle2D linkArea, Rectangle2D explodeArea, 
                                    Rectangle2D pieArea, PlotRenderingInfo info) {
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    
    double depth = pieArea.getHeight() * this.depthFactor;
    Rectangle2D adjustedLinkArea = new Rectangle2D.Double(
            linkArea.getX(), linkArea.getY(), 
            linkArea.getWidth(), linkArea.getHeight() - depth);
    
    state.setLinkArea(adjustedLinkArea);
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);
    
    return state;
}

private boolean validateAndHandleEdgeCases(Graphics2D g2, Rectangle2D plotArea, 
                                         PiePlotState state) {
    PieDataset dataset = getDataset();
    
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        drawNoDataMessage(g2, plotArea);
        g2.setClip(state.getClip());
        drawOutline(g2, plotArea);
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

private ArrayList createArcList(PieDataset dataset, List sectionKeys, 
                               Rectangle2D pieArea, double startAngle, double directionFactor) {
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;
    double depth = pieArea.getHeight() * this.depthFactor;
    
    if (depth < 0) {
        return new ArrayList(); // Return empty list if depth is negative
    }
    
    ArrayList arcList = new ArrayList();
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
        double angle1 = startAngle + (directionFactor * (runningTotal * 360)) / totalValue;
        double angle2 = startAngle + (directionFactor * (runningTotal + value) * 360) / totalValue;
        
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

private void draw3DPieComponents(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, 
                                 List sectionKeys, PieDataset dataset, PiePlotState state) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    
    Shape oldClip = g2.getClip();
    double depth = pieArea.getHeight() * this.depthFactor;
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    // Create geometric shapes for 3D effect
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth,
            pieArea.getWidth(), pieArea.getHeight() - depth);
    
    Rectangle2D lower = new Rectangle2D.Double(top.getX(), top.getCenterY(),
            pieArea.getWidth(), bottom.getMaxY() - top.getCenterY());
    Rectangle2D upper = new Rectangle2D.Double(pieArea.getX(), top.getY(),
            pieArea.getWidth(), bottom.getCenterY() - top.getY());
    
    // Build composite areas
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
    
    // Draw bottom segments and sides
    drawBottomSegmentsAndSides(g2, arcList, sectionKeys, arcX, arcY, depth, pieArea, front, back);
    
    // Draw front and back faces
    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);
    
    // Draw side segments
    drawSideSegments(g2, arcList, sectionKeys, pieArea, front, back);
    
    g2.setClip(oldClip);
    g2.setComposite(originalComposite);
}

private void drawBottomSegmentsAndSides(Graphics2D g2, ArrayList arcList, List sectionKeys,
                                       double arcX, double arcY, double depth, 
                                       Rectangle2D pieArea, Area front, Area back) {
    int categoryCount = arcList.size();
    for (int categoryIndex = 0; categoryIndex < categoryCount; categoryIndex++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(categoryIndex);
        if (arc == null) {
            continue;
        }
        
        Comparable key = getSectionKey(categoryIndex);
        Paint paint = lookupSectionPaint(key);
        Paint outlinePaint = lookupSectionOutlinePaint(key);
        Stroke outlineStroke = lookupSectionOutlineStroke(key);
        
        // Draw arc fill
        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);
        
        // Draw height polygons
        Point2D p1 = arc.getStartPoint();
        int[] xs = new int[]{(int) arc.getCenterX(), (int) arc.getCenterX(),
                (int) p1.getX(), (int) p1.getX()};
        int[] ys = new int[]{(int) arc.getCenterY(), (int) arc.getCenterY() - (int) depth,
                (int) p1.getY() - (int) depth, (int) p1.getY()};
        
        Polygon polygon = new Polygon(xs, ys, 4);
        g2.setPaint(java.awt.Color.lightGray);
        g2.fill(polygon);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(polygon);
    }
}

private void drawSideSegments(Graphics2D g2, ArrayList arcList, List sectionKeys,
                              Rectangle2D pieArea, Area front, Area back) {
    // Draw back sides
    drawSidesForOrientation(g2, arcList, sectionKeys, pieArea, front, back, false, true);
    
    // Draw front sides
    drawSidesForOrientation(g2, arcList, sectionKeys, pieArea, front, back, true, false);
}

private void drawSidesForOrientation(Graphics2D g2, ArrayList arcList, List sectionKeys,
                                   Rectangle2D pieArea, Area front, Area back,
                                   boolean drawFront, boolean drawBack) {
    int cat = 0;
    Iterator iterator = arcList.iterator();
    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(cat);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, pieArea, segment, front, back, paint,
                    outlinePaint, outlineStroke, drawFront, drawBack);
        }
        cat++;
    }
}

private void drawPieLabels(Graphics2D g2, Rectangle2D plotArea, Rectangle2D pieArea,
                          PieDataset dataset, List keys, PiePlotState state, 
                          PlotRenderingInfo info) {
    double depth = pieArea.getHeight() * this.depthFactor;
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    
    // Draw upper arcs and tooltips
    drawUpperArcsAndTooltips(g2, pieArea, arcX, arcY, depth, dataset, keys, totalValue, info);
    
    // Draw labels
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            plotArea.getX(), plotArea.getY(),
            plotArea.getWidth(), plotArea.getHeight() - depth);
            
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, totalValue, adjustedPlotArea,
                state.getLinkArea(), state);
    }
}

private void drawUpperArcsAndTooltips(Graphics2D g2, Rectangle2D pieArea, 
                                     double arcX, double arcY, double depth,
                                     PieDataset dataset, List keys, double totalValue,
                                     PlotRenderingInfo info) {
    double startAngle = getStartAngle();
    double directionFactor = getDirection().getFactor();
    double runningTotal = 0;
    
    for (int sectionIndex = 0; sectionIndex < keys.size(); sectionIndex++) {
        Comparable currentKey = (Comparable) keys.get(sectionIndex);
        Number dataValue = dataset.getValue(currentKey);
        
        if (dataValue == null || dataValue.doubleValue() <= 0) {
            continue;
        }
        
        double value = dataValue.doubleValue();
        double angle1 = startAngle + (directionFactor * (runningTotal * 360)) / totalValue;
        double angle2 = startAngle + (directionFactor * (runningTotal + value) * 360) / totalValue;
        
        if (Math.abs(angle2 - angle1) <= getMinimumArcAngleToDraw()) {
            continue;
        }
        
        Arc2D upperArc = new Arc2D.Double(arcX, arcY, pieArea.getWidth(),
                pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE);
        
        Paint paint = lookupSectionPaint(currentKey, true);
        Paint outlinePaint = lookupSectionOutlinePaint(currentKey);
        Stroke outlineStroke = lookupSectionOutlineStroke(currentKey);
        
        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);
        
        // Add tooltip
        if (info != null) {
            addTooltip(info, upperArc, dataset, sectionIndex, currentKey);
        }
        
        runningTotal += value;
    }
}

private void addTooltip(PlotRenderingInfo info, Arc2D upperArc, 
                       PieDataset dataset, int sectionIndex, Comparable currentKey) {
    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        String tip = null;
        PieToolTipGenerator tipster = getToolTipGenerator();
        if (tipster != null) {
            tip = tipster.generateToolTip(dataset, currentKey);
        }
        String url = null;
        if (getURLGenerator() != null) {
            url = getURLGenerator().generateURL(dataset, currentKey, getPieIndex());
        }
        PieSectionEntity entity = new PieSectionEntity(
                upperArc, dataset, getPieIndex(), sectionIndex,
                currentKey, tip, url);
        entities.add(entity);
    }
}

private void cleanupDrawing(Graphics2D g2, PiePlotState state) {
    g2.setClip(state.getClip());
    g2.setComposite(state.getComposite());
    drawOutline(g2, state.getPlotArea());
}