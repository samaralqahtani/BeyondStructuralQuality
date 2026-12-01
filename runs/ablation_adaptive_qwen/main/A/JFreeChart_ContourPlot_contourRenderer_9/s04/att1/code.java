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
    EntityCollection entities = setupEntities(info);
    
    // Configure graphics rendering
    Object originalAntiAlias = configureGraphics(g2);
    
    // Process data and render
    renderContours(g2, dataArea, plot, horizontalAxis, verticalAxis, 
                   colorBar, data, crosshairState, entities);
    
    // Restore graphics settings
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, originalAntiAlias);
}

private EntityCollection setupEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private Object configureGraphics(Graphics2D g2) {
    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_OFF);
    return antiAlias;
}

private void renderContours(Graphics2D g2,
                           Rectangle2D dataArea,
                           ContourPlot plot,
                           ValueAxis horizontalAxis,
                           ValueAxis verticalAxis,
                           ColorBar colorBar,
                           ContourDataset data,
                           CrosshairState crosshairState,
                           EntityCollection entities) {
    
    Rectangle2D.Double rect = new Rectangle2D.Double();
    
    // Get data points
    DataPoints points = extractDataPoints(data);
    
    // Axis configuration
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = horizontalAxis instanceof NumberAxis && 
                           ((NumberAxis) horizontalAxis).isInverted();
    
    // Processing indices
    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    int iMax = xIndex[xIndex.length - 1];
    
    // Transformation state
    TransformState transformState = new TransformState();
    
    for (int k = 0; k < points.x.length; k++) {
        int i = xIndex[k];
        
        updateTransformState(transformState, k, i, iMax, indexX, points, 
                           horizontalAxis, verticalAxis, dataArea, 
                           horizInverted, vertInverted);
        
        renderCell(g2, rect, transformState, points.zNumber, k, colorBar);
        
        handleEntities(g2, rect, entities, data, k);
        
        updateCrosshairs(crosshairState, plot, points, k, 
                        transformState.transX, transformState.transY);
    }
}

private DataPoints extractDataPoints(ContourDataset data) {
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

private void updateTransformState(TransformState state, int k, int i, int iMax,
                                int[] indexX, DataPoints points,
                                ValueAxis horizontalAxis, ValueAxis verticalAxis,
                                Rectangle2D dataArea, boolean horizInverted,
                                boolean vertInverted) {
    
    updateHorizontalTransform(state, k, i, iMax, indexX, points, 
                             horizontalAxis, dataArea, horizInverted);
    
    updateVerticalTransform(state, k, i, indexX, points, verticalAxis, 
                           dataArea, vertInverted);
}

private void updateHorizontalTransform(TransformState state, int k, int i, int iMax,
                                     int[] indexX, DataPoints points,
                                     ValueAxis horizontalAxis, Rectangle2D dataArea,
                                     boolean horizInverted) {
    
    if (indexX[i] == k) { // New column
        calculateNewColumnTransform(state, k, i, iMax, indexX, points, 
                                   horizontalAxis, dataArea);
    } else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || 
               k == points.x.length - 1) {
        // End of column
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea,
                RectangleEdge.BOTTOM);
        state.transXm1 = horizontalAxis.valueToJava2D(points.x[indexX[i - 1]],
                dataArea, RectangleEdge.BOTTOM);
        state.transXp1 = state.transX;
        state.transDXm1 = Math.abs(0.5 * (state.transX - state.transXm1));
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    } else {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea,
                RectangleEdge.BOTTOM);
        state.transXp1 = horizontalAxis.valueToJava2D(points.x[indexX[i + 1]],
                dataArea, RectangleEdge.BOTTOM);
        state.transDXm1 = state.transDXp1;
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    }

    if (horizInverted) {
        state.transX -= state.transDXp1;
    } else {
        state.transX -= state.transDXm1;
    }

    state.transDX = state.transDXm1 + state.transDXp1;
}

private void calculateNewColumnTransform(TransformState state, int k, int i, int iMax,
                                       int[] indexX, DataPoints points,
                                       ValueAxis horizontalAxis, Rectangle2D dataArea) {
    if (i == 0) {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea,
                RectangleEdge.BOTTOM);
        state.transXm1 = state.transX;
        state.transXp1 = horizontalAxis.valueToJava2D(
                points.x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        state.transDXm1 = Math.abs(0.5 * (state.transX - state.transXm1));
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    } else if (i == iMax) {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea,
                RectangleEdge.BOTTOM);
        state.transXm1 = horizontalAxis.valueToJava2D(points.x[indexX[i - 1]],
                dataArea, RectangleEdge.BOTTOM);
        state.transXp1 = state.transX;
        state.transDXm1 = Math.abs(0.5 * (state.transX - state.transXm1));
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    } else {
        state.transX = horizontalAxis.valueToJava2D(points.x[k], dataArea,
                RectangleEdge.BOTTOM);
        state.transXp1 = horizontalAxis.valueToJava2D(points.x[indexX[i + 1]],
                dataArea, RectangleEdge.BOTTOM);
        state.transDXm1 = state.transDXp1;
        state.transDXp1 = Math.abs(0.5 * (state.transX - state.transXp1));
    }
}

private void updateVerticalTransform(TransformState state, int k, int i,
                                   int[] indexX, DataPoints points,
                                   ValueAxis verticalAxis, Rectangle2D dataArea,
                                   boolean vertInverted) {
    
    if (indexX[i] == k) { // New column
        state.transY = verticalAxis.valueToJava2D(points.y[k], dataArea,
                RectangleEdge.LEFT);
        state.transYm1 = state.transY;
        if (k + 1 < points.y.length) {
            state.transYp1 = verticalAxis.valueToJava2D(points.y[k + 1], dataArea,
                    RectangleEdge.LEFT);
            state.transDYm1 = Math.abs(0.5 * (state.transY - state.transYm1));
            state.transDYp1 = Math.abs(0.5 * (state.transY - state.transYp1));
        }
    } else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || 
               k == points.x.length - 1) {
        // End of column
        state.transY = verticalAxis.valueToJava2D(points.y[k], dataArea,
                RectangleEdge.LEFT);
        state.transYm1 = verticalAxis.valueToJava2D(points.y[k - 1], dataArea,
                RectangleEdge.LEFT);
        state.transYp1 = state.transY;
        state.transDYm1 = Math.abs(0.5 * (state.transY - state.transYm1));
        state.transDYp1 = Math.abs(0.5 * (state.transY - state.transYp1));
    } else {
        state.transY = verticalAxis.valueToJava2D(points.y[k], dataArea,
                RectangleEdge.LEFT);
        state.transYp1 = verticalAxis.valueToJava2D(points.y[k + 1], dataArea,
                RectangleEdge.LEFT);
        state.transDYm1 = state.transDYp1;
        state.transDYp1 = Math.abs(0.5 * (state.transY - state.transYp1));
    }
    
    if (vertInverted) {
        state.transY -= state.transDYm1;
    } else {
        state.transY -= state.transDYp1;
    }
    
    state.transDY = state.transDYm1 + state.transDYp1;
}

private void renderCell(Graphics2D g2, Rectangle2D.Double rect, 
                       TransformState state, Number[] zNumber, int k,
                       ColorBar colorBar) {
    rect.setRect(state.transX, state.transY, state.transDX, state.transDY);
    
    if (zNumber[k] != null) {
        g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }
}

private void handleEntities(Graphics2D g2, Rectangle2D.Double rect,
                           EntityCollection entities, ContourDataset data, int k) {
    if (entities != null) {
        String tip = "";
        if (getToolTipGenerator() != null) {
            tip = this.toolTipGenerator.generateToolTip(data, k);
        }
        
        String url = null;
        ContourEntity entity = new ContourEntity(
                (Rectangle2D.Double) rect.clone(), tip, url);
        entity.setIndex(k);
        entities.add(entity);
    }
}

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot,
                            DataPoints points, int k, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(points.x[k], points.y[k], 
                                              transX, transY, PlotOrientation.VERTICAL);
        } else {
            crosshairState.updateCrosshairX(transX);
        }
    } else {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairY(transY);
        }
    }
}

// Helper classes to encapsulate data
private static class DataPoints {
    final double[] x;
    final double[] y;
    final Number[] zNumber;
    
    DataPoints(double[] x, double[] y, Number[] zNumber) {
        this.x = x;
        this.y = y;
        this.zNumber = zNumber;
    }
}

private static class TransformState {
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