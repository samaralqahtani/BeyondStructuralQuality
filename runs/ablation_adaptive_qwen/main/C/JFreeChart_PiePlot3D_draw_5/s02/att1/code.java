public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Adjust for insets and initialize basic plot areas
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

    // Calculate gaps and link areas
    double gapPercent = getInteriorGap();
    double labelPercent = (getLabelGenerator() != null) ? 
        getLabelGap() + getMaximumLabelWidth() : 0.0;
    
    double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

    if (DEBUG_DRAW_INTERIOR) {
        drawDebugInterior(g2, plotArea, gapPercent);
    }

    double linkX = plotArea.getX() + gapHorizontal / 2;
    double linkY = plotArea.getY() + gapVertical / 2;
    double linkW = plotArea.getWidth() - gapHorizontal;
    double linkH = plotArea.getHeight() - gapVertical;

    // Make the link area square if the pie chart is circular
    if (isCircular()) {
        double min = Math.min(linkW, linkH) / 2;
        linkX = (linkX + linkX + linkW) / 2 - min;
        linkY = (linkY + linkY + linkH) / 2 - min;
        linkW = 2 * min;
        linkH = 2 * min;
    }

    PiePlotState state = initialise(g2, plotArea, this, null, info);

    // Set up link and explode areas
    setupLinkAndExplodeAreas(state, linkX, linkY, linkW, linkH);

    // Calculate pie area dimensions
    Rectangle2D pieArea = calculatePieArea(state.getExplodedPieArea());
    int depth = (int) (pieArea.getHeight() * this.depthFactor);

    // Update link area with depth consideration
    Rectangle2D linkArea = new Rectangle2D.Double(linkX, linkY, linkW, linkH - depth);
    state.setLinkArea(linkArea);

    // Set pie area properties in state
    state.setPieArea(pieArea);
    state.setPieCenterX(pieArea.getCenterX());
    state.setPieCenterY(pieArea.getCenterY() - depth / 2.0);
    state.setPieWRadius(pieArea.getWidth() / 2.0);
    state.setPieHRadius((pieArea.getHeight() - depth) / 2.0);

    // Handle empty or invalid datasets
    if (DatasetUtilities.isEmptyOrNull(getDataset())) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    // Check for too many elements
    if (getDataset().getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    // Adjust plot area for circular pies
    if (isCircular()) {
        double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
        plotArea = new Rectangle2D.Double(plotArea.getCenterX() - min,
                plotArea.getCenterY() - min, 2 * min, 2 * min);
    }

    // Draw the pie chart components
    drawPieComponents(g2, pieArea, depth, state, info, originalPlotArea);

    // Restore graphics state
    g2.setClip(savedClip);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    drawOutline(g2, originalPlotArea);
}

private void drawDebugInterior(Graphics2D g2, Rectangle2D plotArea, double gapPercent) {
    double hGap = plotArea.getWidth() * gapPercent;
    double vGap = plotArea.getHeight() * gapPercent;
    double igx1 = plotArea.getX() + hGap;
    double igx2 = plotArea.getMaxX() - hGap;
    double igy1 = plotArea.getY() + vGap;
    double igy2 = plotArea.getMaxY() - vGap;
    g2.setPaint(Color.lightGray);
    g2.draw(new Rectangle2D.Double(igx1, igy1, igx2 - igx1, igy2 - igy1));
}

private void setupLinkAndExplodeAreas(PiePlotState state, double linkX, double linkY, 
                                     double linkW, double linkH) {
    Rectangle2D linkAreaXX = new Rectangle2D.Double(linkX, linkY, linkW,
            linkH * (1 - this.depthFactor));
    state.setLinkArea(linkAreaXX);

    if (DEBUG_DRAW_LINK_AREA) {
        Graphics2D g2 = (Graphics2D) state.getOwner().getGraphics();
        g2.setPaint(Color.blue);
        g2.draw(linkAreaXX);
        g2.setPaint(Color.yellow);
        g2.draw(new Ellipse2D.Double(linkAreaXX.getX(), linkAreaXX.getY(),
                linkAreaXX.getWidth(), linkAreaXX.getHeight()));
    }

    double hh = linkW * getLabelLinkMargin();
    double vv = linkH * getLabelLinkMargin();
    Rectangle2D explodeArea = new Rectangle2D.Double(linkX + hh / 2.0,
            linkY + vv / 2.0, linkW - hh, linkH - vv);
    state.setExplodedPieArea(explodeArea);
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

private void handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, Shape savedClip) {
    drawNoDataMessage(g2, plotArea);
    g2.setClip(savedClip);
    drawOutline(g2, plotArea);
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

private void drawPieComponents(Graphics2D g2, Rectangle2D pieArea, int depth, 
                               PiePlotState state, PlotRenderingInfo info, 
                               Rectangle2D originalPlotArea) {
    
    PieDataset dataset = getDataset();
    List sectionKeys = dataset.getKeys();
    
    if (sectionKeys.size() == 0) {
        return;
    }

    // Create arc list for all sections
    ArrayList arcList = createArcList(g2, pieArea, depth, dataset, sectionKeys);
    
    // Create geometric shapes for 3D effect
    Shape[] shapes = create3DShapes(pieArea, depth);
    Area topEllipse = (Area) shapes[0];
    Area bottomEllipse = (Area) shapes[1];
    Area frontArea = (Area) shapes[2];
    Area backArea = (Area) shapes[3];

    // Draw bottom arcs and sides
    drawBottomArcsAndSides(g2, arcList, depth, frontArea, backArea);

    // Fill back and front areas
    g2.setPaint(Color.gray);
    g2.fill(backArea);
    g2.fill(frontArea);

    // Draw side segments
    drawSideSegments(g2, arcList, pieArea, frontArea, backArea, sectionKeys);

    // Draw top arcs with tooltips
    drawTopArcsWithTooltips(g2, arcList, pieArea, depth, sectionKeys, dataset, info);

    // Draw labels
    drawPieLabels(g2, dataset, pieArea, depth, originalPlotArea, state);
}

private ArrayList createArcList(Graphics2D g2, Rectangle2D pieArea, int depth,
                               PieDataset dataset, List sectionKeys) {
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));

    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    double runningTotal = 0;
    
    if (depth < 0) {
        return new ArrayList(); // If depth is negative, don't draw anything
    }

    ArrayList arcList = new ArrayList();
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
            arcList.add(new Arc2D.Double(arcX, arcY + depth, pieArea.getWidth(),
                    pieArea.getHeight() - depth, angle1, angle2 - angle1, Arc2D.PIE));
        } else {
            arcList.add(null);
        }
        
        runningTotal += value;
    }
    
    return arcList;
}

private Shape[] create3DShapes(Rectangle2D pieArea, int depth) {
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

    return new Shape[]{new Area(top), new Area(bottom), front, back};
}

private void drawBottomArcsAndSides(Graphics2D g2, ArrayList arcList, int depth,
                                   Area frontArea, Area backArea) {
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
        
        g2.setPaint(paint);
        g2.fill(arc);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(arc);
        g2.setPaint(paint);

        Point2D p1 = arc.getStartPoint();

        // Draw the height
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

private void drawSideSegments(Graphics2D g2, ArrayList arcList, Rectangle2D pieArea,
                             Area frontArea, Area backArea, List sectionKeys) {
    // Cycle through once drawing only the sides at the back
    int cat = 0;
    Iterator iterator = arcList.iterator();
    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(cat);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, pieArea, segment, frontArea, backArea, paint,
                    outlinePaint, outlineStroke, false, true);
        }
        cat++;
    }

    // Cycle through again drawing only the sides at the front
    cat = 0;
    iterator = arcList.iterator();
    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(cat);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, pieArea, segment, frontArea, backArea, paint,
                    outlinePaint, outlineStroke, true, false);
        }
        cat++;
    }
}

private void drawTopArcsWithTooltips(Graphics2D g2, ArrayList arcList, Rectangle2D pieArea,
                                    int depth, List sectionKeys, PieDataset dataset,
                                    PlotRenderingInfo info) {
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    int categoryCount = arcList.size();

    Arc2D upperArc;
    for (int sectionIndex = 0; sectionIndex < categoryCount; sectionIndex++) {
        Arc2D.Double arc = (Arc2D.Double) arcList.get(sectionIndex);
        if (arc == null) {
            continue;
        }
        
        upperArc = new Arc2D.Double(arcX, arcY, pieArea.getWidth(),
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

        // Add a tooltip for the section
        if (info != null && info.getOwner() != null) {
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
                PieSectionEntity entity = new PieSectionEntity(upperArc, dataset,
                        getPieIndex(), sectionIndex, currentKey, tip, url);
                entities.add(entity);
            }
        }
    }
}

private void drawPieLabels(Graphics2D g2, PieDataset dataset, Rectangle2D pieArea,
                          int depth, Rectangle2D originalPlotArea, PiePlotState state) {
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
}