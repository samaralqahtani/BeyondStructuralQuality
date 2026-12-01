public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    // Setup for collecting optional entity info
    EntityCollection entities = setupEntityCollection(info);
    
    // Turn off anti-aliasing for better performance when filling rectangles
    Object originalAntiAliasSetting = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

    try {
        // Get and convert data points
        DataPoints points = convertDataPoints(data);
        
        // Setup axis inversion flags
        boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
        boolean horizInverted = isHorizontalAxisInverted(horizontalAxis);
        
        // Initialize rectangle for rendering
        Rectangle2D.Double rect = new Rectangle2D.Double();
        
        // Initialize transformation variables
        TransformationState transformState = new TransformationState();
        int[] xIndex = data.indexX();
        int[] indexX = data.getXIndices();
        int iMax = xIndex[xIndex.length - 1];
        
        // Process each data point
        for (int k = 0; k < points.x.length; k++) {
            int i = xIndex[k];
            
            // Update transformation state based on position
            updateTransformationState(transformState, k, i, iMax, indexX, 
                                     points, horizontalAxis, verticalAxis, 
                                     dataArea, horizInverted, vertInverted);
            
            // Render the current point
            renderPoint(g2, rect, transformState, points, k, colorBar);
            
            // Handle entity creation
            handleEntityCreation(entities, rect, data, k);
            
            // Update crosshairs
            updateCrosshairs(crosshairState, plot, points, k, transformState);
        }
    } finally {
        // Restore original anti-aliasing setting
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, originalAntiAliasSetting);
    }
}

private EntityCollection setupEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private DataPoints convertDataPoints(ContourDataset data) {
    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();
    
    double[] x = new double[xNumber.length];
    double[] y = new double[yNumber.length];
    
    for (int i = 0; i < x.length; i++) {
        x[i] = xNumber[i].doubleValue();
        y[i] = yNumber[i].doubleValue();
    }
    
    return new DataPoints(x, y, zNumber);
}

private boolean isHorizontalAxisInverted(ValueAxis horizontalAxis) {
    if (horizontalAxis instanceof NumberAxis) {
        return ((NumberAxis) horizontalAxis).isInverted();
    }
    return false;
}

private void updateTransformationState(TransformationState state, 
                                       int k, int i, int iMax, int[] indexX,
                                       DataPoints points,
                                       ValueAxis horizontalAxis,
                                       ValueAxis verticalAxis,
                                       Rectangle2D dataArea,
                                       boolean horizInverted,
                                       boolean vertInverted) {
    
    if (indexX[i] == k) { // This is a new column
        updateColumnStart(state, k, i, iMax, indexX, points, horizontalAxis, 
                         verticalAxis, dataArea, horizInverted);
    } else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == points.x.length - 1) {
        // End of column
        updateColumnEnd(state, k, points, verticalAxis, dataArea);
    } else {
        // Middle of column
        updateColumnMiddle(state, k, points, verticalAxis, dataArea);
    }
    
    // Apply vertical inversion
    if (vertInverted) {
        state.transY -= state.transDYm1;
    } else {
        state.transY -= state.transDYp1;
    }
    
    state.transDY = state.transDYm1 + state.transDYp1;
}

private void updateColumnStart(TransformationState state, int k, int i, int iMax, 
                              int[] indexX, DataPoints points,
                              ValueAxis horizontalAxis, ValueAxis verticalAxis,
                              Rectangle2D dataArea, boolean horizInverted) {
    
    if (i == 0) {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea, RectangleEdge.BOTTOM);
        state.transXm1 = state.transX;
        state.transXp1 = horizontalAxis.valueToJava2D(points.x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        state.transDXm1 = Math.abs(0.5 * (state.transX - state.transXm1));
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    } else if (i == iMax) {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea, RectangleEdge.BOTTOM);
        state.transXm1 = horizontalAxis.valueToJava2D(points.x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        state.transXp1 = state.transX;
        state.transDXm1 = Math.abs(0.5 * (state.transX - state.transXm1));
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    } else {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea, RectangleEdge.BOTTOM);
        state.transXp1 = horizontalAxis.valueToJava2D(points.x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        state.transDXm1 = state.transDXp1;
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    }

    // Apply horizontal inversion
    if (horizInverted) {
        state.transX -= state.transDXp1;
    } else {
        state.transX -= state.transDXm1;
    }
    
    state.transDX = state.transDXm1 + state.transDXp1;

    state.transY = verticalAxis.valueToJava2D(points.y[k], dataArea, RectangleEdge.LEFT);
    state.transYm1 = state.transY;
    
    if (k + 1 < points.y.length) {
        state.transYp1 = verticalAxis.valueToJava2D(points.y[k + 1], dataArea, RectangleEdge.LEFT);
        state.transDYm1 = Math.abs(0.5 * (state.transY - state.transYm1));
        state.transDYp1 = Math.abs(0.5 * (state.transY - state.transYp1));
    }
}

private void updateColumnEnd(TransformationState state, int k, DataPoints points,
                            ValueAxis verticalAxis, Rectangle2D dataArea) {
    state.transY = verticalAxis.valueToJava2D(points.y[k], dataArea, RectangleEdge.LEFT);
    state.transYm1 = verticalAxis.valueToJava2D(points.y[k - 1], dataArea, RectangleEdge.LEFT);
    state.transYp1 = state.transY;
    state.transDYm1 = Math.abs(0.5 * (state.transY - state.transYm1));
    state.transDYp1 = Math.abs(0.5 * (state.transY - state.transYp1));
}

private void updateColumnMiddle(TransformationState state, int k, DataPoints points,
                               ValueAxis verticalAxis, Rectangle2D dataArea) {
    state.transY = verticalAxis.valueToJava2D(points.y[k], dataArea, RectangleEdge.LEFT);
    state.transYp1 = verticalAxis.valueToJava2D(points.y[k + 1], dataArea, RectangleEdge.LEFT);
    state.transDYm1 = state.transDYp1;
    state.transDYp1 = Math.abs(0.5 * (state.transY - state.transYp1));
}

private void renderPoint(Graphics2D g2, Rectangle2D.Double rect, 
                        TransformationState state, DataPoints points, 
                        int k, ColorBar colorBar) {
    rect.setRect(state.transX, state.transY, state.transDX, state.transDY);
    
    if (points.z[k] != null) {
        g2.setPaint(colorBar.getPaint(points.z[k].doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }
}

private void handleEntityCreation(EntityCollection entities, Rectangle2D.Double rect,
                                 ContourDataset data, int k) {
    if (entities != null) {
        String tip = "";
        if (getToolTipGenerator() != null) {
            tip = this.toolTipGenerator.generateToolTip(data, k);
        }
        
        String url = null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, url);
        entity.setIndex(k);
        entities.add(entity);
    }
}

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot, 
                             DataPoints points, int k, TransformationState state) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            // Both axes
            crosshairState.updateCrosshairPoint(points.x[k], points.y[k], 
                                               state.transX, state.transY, 
                                               PlotOrientation.VERTICAL);
        } else {
            // Just the horizontal axis
            crosshairState.updateCrosshairX(state.transX);
        }
    } else {
        if (plot.isRangeCrosshairLockedOnData()) {
            // Just the vertical axis
            crosshairState.updateCrosshairY(state.transY);
        }
    }
}

// Helper classes to encapsulate data and state
private static class DataPoints {
    final double[] x;
    final double[] y;
    final Number[] z;
    
    DataPoints(double[] x, double[] y, Number[] z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }
}

private static class TransformationState {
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