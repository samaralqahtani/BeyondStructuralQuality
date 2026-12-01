public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    // Setup for collecting optional entity info...
    EntityCollection entities = setupEntities(info);
    
    // Turn off anti-aliasing when filling rectangles
    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_OFF);

    try {
        // Get the data points
        ProcessedData processedData = processData(data);
        
        // Setup axis inversion flags
        boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
        boolean horizInverted = isHorizontalAxisInverted(horizontalAxis);
        
        // Initialize tracking variables
        TrackingVariables trackingVars = new TrackingVariables();
        int iMax = processedData.xIndex[processedData.xIndex.length - 1];
        
        // Process each data point
        for (int k = 0; k < processedData.x.length; k++) {
            processDataRow(g2, dataArea, plot, horizontalAxis, verticalAxis, 
                          colorBar, data, entities, crosshairState,
                          processedData, vertInverted, horizInverted, 
                          trackingVars, iMax, k);
        }
    } finally {
        // Restore original anti-aliasing setting
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
    }
}

private EntityCollection setupEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private ProcessedData processData(ContourDataset data) {
    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();

    double[] x = new double[xNumber.length];
    double[] y = new double[yNumber.length];

    for (int i = 0; i < x.length; i++) {
        x[i] = xNumber[i].doubleValue();
        y[i] = yNumber[i].doubleValue();
    }

    return new ProcessedData(x, y, zNumber, data.indexX(), data.getXIndices());
}

private boolean isHorizontalAxisInverted(ValueAxis horizontalAxis) {
    if (horizontalAxis instanceof NumberAxis) {
        return ((NumberAxis) horizontalAxis).isInverted();
    }
    return false;
}

private void processDataRow(Graphics2D g2, Rectangle2D dataArea, 
                           ContourPlot plot, ValueAxis horizontalAxis, 
                           ValueAxis verticalAxis, ColorBar colorBar, 
                           ContourDataset data, EntityCollection entities,
                           CrosshairState crosshairState, 
                           ProcessedData processedData, boolean vertInverted, 
                           boolean horizInverted, TrackingVariables vars, 
                           int iMax, int k) {
    
    int i = processedData.xIndex[k];
    
    // Calculate horizontal transformations
    calculateHorizontalTransformations(dataArea, horizontalAxis, 
                                      processedData, vars, i, iMax, k, 
                                      horizInverted);
    
    // Calculate vertical transformations
    calculateVerticalTransformations(dataArea, verticalAxis, 
                                    processedData, vars, k);
    
    // Create and draw rectangle
    Rectangle2D.Double rect = createRectangle(vars);
    drawRectangle(g2, colorBar, processedData.zNumber[k], rect);
    
    // Handle entities and crosshairs
    handleEntities(entities, data, k, rect);
    updateCrosshairs(crosshairState, plot, processedData.x[k], 
                    processedData.y[k], vars.transX, vars.transY);
}

private void calculateHorizontalTransformations(Rectangle2D dataArea, 
                                               ValueAxis horizontalAxis, 
                                               ProcessedData processedData, 
                                               TrackingVariables vars, 
                                               int i, int iMax, int k, 
                                               boolean horizInverted) {
    if (processedData.indexX[i] == k) { // This is a new column
        handleNewColumn(dataArea, horizontalAxis, processedData, vars, i, iMax, k);
    } else if ((i < processedData.indexX.length - 1 && 
                processedData.indexX[i + 1] - 1 == k) || 
               k == processedData.x.length - 1) {
        // End of column
        vars.transX = horizontalAxis.valueToJava2D(processedData.x[k], dataArea,
                RectangleEdge.BOTTOM);
        // Previous calculations remain the same for end of column
    } else {
        vars.transX = horizontalAxis.valueToJava2D(processedData.x[k], dataArea,
                RectangleEdge.BOTTOM);
        vars.transXp1 = horizontalAxis.valueToJava2D(processedData.x[processedData.indexX[i + 1]],
                dataArea, RectangleEdge.BOTTOM);
        vars.transDXm1 = vars.transDXp1;
        vars.transDXp1 = Math.abs(0.5 * (vars.transX - vars.transXp1));
    }

    if (horizInverted) {
        vars.transX -= vars.transDXp1;
    } else {
        vars.transX -= vars.transDXm1;
    }

    vars.transDX = vars.transDXm1 + vars.transDXp1;
}

private void handleNewColumn(Rectangle2D dataArea, ValueAxis horizontalAxis, 
                            ProcessedData processedData, TrackingVariables vars, 
                            int i, int iMax, int k) {
    if (i == 0) {
        vars.transX = horizontalAxis.valueToJava2D(processedData.x[k], dataArea,
                RectangleEdge.BOTTOM);
        vars.transXm1 = vars.transX;
        vars.transXp1 = horizontalAxis.valueToJava2D(
                processedData.x[processedData.indexX[i + 1]], dataArea, 
                RectangleEdge.BOTTOM);
        vars.transDXm1 = Math.abs(0.5 * (vars.transX - vars.transXm1));
        vars.transDXp1 = Math.abs(0.5 * (vars.transX - vars.transXp1));
    } else if (i == iMax) {
        vars.transX = horizontalAxis.valueToJava2D(processedData.x[k], dataArea,
                RectangleEdge.BOTTOM);
        vars.transXm1 = horizontalAxis.valueToJava2D(processedData.x[processedData.indexX[i - 1]],
                dataArea, RectangleEdge.BOTTOM);
        vars.transXp1 = vars.transX;
        vars.transDXm1 = Math.abs(0.5 * (vars.transX - vars.transXm1));
        vars.transDXp1 = Math.abs(0.5 * (vars.transX - vars.transXp1));
    } else {
        vars.transX = horizontalAxis.valueToJava2D(processedData.x[k], dataArea,
                RectangleEdge.BOTTOM);
        vars.transXp1 = horizontalAxis.valueToJava2D(processedData.x[processedData.indexX[i + 1]],
                dataArea, RectangleEdge.BOTTOM);
        vars.transDXm1 = vars.transDXp1;
        vars.transDXp1 = Math.abs(0.5 * (vars.transX - vars.transXp1));
    }
}

private void calculateVerticalTransformations(Rectangle2D dataArea, 
                                             ValueAxis verticalAxis, 
                                             ProcessedData processedData, 
                                             TrackingVariables vars, int k) {
    vars.transY = verticalAxis.valueToJava2D(processedData.y[k], dataArea,
            RectangleEdge.LEFT);
            
    if (processedData.indexX[processedData.xIndex[processedData.xIndex.length - 1]] == k && 
        k == processedData.y.length - 1) {
        // Special case for last element
        vars.transYm1 = vars.transY;
        vars.transYp1 = vars.transY;
        vars.transDYm1 = Math.abs(0.5 * (vars.transY - vars.transYm1));
        vars.transDYp1 = Math.abs(0.5 * (vars.transY - vars.transYp1));
    } else if (k + 1 == processedData.y.length) {
        // Skip processing for last element
        return;
    } else {
        vars.transYp1 = verticalAxis.valueToJava2D(processedData.y[k + 1], dataArea,
                RectangleEdge.LEFT);
        vars.transDYm1 = Math.abs(0.5 * (vars.transY - vars.transYm1));
        vars.transDYp1 = Math.abs(0.5 * (vars.transY - vars.transYp1));
    }

    if (((NumberAxis) verticalAxis).isInverted()) {
        vars.transY -= vars.transDYm1;
    } else {
        vars.transY -= vars.transDYp1;
    }

    vars.transDY = vars.transDYm1 + vars.transDYp1;
}

private Rectangle2D.Double createRectangle(TrackingVariables vars) {
    return new Rectangle2D.Double(vars.transX, vars.transY, vars.transDX, vars.transDY);
}

private void drawRectangle(Graphics2D g2, ColorBar colorBar, Number zValue, 
                          Rectangle2D.Double rect) {
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }
}

private void handleEntities(EntityCollection entities, ContourDataset data, 
                           int index, Rectangle2D.Double rect) {
    if (entities != null) {
        String tip = "";
        if (getToolTipGenerator() != null) {
            tip = this.toolTipGenerator.generateToolTip(data, index);
        }
        String url = null;
        ContourEntity entity = new ContourEntity(
                (Rectangle2D.Double) rect.clone(), tip, url);
        entity.setIndex(index);
        entities.add(entity);
    }
}

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot, 
                             double x, double y, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            // Both axes
            crosshairState.updateCrosshairPoint(x, y, transX, transY, 
                                               PlotOrientation.VERTICAL);
        } else {
            // Just the horizontal axis
            crosshairState.updateCrosshairX(transX);
        }
    } else {
        if (plot.isRangeCrosshairLockedOnData()) {
            // Just the vertical axis
            crosshairState.updateCrosshairY(transY);
        }
    }
}

// Helper classes to encapsulate data
private static class ProcessedData {
    final double[] x;
    final double[] y;
    final Number[] zNumber;
    final int[] xIndex;
    final int[] indexX;
    
    ProcessedData(double[] x, double[] y, Number[] zNumber, int[] xIndex, int[] indexX) {
        this.x = x;
        this.y = y;
        this.zNumber = zNumber;
        this.xIndex = xIndex;
        this.indexX = indexX;
    }
}

private static class TrackingVariables {
    double transX = 0.0;
    double transXm1 = 0.0;
    double transXp1 = 0.0;
    double transDXm1 = 0.0;
    double transDXp1 = 0.0;
    double transDX = 0.0;
    double transY = 0.0;
    double transYm1 = 0.0;
    double transYp1 = 0.0;
    double transDYm1 = 0.0;
    double transDYp1 = 0.0;
    double transDY = 0.0;
}