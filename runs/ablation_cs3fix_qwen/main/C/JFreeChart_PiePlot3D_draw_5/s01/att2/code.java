public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Setup and initialization
    setupPlotArea(g2, plotArea, info);
    
    // Calculate dimensions and areas
    Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
    double[] gaps = calculateGaps(plotArea);
    double gapHorizontal = gaps[0];
    double gapVertical = gaps[1];
    
    // Create link and explode areas
    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;
    
    PiePlotState state = initializeState(g2, plotArea, linkX, linkY, linkW, linkH, info);
    
    // Calculate pie area dimensions
    Rectangle2D pieArea = calculatePieArea(state.getExplodedPieArea(), getMaximumExplodePercent());
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    
    // Early exit conditions
    if (!validateDataset(g2, plotArea, getDataset())) {
        g2.setClip(originalPlotArea);
        drawOutline(g2, originalPlotArea);
        return;
    }
    
    // Prepare arc data
    ArrayList arcList = prepareArcData(getDataset(), pieArea, depth);
    
    // Draw 3D pie components
    drawPieComponents(g2, pieArea, arcList, depth);
    
    // Draw sides
    drawPieSides(g2, pieArea, arcList, state);
    
    // Draw top sections and labels
    drawTopSectionsAndLabels(g2, pieArea, arcList, getDataset(), info, depth);
    
    // Finalize drawing
    finalizeDrawing(g2, originalPlotArea, info, state, pieArea, depth);
}

private void setupPlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
    RectangleInsets insets = getInsets();
    insets.trim(plotArea);
    
    if (info != null) {
        info.setPlotArea(plotArea);
        info.setDataArea(plotArea);
    }
    
    drawBackground(g2, plotArea);
    g2.clip(plotArea);
}

private double[] calculateGaps(Rectangle2D plotArea) {
    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;
    return new double[]{gapHorizontal, gapVertical};
}

private PiePlotState initializeState(Graphics2D g2, Rectangle2D plotArea, 
                                     double linkX, double linkY, double linkW, double linkH,
                                     PlotRenderingInfo info) {
    PiePlotState state = initialise(g2, plotArea, this, null, info);
    
    // Set link area
    Rectangle2D linkAreaXX = new Rectangle2D.Double(linkX, linkY, linkW,
            linkH * (1 - this.depthFactor));
    state.setLinkArea(linkAreaXX);
    
    // Set exploded pie area
    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0,
            linkY + vv / 2.0, linkW - hh, linkH - vv);
    state.setExplodedPieArea(explodeArea);
    
    return state;
}

private Rectangle2D calculatePieArea(Rectangle2D explodeArea, double maxExplodePercent) {
    double percent = maxExplodePercent / (1.0 + maxExplodePercent);
    double h1 = explodeArea.getWidth() * percent;
    double v1 = explodeArea.getHeight() * percent;
    return new Rectangle2D.Double(explodeArea.getX() + h1 / 2.0, 
            explodeArea.getY() + v1 / 2.0,
            explodeArea.getWidth() - h1, explodeArea.getHeight() - v1);
}

private boolean validateDataset(Graphics2D g2, Rectangle2D plotArea, PieDataset dataset) {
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
    
    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth()
            - stringWidth) / 2), (int) (plotArea.getY()
            + (plotArea.getHeight() / 2)));
}

private ArrayList prepareArcData(PieDataset dataset, Rectangle2D pieArea, int depth) {
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    ArrayList arcList = new ArrayList();
    Iterator iterator = dataset.getKeys().iterator();
    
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

private void drawPieComponents(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, int depth) {
    Shape oldClip = g2.getClip();
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
    
    // Draw bottom arcs
    drawBottomArcs(g2, arcList, depth);
    
    // Draw 3D effects
    draw3DEffects(g2, pieArea, depth);
    
    g2.setClip(oldClip);
    g2.setComposite(originalComposite);
}

private void drawBottomArcs(Graphics2D g2, ArrayList arcList, int depth) {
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
        
        // Draw height polygons
        drawHeightPolygon(g2, arc, depth, outlinePaint, outlineStroke);
    }
}

private void drawHeightPolygon(Graphics2D g2, Arc2D.Double arc, int depth, 
                              Paint outlinePaint, Stroke outlineStroke) {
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
}

private void draw3DEffects(Graphics2D g2, Rectangle2D pieArea, int depth) {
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
    
    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);
}

private void drawPieSides(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, PiePlotState state) {
    // Draw back sides
    drawSides(g2, pieArea, arcList, state, false, true);
    
    // Draw front sides
    drawSides(g2, pieArea, arcList, state, true, false);
}

private void drawSides(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList, 
                      PiePlotState state, boolean front, boolean back) {
    Area frontArea = createFrontArea(pieArea, (int)(pieArea.getHeight() * this.depthFactor));
    Area backArea = createBackArea(pieArea, (int)(pieArea.getHeight() * this.depthFactor));
    
    for (int i = 0; i < arcList.size(); i++) {
        Arc2D segment = (Arc2D) arcList.get(i);
        if (segment != null) {
            Comparable key = getSectionKey(i);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            
            drawSide(g2, pieArea, segment, frontArea, backArea, paint,
                    outlinePaint, outlineStroke, front, back);
        }
    }
}

private Area createFrontArea(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth,
            pieArea.getWidth(), pieArea.getHeight() - depth);
    
    Rectangle2D lower = new Rectangle2D.Double(top.getX(), top.getCenterY(),
            pieArea.getWidth(), bottom.getMaxY() - top.getCenterY());
    
    Area a = new Area(top);
    a.add(new Area(lower));
    Area b = new Area(bottom);
    b.add(new Area(upper));
    Area pie = new Area(a);
    pie.intersect(b);
    
    Area front = new Area(pie);
    front.subtract(new Area(top));
    return front;
}

private Area createBackArea(Rectangle2D pieArea, int depth) {
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY() + depth,
            pieArea.getWidth(), pieArea.getHeight() - depth);
    
    Rectangle2D upper = new Rectangle2D.Double(pieArea.getX(), top.getY(),
            pieArea.getWidth(), bottom.getCenterY() - top.getY());
    
    Area a = new Area(top);
    Area b = new Area(bottom);
    b.add(new Area(upper));
    Area pie = new Area(a);
    pie.intersect(b);
    
    Area back = new Area(pie);
    back.subtract(new Area(bottom));
    return back;
}

private void drawTopSectionsAndLabels(Graphics2D g2, Rectangle2D pieArea, ArrayList arcList,
                                     PieDataset dataset, PlotRenderingInfo info, int depth) {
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
        
        // Add tooltip
        addTooltip(info, dataset, currentKey, sectionIndex, upperArc);
    }
}

private void addTooltip(PlotRenderingInfo info, PieDataset dataset, 
                       Comparable key, int sectionIndex, Arc2D upperArc) {
    if (info != null) {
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
            
            PieSectionEntity entity = new PieSectionEntity(upperArc, dataset, 
                    getPieIndex(), sectionIndex, key, tip, url);
            entities.add(entity);
        }
    }
}

private void finalizeDrawing(Graphics2D g2, Rectangle2D originalPlotArea, 
                            PlotRenderingInfo info, PiePlotState state,
                            Rectangle2D pieArea, int depth) {
    PieDataset dataset = getDataset();
    List keys = dataset.getKeys();
    
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight() - depth);
    
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), 
                        adjustedPlotArea, state.getLinkArea(), state);
    } else {
        drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset),
                  adjustedPlotArea, state.getLinkArea(), state);
    }
    
    g2.setClip(originalPlotArea);
    drawOutline(g2, originalPlotArea);
}