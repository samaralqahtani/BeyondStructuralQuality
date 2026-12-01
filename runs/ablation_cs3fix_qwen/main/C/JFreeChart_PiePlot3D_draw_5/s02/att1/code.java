public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Adjust for insets and initialize basic drawing state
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
    PiePlotState state = calculatePlotState(g2, plotArea, info);
    Rectangle2D pieArea = state.getPieArea();
    
    // Get dataset and validate
    PieDataset dataset = getDataset();
    if (DatasetUtilities.isEmptyOrNull(dataset)) {
        handleEmptyDataset(g2, plotArea, savedClip);
        return;
    }

    // Check for too many elements
    if (dataset.getKeys().size() > plotArea.getWidth()) {
        drawTooManyElementsMessage(g2, plotArea);
        return;
    }

    // Prepare arc calculations
    double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
    ArrayList arcList = createArcList(dataset, pieArea, totalValue);
    
    if (arcList.isEmpty()) {
        return;
    }

    // Draw the 3D pie chart components
    draw3DPieComponents(g2, pieArea, arcList, dataset, state);

    // Restore graphics state
    g2.setClip(savedClip);
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 
            getForegroundAlpha()));
    
    drawOutline(g2, originalPlotArea);
}

private PiePlotState calculatePlotState(Graphics2D g2, Rectangle2D plotArea, 
                                       PlotRenderingInfo info) {
    // adjust the plot area by the interior spacing value
    double gapPercent = getInteriorGap();
    double labelPercent = 0.0;
    if (getLabelGenerator() != null) {
        labelPercent = getLabelGap() + getMaximumLabelWidth();
    }
    double gapHorizontal = plotArea.getWidth() * (gapPercent
            + labelPercent) * 2.0;
    double gapVertical = plotArea.getHeight() * gapPercent * 2.0;

    if (DEBUG_DRAW_INTERIOR) {
        double hGap = plotArea.getWidth() * getInteriorGap();
        double vGap = plotArea.getHeight() * getInteriorGap();
        double igx1 = plotArea.getX() + hGap;
        double igx2 = plotArea.getMaxX() - hGap;
        double igy1 = plotArea.getY() + vGap;
        double igy2 = plotArea.getMaxY() - vGap;
        g2.setPaint(Color.lightGray);
        g2.draw(new Rectangle2D.Double(igx1, igy1, igx2 - igx1,
                igy2 - igy1));
    }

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

    if (DEBUG_DRAW_LINK_AREA) {
        g2.setPaint(Color.blue);
        g2.draw(linkAreaXX);
        g2.setPaint(Color.yellow);
        g2.draw(new Ellipse2D.Double(linkAreaXX.getX(), linkAreaXX.getY(),
                linkAreaXX.getWidth(), linkAreaXX.getHeight()));
    }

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

private ArrayList createArcList(PieDataset dataset, Rectangle2D pieArea, 
                               double totalValue) {
    ArrayList arcList = new ArrayList();
    List sectionKeys = dataset.getKeys();
    double runningTotal = 0;
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    
    if (depth < 0) {
        return arcList;  // if depth is negative don't draw anything
    }
    
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    Iterator iterator = sectionKeys.iterator();
    while (iterator.hasNext()) {
        Comparable currentKey = (Comparable) iterator.next();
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
                * 360) / totalValue;
        if (Math.abs(angle2 - angle1) > getMinimumArcAngleToDraw()) {
            arcList.add(new Arc2D.Double(arcX, arcY + depth,
                    pieArea.getWidth(), pieArea.getHeight() - depth,
                    angle1, angle2 - angle1, Arc2D.PIE));
        }
        else {
            arcList.add(null);
        }
        runningTotal += value;
    }
    
    return arcList;
}

private void draw3DPieComponents(Graphics2D g2, Rectangle2D pieArea, 
                                 ArrayList arcList, PieDataset dataset,
                                 PiePlotState state) {
    int depth = (int) (pieArea.getHeight() * this.depthFactor);
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    
    // Create geometric shapes for 3D effect
    Ellipse2D top = new Ellipse2D.Double(pieArea.getX(), pieArea.getY(),
            pieArea.getWidth(), pieArea.getHeight() - depth);
    Ellipse2D bottom = new Ellipse2D.Double(pieArea.getX(), pieArea.getY()
            + depth, pieArea.getWidth(), pieArea.getHeight() - depth);
    
    Rectangle2D lower = new Rectangle2D.Double(top.getX(),
            top.getCenterY(), pieArea.getWidth(), bottom.getMaxY()
            - top.getCenterY());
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

    // Draw bottom arcs and sides
    drawBottomArcsAndSides(g2, arcList, pieArea, depth, front, back);
    
    // Draw front and back sides
    drawFrontAndBackSides(g2, arcList, pieArea, front, back);
    
    // Draw top sections
    drawTopSections(g2, arcList, dataset, pieArea, depth, state);
}

private void drawBottomArcsAndSides(Graphics2D g2, ArrayList arcList, 
                                   Rectangle2D pieArea, int depth,
                                   Area front, Area back) {
    Arc2D.Double arc;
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
        int[] xs = new int[] {(int) arc.getCenterX(), (int) arc.getCenterX(),
                (int) p1.getX(), (int) p1.getX()};
        int[] ys = new int[] {(int) arc.getCenterY(), (int) arc.getCenterY()
                - depth, (int) p1.getY() - depth, (int) p1.getY()};
        Polygon polygon = new Polygon(xs, ys, 4);
        g2.setPaint(java.awt.Color.lightGray);
        g2.fill(polygon);
        g2.setPaint(outlinePaint);
        g2.setStroke(outlineStroke);
        g2.draw(polygon);
        g2.setPaint(paint);
    }

    g2.setPaint(Color.gray);
    g2.fill(back);
    g2.fill(front);
}

private void drawFrontAndBackSides(Graphics2D g2, ArrayList arcList,
                                  Rectangle2D pieArea, Area front, Area back) {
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
            drawSide(g2, pieArea, segment, front, back, paint,
                    outlinePaint, outlineStroke, false, true);
        }
        cat++;
    }

    // cycle through again drawing only the sides at the front...
    cat = 0;
    iterator = arcList.iterator();
    while (iterator.hasNext()) {
        Arc2D segment = (Arc2D) iterator.next();
        if (segment != null) {
            Comparable key = getSectionKey(cat);
            Paint paint = lookupSectionPaint(key);
            Paint outlinePaint = lookupSectionOutlinePaint(key);
            Stroke outlineStroke = lookupSectionOutlineStroke(key);
            drawSide(g2, pieArea, segment, front, back, paint,
                    outlinePaint, outlineStroke, true, false);
        }
        cat++;
    }
}

private void drawTopSections(Graphics2D g2, ArrayList arcList, 
                            PieDataset dataset, Rectangle2D pieArea, 
                            int depth, PiePlotState state) {
    double arcX = pieArea.getX();
    double arcY = pieArea.getY();
    List sectionKeys = dataset.getKeys();
    
    Arc2D upperArc;
    int categoryCount = arcList.size();
    for (int sectionIndex = 0; sectionIndex < categoryCount;
             sectionIndex++) {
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

       // add a tooltip for the section...
        PlotRenderingInfo info = state.getInfo();
        if (info != null) {
            EntityCollection entities
                    = info.getOwner().getEntityCollection();
            if (entities != null) {
                String tip = null;
                PieToolTipGenerator tipster = getToolTipGenerator();
                if (tipster != null) {
                    // @mgs: using the method's return value was missing
                    tip = tipster.generateToolTip(dataset, currentKey);
                }
                String url = null;
                if (getURLGenerator() != null) {
                    url = getURLGenerator().generateURL(dataset, currentKey,
                            getPieIndex());
                }
                PieSectionEntity entity = new PieSectionEntity(
                        upperArc, dataset, getPieIndex(), sectionIndex,
                        currentKey, tip, url);
                entities.add(entity);
            }
        }
    }
    
    // Draw labels
    Rectangle2D originalPlotArea = state.getInfo().getPlotArea();
    Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
            originalPlotArea.getX(), originalPlotArea.getY(),
            originalPlotArea.getWidth(), originalPlotArea.getHeight()
            - depth);
            
    if (getSimpleLabels()) {
        drawSimpleLabels(g2, sectionKeys, 
                DatasetUtilities.calculatePieDatasetTotal(dataset), 
                adjustedPlotArea, state.getLinkArea(), state);
    }
    else {
        drawLabels(g2, sectionKeys, 
                DatasetUtilities.calculatePieDatasetTotal(dataset), 
                adjustedPlotArea, state.getLinkArea(), state);
    }
}

private void handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, 
                                Shape savedClip) {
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

    g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth()
            - stringWidth) / 2), (int) (plotArea.getY()
            + (plotArea.getHeight() / 2)));
}