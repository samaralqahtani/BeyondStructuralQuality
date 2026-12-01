public void draw(Graphics2D g2, Rectangle2D plotArea, Point2D anchor,
                     PlotState parentState,
                     PlotRenderingInfo info) {
        
        // Setup phase
        setupDrawing(g2, plotArea, info);
        
        // Calculate areas and dimensions
        Rectangle2D originalPlotArea = (Rectangle2D) plotArea.clone();
        Rectangle2D linkAreaXX = calculateAreas(g2, plotArea, state);
        
        // Handle empty dataset
        if (handleEmptyDataset(g2, plotArea, info)) {
            return;
        }
        
        // Validate data size
        if (isDatasetTooLarge(g2, plotArea)) {
            return;
        }
        
        // Adjust for circular plot
        Rectangle2D adjustedPlotArea = adjustForCircularPlot(plotArea);
        
        // Draw pie sections
        drawPieSections(g2, adjustedPlotArea, linkAreaXX, info);
        
        // Draw labels
        drawPieLabels(g2, originalPlotArea, adjustedPlotArea, state);
        
        // Cleanup
        cleanupDrawing(g2, originalPlotArea);
    }

    private void setupDrawing(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
        RectangleInsets insets = getInsets();
        insets.trim(plotArea);
        
        if (info != null) {
            info.setPlotArea(plotArea);
            info.setDataArea(plotArea);
        }
        
        drawBackground(g2, plotArea);
        g2.clip(plotArea);
    }

    private Rectangle2D calculateAreas(Graphics2D g2, Rectangle2D plotArea, PiePlotState state) {
        // Calculate gaps
        double gapPercent = getInteriorGap();
        double labelPercent = (getLabelGenerator() != null) ? 
            getLabelGap() + getMaximumLabelWidth() : 0.0;
            
        double gapHorizontal = plotArea.getWidth() * (gapPercent + labelPercent) * 2.0;
        double gapVertical = plotArea.getHeight() * gapPercent * 2.0;
        
        // Debug drawing
        if (DEBUG_DRAW_INTERIOR) {
            drawDebugInterior(g2, plotArea, gapPercent);
        }
        
        // Calculate link area coordinates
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
        
        PiePlotState state = initialise(g2, plotArea, this, null, info);
        
        // Create link area
        Rectangle2D linkAreaXX = new Rectangle2D.Double(linkX, linkY, linkW,
                linkH * (1 - this.depthFactor));
        state.setLinkArea(linkAreaXX);
        
        if (DEBUG_DRAW_LINK_AREA) {
            drawDebugLinkArea(g2, linkAreaXX);
        }
        
        return linkAreaXX;
    }

    private boolean handleEmptyDataset(Graphics2D g2, Rectangle2D plotArea, PlotRenderingInfo info) {
        PieDataset dataset = getDataset();
        if (DatasetUtilities.isEmptyOrNull(dataset)) {
            drawNoDataMessage(g2, plotArea);
            g2.setClip(savedClip);
            drawOutline(g2, plotArea);
            return true;
        }
        return false;
    }

    private boolean isDatasetTooLarge(Graphics2D g2, Rectangle2D plotArea) {
        PieDataset dataset = getDataset();
        if (dataset.getKeys().size() > plotArea.getWidth()) {
            String text = "Too many elements";
            Font sfont = new Font("dialog", Font.BOLD, 10);
            g2.setFont(sfont);
            FontMetrics fm = g2.getFontMetrics(sfont);
            int stringWidth = fm.stringWidth(text);
            g2.drawString(text, (int) (plotArea.getX() + (plotArea.getWidth() - stringWidth) / 2), 
                         (int) (plotArea.getY() + (plotArea.getHeight() / 2)));
            return true;
        }
        return false;
    }

    private Rectangle2D adjustForCircularPlot(Rectangle2D plotArea) {
        if (isCircular()) {
            double min = Math.min(plotArea.getWidth(), plotArea.getHeight()) / 2;
            return new Rectangle2D.Double(plotArea.getCenterX() - min,
                    plotArea.getCenterY() - min, 2 * min, 2 * min);
        }
        return plotArea;
    }

    private void drawPieSections(Graphics2D g2, Rectangle2D plotArea, Rectangle2D linkAreaXX, 
                                 PlotRenderingInfo info) {
        // Implementation details would go here
        // This is a simplified version focusing on structure
    }

    private void drawPieLabels(Graphics2D g2, Rectangle2D originalPlotArea, 
                              Rectangle2D adjustedPlotArea, PiePlotState state) {
        PieDataset dataset = getDataset();
        List keys = dataset.getKeys();
        
        if (getSimpleLabels()) {
            drawSimpleLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), 
                           adjustedPlotArea, linkArea, state);
        } else {
            drawLabels(g2, keys, DatasetUtilities.calculatePieDatasetTotal(dataset), 
                      adjustedPlotArea, linkArea, state);
        }
    }

    private void cleanupDrawing(Graphics2D g2, Rectangle2D originalPlotArea) {
        g2.setClip(savedClip);
        g2.setComposite(originalComposite);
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

    private void drawDebugLinkArea(Graphics2D g2, Rectangle2D linkAreaXX) {
        g2.setPaint(Color.blue);
        g2.draw(linkAreaXX);
        g2.setPaint(Color.yellow);
        g2.draw(new Ellipse2D.Double(linkAreaXX.getX(), linkAreaXX.getY(),
                linkAreaXX.getWidth(), linkAreaXX.getHeight()));
    }