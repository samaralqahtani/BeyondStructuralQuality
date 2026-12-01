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
    
    // Configure graphics rendering
    Object originalAntiAliasSetting = configureGraphics(g2);
    
    // Process data and render
    processDataAndRender(g2, dataArea, plot, horizontalAxis, verticalAxis, 
                        colorBar, data, crosshairState, entities);
    
    // Restore graphics settings
    restoreGraphicsSettings(g2, originalAntiAliasSetting);
}

private EntityCollection setupEntityCollection(PlotRenderingInfo info) {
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

private void restoreGraphicsSettings(Graphics2D g2, Object antiAliasSetting) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAliasSetting);
}

private void processDataAndRender(Graphics2D g2,
                                 Rectangle2D dataArea,
                                 ContourPlot plot,
                                 ValueAxis horizontalAxis,
                                 ValueAxis verticalAxis,
                                 ColorBar colorBar,
                                 ContourDataset data,
                                 CrosshairState crosshairState,
                                 EntityCollection entities) {
    
    Rectangle2D.Double rect = new Rectangle2D.Double();
    
    // Get the data points
    DataPoints dataPoints = extractDataPoints(data);
    
    AxisInversionStatus axisInversion = determineAxisInversion(horizontalAxis, verticalAxis);
    
    TransformedCoordinates previousCoords = new TransformedCoordinates();
    
    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    int iMax = xIndex[xIndex.length - 1];
    
    for (int k = 0; k < dataPoints.x.length; k++) {
        int i = xIndex[k];
        
        TransformedCoordinates coords = calculateTransformedCoordinates(
            k, i, dataArea, horizontalAxis, verticalAxis, 
            dataPoints, indexX, iMax, axisInversion, previousCoords);
        
        renderCell(g2, rect, coords, dataPoints.zNumber[k], colorBar);
        
        // Handle entity creation
        if (entities != null) {
            createAndAddEntity(entities, rect, data, k);
        }
        
        // Update crosshairs
        updateCrosshairs(crosshairState, plot, dataPoints.x[k], dataPoints.y[k], 
                        coords.transX, coords.transY);
        
        previousCoords = coords;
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

private AxisInversionStatus determineAxisInversion(ValueAxis horizontalAxis, ValueAxis verticalAxis) {
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = false;
    if (horizontalAxis instanceof NumberAxis) {
        horizInverted = ((NumberAxis) horizontalAxis).isInverted();
    }
    return new AxisInversionStatus(horizInverted, vertInverted);
}

private TransformedCoordinates calculateTransformedCoordinates(
        int k, int i, Rectangle2D dataArea, ValueAxis horizontalAxis, 
        ValueAxis verticalAxis, DataPoints dataPoints, int[] indexX, 
        int iMax, AxisInversionStatus axisInversion, 
        TransformedCoordinates previousCoords) {
    
    double transX, transDX, transY, transDY;
    
    // Calculate X transformation
    TransformedXResult xResult = calculateXTransformation(
        k, i, dataArea, horizontalAxis, dataPoints.x, indexX, iMax, 
        axisInversion.horizInverted, previousCoords);
    transX = xResult.transX;
    transDX = xResult.transDX;
    
    // Calculate Y transformation
    TransformedYResult yResult = calculateYTransformation(
        k, i, dataArea, verticalAxis, dataPoints.y, indexX, 
        axisInversion.vertInverted, previousCoords);
    transY = yResult.transY;
    transDY = yResult.transDY;
    
    return new TransformedCoordinates(transX, transY, transDX, transDY);
}

private TransformedXResult calculateXTransformation(
        int k, int i, Rectangle2D dataArea, ValueAxis horizontalAxis, 
        double[] x, int[] indexX, int iMax, boolean horizInverted, 
        TransformedCoordinates previousCoords) {
    
    double transX, transXm1, transXp1, transDXm1, transDXp1, transDX;
    
    if (indexX[i] == k) { // this is a new column
        if (i == 0) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXm1 = transX;
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        } else if (i == iMax) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
            transXp1 = transX;
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        } else {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
            transDXm1 = previousCoords.transDXp1;
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }

        if (horizInverted) {
            transX -= transDXp1;
        } else {
            transX -= transDXm1;
        }

        transDX = transDXm1 + transDXp1;
        return new TransformedXResult(transX, transDX);
        
    } else {
        // For non-column-start points, reuse previous calculations
        return new TransformedXResult(previousCoords.transX, previousCoords.transDX);
    }
}

private TransformedYResult calculateYTransformation(
        int k, int i, Rectangle2D dataArea, ValueAxis verticalAxis, 
        double[] y, int[] indexX, boolean vertInverted, 
        TransformedCoordinates previousCoords) {
    
    double transY, transYm1, transYp1, transDYm1, transDYp1, transDY;
    
    if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == y.length - 1) {
        // end of column
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        transYp1 = transY;
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    } else if (indexX[i] != k) { // not start of column
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
        transDYm1 = previousCoords.transDYp1;
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    } else {
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYm1 = transY;
        if (k + 1 == y.length) {
            transYp1 = transY;
            transDYp1 = 0;
        } else {
            transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
        }
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }
    
    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }
    
    transDY = transDYm1 + transDYp1;
    return new TransformedYResult(transY, transDY);
}

private void renderCell(Graphics2D g2, Rectangle2D.Double rect, 
                       TransformedCoordinates coords, Number zValue, 
                       ColorBar colorBar) {
    rect.setRect(coords.transX, coords.transY, coords.transDX, coords.transDY);
    
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }
}

private void createAndAddEntity(EntityCollection entities, Rectangle2D.Double rect, 
                               ContourDataset data, int index) {
    String tip = "";
    if (getToolTipGenerator() != null) {
        tip = this.toolTipGenerator.generateToolTip(data, index);
    }
    
    String url = null;
    ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, url);
    entity.setIndex(index);
    entities.add(entity);
}

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot, 
                            double x, double y, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            // both axes
            crosshairState.updateCrosshairPoint(x, y, transX, transY, PlotOrientation.VERTICAL);
        } else {
            // just the horizontal axis
            crosshairState.updateCrosshairX(transX);
        }
    } else {
        if (plot.isRangeCrosshairLockedOnData()) {
            // just the vertical axis
            crosshairState.updateCrosshairY(transY);
        }
    }
}

// Helper classes to encapsulate related data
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

private static class AxisInversionStatus {
    final boolean horizInverted;
    final boolean vertInverted;
    
    AxisInversionStatus(boolean horizInverted, boolean vertInverted) {
        this.horizInverted = horizInverted;
        this.vertInverted = vertInverted;
    }
}

private static class TransformedCoordinates {
    final double transX;
    final double transY;
    final double transDX;
    final double transDY;
    
    TransformedCoordinates() {
        this(0, 0, 0, 0);
    }
    
    TransformedCoordinates(double transX, double transY, double transDX, double transDY) {
        this.transX = transX;
        this.transY = transY;
        this.transDX = transDX;
        this.transDY = transDY;
    }
}

private static class TransformedXResult {
    final double transX;
    final double transDX;
    
    TransformedXResult(double transX, double transDX) {
        this.transX = transX;
        this.transDX = transDX;
    }
}

private static class TransformedYResult {
    final double transY;
    final double transDY;
    
    TransformedYResult(double transY, double transDY) {
        this.transY = transY;
        this.transDY = transDY;
    }
}