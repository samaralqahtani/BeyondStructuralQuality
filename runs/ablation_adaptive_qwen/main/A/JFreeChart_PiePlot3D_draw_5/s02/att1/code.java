public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                     PlotState parentState,
                     PlotRenderingInfo info) {
        
        // Setup and initialization
        Rectangle2D originalPlotArea = setupPlotArea(g2, plotArea, info);
        Shape savedClip = g2.getClip();
        
        try {
            g2.clip(plotArea);
            
            // Calculate areas and state
            AreaCalculations calculations = calculateAreas(plotArea);
            PiePlotState state = initialise(g2, plotArea, this, null, info);
            setupState(state, calculations);
            
            // Handle empty dataset
            if (handleEmptyDataset(g2, plotArea, getDataset())) {
                return;
            }
            
            // Validate data and prepare drawing
            if (!validateDataForDrawing(g2, plotArea, getDataset())) {
                return;
            }
            
            // Draw pie sections
            drawPieSections(g2, state, calculations, getDataset());
            
            // Draw labels
            drawPieLabels(g2, state, originalPlotArea, calculations.depth);
            
        } finally {
            // Cleanup
            g2.setClip(savedClip);
            drawOutline(g2, originalPlotArea);
        }
    }

    private Rectangle2D setupPlotArea(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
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

    private AreaCalculations calculateAreas(Rectangle2D plotArea) {
        AreaCalculations calc = new AreaCalculations();
        
        // Calculate gaps
        double gapPercent = getInteriorGap();
        double labelPercent = (getLabelGenerator() != null) ? 
            getLabelGap() + getMaximumLabelWidth() : 0.0;
        calc.gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
        calc.gapVertical = plotArea.getHeight() * gapPercent * 2.0;
        
        // Calculate link area
        calc.linkX = plotArea.getX() + calc.gapHorizontal / 2;
        calc.linkY = plotArea.getY() + calc.gapVertical / 2;
        calc.linkW = plotArea.getWidth() - calc.gapHorizontal;
        calc.linkH = plotArea.getHeight() - calc.gapVertical;
        
        // Adjust for circular plot
        if (isCircular()) {
            double min = Math.min(calc.linkW, calc.linkH) / 2;
            calc.linkX = (calc.linkX + calc.linkX + calc.linkW) / 2 - min;
            calc.linkY = (calc.linkY + calc.linkY + calc.linkH) / 2 - min;
            calc.linkW = 2 * min;
            calc.linkH = 2 * min;
        }
        
        // Calculate explode and pie areas
        double hh = calc.linkW * getLabelLinkMargin();
        double vv = calc.linkH * getLabelLinkMargin();
        calc.explodeArea = new Rectangle2D.Double(calc.linkX + hh / 2.0,
                calc.linkY + vv / 2.0, calc.linkW - hh, calc.linkH - vv);
        
        double maximumExplodePercent = getMaximumExplodePercent();
        double percent = maximumExplodePercent / (1.0 + maximumExplodePercent);
        double h1 = calc.explodeArea.getWidth() * percent;
        double v1 = calc.explodeArea.getHeight() * percent;
        calc.pieArea = new Rectangle2D.Double(calc.explodeArea.getX() + h1 / 2.0,
                calc.explodeArea.getY() + v1 / 2.0,
                calc.explodeArea.getWidth() - h1, calc.explodeArea.getHeight() - v1);
        
        calc.depth = (int) (calc.pieArea.getHeight() * this.depthFactor);
        
        return calc;
    }

    private void setupState(PiePlotState state, AreaCalculations calculations) {
        Rectangle2D linkArea = new Rectangle2D.Double(calculations.linkX, calculations.linkY, 
                calculations.linkW, calculations.linkH - calculations.depth);
        state.setLinkArea(linkArea);
        state.setExplodedPieArea(calculations.explodeArea);
        state.setPieArea(calculations.pieArea);
        state.setPieCenterX(calculations.pieArea.getCenterX());
        state.setPieCenterY(calculations.pieArea.getCenterY() - calculations.depth / 2.0);
        state.setPieWRadius(calculations.pieArea.getWidth() / 2.0);
        state.setPieHRadius((calculations.pieArea.getHeight() - calculations.depth) / 2.0);
    }

    private boolean handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, PieDataset dataset) {
        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(g2, plotArea);
            return true;
        }
        return false;
    }

    private boolean validateDataForDrawing(Graphics2D g2, Rectangle2D plotArea, PieDataset dataset) {
        if (dataset.getKeys().size() > plotArea.getWidth()) {
            String text = "Too many elements";
            Font sfont = new Font("dialog", Font.BOLD, 10);
            g2.setFont(sfont);
            FontMetrics fm = g2.getFontMetrics(sfont);
            int stringWidth = fm.stringWidth(text);
            g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), 
                         (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
            return false;
        }
        return true;
    }

    private void drawPieSections(Graphics2D g2, PiePlotState state, 
                                 AreaCalculations calculations, PieDataset dataset) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
        
        try {
            if (calculations.depth < 0) return;
            
            // Create arcs
            List<Arc2D.Double> arcList = createArcs(dataset, calculations);
            
            // Draw 3D effect components
            draw3DEffect(g2, calculations, arcList, dataset);
            
            // Draw top sections
            drawTopSections(g2, calculations, arcList, dataset);
            
        } finally {
            g2.setComposite(originalComposite);
        }
    }

    private List<Arc2D.Double> createArcs(PieDataset dataset, AreaCalculations calculations) {
        List<Arc2D.Double> arcList = new ArrayList<>();
        double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
        double runningTotal = 0;
        double arcX = calculations.pieArea.getX();
        double arcY = calculations.pieArea.getY();
        
        for (Object keyObj : dataset.getKeys()) {
            Comparable key = (Comparable) keyObj;
            Number dataValue = dataset.getValue(key);
            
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
                arcList.add(new Arc2D.Double(arcX, arcY + calculations.depth,
                        calculations.pieArea.getWidth(), 
                        calculations.pieArea.getHeight() - calculations.depth,
                        angle1, angle2 - angle1, Arc2D.PIE));
            } else {
                arcList.add(null);
            }
            runningTotal += value;
        }
        
        return arcList;
    }

    private void draw3DEffect(Graphics2D g2, AreaCalculations calculations, 
                             List<Arc2D.Double> arcList, PieDataset dataset) {
        // Create geometric shapes for 3D effect
        Ellipse2D top = new Ellipse2D.Double(calculations.pieArea.getX(), 
                calculations.pieArea.getY(), calculations.pieArea.getWidth(), 
                calculations.pieArea.getHeight() - calculations.depth);
        
        Ellipse2D bottom = new Ellipse2D.Double(calculations.pieArea.getX(), 
                calculations.pieArea.getY() + calculations.depth, 
                calculations.pieArea.getWidth(), 
                calculations.pieArea.getHeight() - calculations.depth);
        
        Rectangle2D lower = new Rectangle2D.Double(top.getX(), top.getCenterY(), 
                calculations.pieArea.getWidth(), bottom.getMaxY() - top.getCenterY());
        
        Rectangle2D upper = new Rectangle2D.Double(calculations.pieArea.getX(), top.getY(),
                calculations.pieArea.getWidth(), bottom.getCenterY() - top.getY());
        
        // Build areas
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
        
        // Draw bottom sections
        drawBottomSections(g2, arcList, calculations.arcX, calculations.arcY, 
                           calculations.depth, calculations.pieArea, dataset);
        
        // Draw sides
        drawSideSections(g2, arcList, calculations.pieArea, front, back, dataset);
        
        // Fill remaining areas
        g2.setPaint(Color.gray);
        g2.fill(back);
        g2.fill(front);
    }

    private void drawBottomSections(Graphics2D g2, List<Arc2D.Double> arcList, 
                                   double arcX, double arcY, double depth, 
                                   Rectangle2D pieArea, PieDataset dataset) {
        int categoryCount = arcList.size();
        for (int categoryIndex = 0; categoryIndex < categoryCount; categoryIndex++) {
            Arc2D.Double arc = arcList.get(categoryIndex);
            if (arc == null) continue;
            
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
            g2.setPaint(paint);
        }
    }

    private void drawSideSections(Graphics2D g2, List<Arc2D.Double> arcList, 
                                 Rectangle2D pieArea, Area front, Area back, 
                                 PieDataset dataset) {
        // Draw back sides
        int cat = 0;
        for (Arc2D.Double arc : arcList) {
            if (arc != null) {
                Comparable key = getSectionKey(cat);
                Paint paint = lookupSectionPaint(key);
                Paint outlinePaint = lookupSectionOutlinePaint(key);
                Stroke outlineStroke = lookupSectionOutlineStroke(key);
                drawSide(g2, pieArea, arc, front, back, paint, outlinePaint, 
                        outlineStroke, false, true);
            }
            cat++;
        }
        
        // Draw front sides
        cat = 0;
        for (Arc2D.Double arc : arcList) {
            if (arc != null) {
                Comparable key = getSectionKey(cat);
                Paint paint = lookupSectionPaint(key);
                Paint outlinePaint = lookupSectionOutlinePaint(key);
                Stroke outlineStroke = lookupSectionOutlineStroke(key);
                drawSide(g2, pieArea, arc, front, back, paint, outlinePaint, 
                        outlineStroke, true, false);
            }
            cat++;
        }
    }

    private void drawTopSections(Graphics2D g2, AreaCalculations calculations,
                                List<Arc2D.Double> arcList, PieDataset dataset) {
        double arcX = calculations.arcX;
        double arcY = calculations.arcY;
        double depth = calculations.depth;
        Rectangle2D pieArea = calculations.pieArea;
        
        int categoryCount = arcList.size();
        for (int sectionIndex = 0; sectionIndex < categoryCount; sectionIndex++) {
            Arc2D.Double arc = arcList.get(sectionIndex);
            if (arc == null) continue;
            
            Arc2D upperArc = new Arc2D.Double(arcX, arcY, pieArea.getWidth(),
                    pieArea.getHeight() - depth, arc.getAngleStart(),
                    arc.getAngleExtent(), Arc2D.PIE);
            
            Comparable currentKey = (Comparable) dataset.getKeys().get(sectionIndex);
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

    private void drawPieLabels(Graphics2D g2, PiePlotState state, 
                              Rectangle2D originalPlotArea, double depth) {
        PieDataset dataset = getDataset();
        List keys = dataset.getKeys();
        double totalValue = DatasetUtilities.calculatePieDatasetTotal(dataset);
        
        Rectangle2D adjustedPlotArea = new Rectangle2D.Double(
                originalPlotArea.getX(), originalPlotArea.getY(),
                originalPlotArea.getWidth(), originalPlotArea.getHeight() - depth);
        
        if (getSimpleLabels()) {
            drawSimpleLabels(g2, keys, totalValue, adjustedPlotArea,
                    state.getLinkArea(), state);
        } else {
            drawLabels(g2, keys, totalValue, adjustedPlotArea, 
                      state.getLinkArea(), state);
        }
    }

    // Helper class to hold calculation results
    private static class AreaCalculations {
        double gapHorizontal;
        double gapVertical;
        double linkX;
        double linkY;
        double linkW;
        double linkH;
        double arcX;
        double arcY;
        double depth;
        Rectangle2D explodeArea;
        Rectangle2D pieArea;
    }