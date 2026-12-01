public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState, PlotRenderingInfo info) {
    
    // Prepare drawing context
    DrawingContext context = prepareDrawingContext(g2, plotArea, info);
    
    // Draw background and setup clipping
    drawBackgroundAndClipping(g2, plotArea, context.savedClip);
    
    // Calculate areas and dimensions
    AreaCalculations areas = calculateAreas(plotArea);
    
    // Initialize plot state
    PiePlotState state = initializePlotState(g2, plotArea, info, areas);
    
    // Handle empty dataset
    if (handleEmptyDataset(g2, plotArea, context.savedClip)) {
        return;
    }
    
    // Process dataset and create arcs
    ArcProcessingResult arcResult = processDatasetAndCreateArcs(state, areas.pieArea, areas.depth);
    
    // Draw pie components
    drawPieComponents(g2, state, areas, arcResult, context.originalComposite);
    
    // Draw labels
    drawPieLabels(g2, state, areas, arcResult);
    
    // Cleanup
    cleanupDrawing(g2, context.savedClip, context.originalComposite, plotArea);
}

// Helper methods (would be private in actual implementation)

private DrawingContext prepareDrawingContext(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
    
    return new DrawingContext(g2.getClip(), g2.getComposite(), originalPlotArea);
}

private void drawBackgroundAndClipping(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    drawBackground(g2, plotArea);
    g2.clip(plotArea);
}

private AreaCalculations calculateAreas(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? getLabelGap() + getMaximumLabelWidth() : 0.0;
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;
    
    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;
    
    // Make circular if needed
    if (isCircular()) {
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }
    
    Rectangle2D linkAreaXX = new Rectangle2D.Double(linkX, linkY, linkW,
            linkH * (1 - this.depthFactor));
            
    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0,
            linkY + vv / 2.0, linkW - hh, linkH - vv);
            
    double maximumExplodePercent = getMaximumExplodePercent();
    double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    Rectangle2D pieArea = new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, 
            explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
            
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH - depth);
    
    return new AreaCalculations(linkAreaXX, explodeArea, pieArea, linkArea, linkX, linkY, 
                               linkW, linkH, depth);
}

private PiePlotState initializePlotState(Graphics2D g2, Rectangle2D plotArea, 
                                       PlotRenderingInfo info, AreaCalculations areas) {
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    state.setLinkArea(areas.linkAreaXX);
    state.setExplodedPieArea(areas.explodeArea);
    state.setLinkArea(areas.linkArea);
    state.setPieArea(areas.pieArea);
    state.setPieCenterX(areas.pieArea.getCenterX());
    state.setPieCenterY(areas.pieArea.getCenterY() - areas.depth / 2.0);
    state.setPieWRadius(areas.pieArea.getWidth() / 2.0);
    state.setPieHRadius((areas.pieArea.getHeight() - areas.depth) / 2.0);
    return state;
}

private boolean handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(getDataset())) {
        drawNoDataMessage(g2, plotArea);
        g2.setClip(savedClip);
        drawOutline(g2, plotArea);
        return true;
    }
    
    // Check too many elements
    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return true;
    }
    
    return false;
}

private ArcProcessingResult processDatasetAndCreateArcs(PiePlotState state, 
                                                      Rectangle2D pieArea, int depth) {
    PieDataset dataset = getDataset();
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    ArrayList<Arc2D.Double> arcList = new ArrayList<>();
    List<Comparable> sectionKeys = dataset.getKeys();
    
    for (Comparable currentKey : sectionKeys) {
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
            arcList.add(new Arc2D.Double(arcX, arcY + depth, pieArea.getWidth(), 
                                       pieArea.getHeight() - depth, angle1, 
                                       angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        runningTotal += value;
    }
    
    return new ArcProcessingResult(arcList, totalValue);
}

private void drawPieComponents(Graphics2D g2, PiePlotState state, AreaCalculations areas,
                             ArcProcessingResult arcResult, Composite originalComposite) {
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    
    // Create geometric shapes
    Ellipse2D top = new Ellipse2D.Double(areas.pieArea.getX(), areas.pieArea.getY(),
                                       areas.pieArea.getWidth(), areas.pieArea.getHeight() - areas.depth);
    Ellipse2D bottom = new Ellipse2D.Double(areas.pieArea.getX(), areas.pieArea.getY() + areas.depth,
                                          areas.pieArea.getWidth(), areas.pieArea.getHeight() - areas.depth);
                                          
    Rectangle2D lower = new Rectangle2D.Double(top.getX(), top.getCenterY(), 
                                             areas.pieArea.getWidth(), bottom.getMaxY() - top.getCenterY());
    Rectangle2D upper = new Rectangle2D.Double(areas.pieArea.getX(), top.getY(),
                                              areas.pieArea.getWidth(), bottom.getCenterY() - top.getY());
                                              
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
    
    // Draw arcs and sides
    drawArcsAndSides(g2, state, areas, arcResult, front, back, top, bottom);
}

private void drawArcsAndSides(Graphics2D g2, PiePlotState state, AreaCalculations areas,
                            ArcProcessingResult arcResult, Area front, Area back,
                            Ellipse2D top, Ellipse2D bottom) {
    Shape oldClip = g2.getClip();
    
    // Draw bottom segments
    for (int i = 0; i < arcResult.arcList.size(); i++) {
        Arc2D.Double arc = arcResult.arcList.get(i);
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
        
        // Draw height polygons
        drawHeightPolygon(g2, arc, areas.depth, paint, outlinePaint, outlineStroke);
    }
    
    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);
    
    // Draw sides
    drawSideSegments(g2, state, areas, arcResult, front, back);
    
    g2.setClip(oldClip);
    
    // Draw top segments
    drawTopSegments(g2, state, areas, arcResult);
}

private void drawHeightPolygon(Graphics2D g2, Arc2D.Double arc, int depth, 
                             Paint paint, Paint outlinePaint, Stroke outlineStroke) {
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

private void drawSideSegments(Graphics2D g2, PiePlotState state, AreaCalculations areas,
                            ArcProcessingResult arcResult, Area front, Area back) {
    // Back sides
    for (int i = 0; i < arcResult.arcList.size(); i++) {
        Arc2D segment = arcResult.arcList.get(i);
        if (segment != null) {
            Comparable key = getSectionKey(i);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, areas.pieArea, segment, front, back, paint,
                   outlinePaint, outlineStroke, false, true);
        }
    }
    
    // Front sides
    for (int i = 0; i < arcResult.arcList.size(); i++) {
        Arc2D segment = arcResult.arcList.get(i);
        if (segment != null) {
            Comparable key = getSectionKey(i);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, areas.pieArea, segment, front, back, paint,
                   outlinePaint, outlineStroke, true, false);
        }
    }
}

private void drawTopSegments(Graphics2D g2, PiePlotState state, AreaCalculations areas,
                           ArcProcessingResult arcResult) {
    double arcX = areas.pieArea.getX();
    double arcY = areas.pieArea.getY();
    int depth = areas.depth;
    
    for (int i = 0; i < arcResult.arcList.size(); i++) {
        Arc2D.Double arc = arcResult.arcList.get(i);
        if (arc == null) continue;
        
        Arc2D upperArc = new Arc2D.Double(arcX, arcY, areas.pieArea.getWidth(),
                                        areas.pieArea.getHeight() - depth, 
                                        arc.getAngleStart(), arc.getAngleExtent(), Arc2D.PIE);
                                        
        Comparable currentKey = getSectionKey(i);
        Paint paint = lookupSectionPaint(currentKey, true);
        Paint outlinePaint = lookupSectionOutlinePaint(currentKey);
        Stroke outlineStroke = lookupSectionOutlineStroke(currentKey);
        
        g2.setPaint(paint);
        g2.fill(upperArc);
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(upperArc);
    }
}

private void drawPieLabels(Graphics2D g2, PiePlotState state, AreaCalculations areas,
                         ArcProcessingResult arcResult) {
    PieDataset dataset = getDataset();
    List<Comparable> keys = dataset.getKeys();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            areas.originalPlotArea.getX(), areas.originalPlotArea.getY(),
            areas.originalPlotArea.getWidth(), areas.originalPlotArea.getHeight() - areas.depth);
            
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, arcResult.totalValue, adjustedPlotArea,
                       areas.linkArea, state);
    } else {
        drawLabels(g2, keys, arcResult.totalValue, adjustedPlotArea, 
                 areas.linkArea, state);
    }
}

private void cleanupDrawing(Graphics2D g2, Shape savedClip, Composite originalComposite,
                           Rectangle2D originalPlotArea) {
    g2.setClip(savedClip);
    g2.setComposite(originalComposite);
    drawOutline(g2, originalPlotArea);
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

// Helper classes to encapsulate data
private static class DrawingContext {
    final Shape savedClip;
    final Composite originalComposite;
    final Rectangle2D originalPlotArea;
    
    DrawingContext(Shape savedClip, Composite originalComposite, Rectangle2D originalPlotArea) {
        this.savedClip = savedClip;
        this.originalComposite = originalComposite;
        this.originalPlotArea = originalPlotArea;
    }
}

private static class AreaCalculations {
    final Rectangle2D linkAreaXX;
    final Rectangle2D explodeArea;
    final Rectangle2D pieArea;
    final Rectangle2D linkArea;
    final double linkX;
    final double linkY;
    final double linkW;
    final double linkH;
    final int depth;
    final Rectangle2D originalPlotArea;
    
    AreaCalculations(Rectangle2D linkAreaXX, Rectangle2D explodeArea, Rectangle2D pieArea,
                    Rectangle2D linkArea, double linkX, double linkY, double linkW, 
                    double linkH, int depth) {
        this.linkAreaXX = linkAreaXX;
        this.explodeArea = explodeArea;
        this.pieArea = pieArea;
        this.linkArea = linkArea;
        this.linkX = linkX;
        this.linkY = linkY;
        this.linkW = linkW;
        this.linkH = linkH;
        this.depth = depth;
        this.originalPlotArea = null; // Would be passed in actual implementation
    }
}

private static class ArcProcessingResult {
    final ArrayList<Arc2D.Double> arcList;
    final double totalValue;
    
    ArcProcessingResult(ArrayList<Arc2D.Double> arcList, double totalValue) {
        this.arcList = arcList;
        this.totalValue = totalValue;
    }
}