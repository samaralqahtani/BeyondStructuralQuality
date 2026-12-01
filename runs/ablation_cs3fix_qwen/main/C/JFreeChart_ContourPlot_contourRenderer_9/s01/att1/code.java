public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    // setup for collecting optional entity info...
    Rectangle2D.Double entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    Rectangle2D.Double rect = new Rectangle2D.Double();

    // turn off anti-aliasing when filling rectangles
    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_OFF);

    // get the data points
    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();

    double[] x = new double[xNumber.length];
    double[] y = new double[yNumber.length];

    for (int i = 0; i < x.length; i++) {
        x[i] = xNumber[i].doubleValue();
        y[i] = yNumber[i].doubleValue();
    }

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = false;
    if (horizontalAxis instanceof NumberAxis) {
        horizInverted = ((NumberAxis) horizontalAxis).isInverted();
    }
    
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
    int iMax = xIndex[xIndex.length - 1];
    
    processContourData(g2, dataArea, plot, horizontalAxis, verticalAxis, 
                      colorBar, data, crosshairState, entities, rect, x, y, zNumber, 
                      xIndex, indexX, vertInverted, horizInverted, transX, transXm1, 
                      transXp1, transDXm1, transDXp1, transDX, transY, transYm1, 
                      transYp1, transDYm1, transDYp1, transDY, iMax);

    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
}

private void processContourData(Graphics2D g2, Rectangle2D dataArea, 
                               ContourPlot plot, ValueAxis horizontalAxis, 
                               ValueAxis verticalAxis, ColorBar colorBar, 
                               ContourDataset data, CrosshairState crosshairState, 
                               EntityCollection entities, Rectangle2D.Double rect, 
                               double[] x, double[] y, Number[] zNumber, 
                               int[] xIndex, int[] indexX, boolean vertInverted, 
                               boolean horizInverted, double transX, double transXm1, 
                               double transXp1, double transDXm1, double transDXp1, 
                               double transDX, double transY, double transYm1, 
                               double transYp1, double transDYm1, double transDYp1, 
                               double transDY, int iMax) {
    
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        
        // Calculate X transformations
        XTransformResult xResult = calculateXTransform(k, i, x, indexX, 
                                                       horizontalAxis, dataArea, 
                                                       transX, transXm1, transXp1, 
                                                       transDXm1, transDXp1, 
                                                       horizInverted, iMax);
        transX = xResult.transX;
        transDX = xResult.transDX;
        transDXm1 = xResult.transDXm1;
        transDXp1 = xResult.transDXp1;
        
        // Calculate Y transformations
        YTransformResult yResult = calculateYTransform(k, i, y, indexX, 
                                                     verticalAxis, dataArea, 
                                                     transY, transYm1, transYp1, 
                                                     transDYm1, transDYp1, 
                                                     vertInverted);
        transY = yResult.transY;
        transDY = yResult.transDY;
        transDYm1 = yResult.transDYm1;
        transDYp1 = yResult.transDYp1;
        
        // Render the rectangle
        rect.setRect(transX, transY, transDX, transDY);
        renderRectangle(g2, rect, zNumber[k], colorBar);
        
        // Handle entities
        if (entities != null) {
            handleEntity(entities, rect, data, k);
        }
        
        // Update crosshairs
        updateCrosshairs(crosshairState, plot, x[k], y[k], transX, transY);
    }
}

private XTransformResult calculateXTransform(int k, int i, double[] x, int[] indexX, 
                                            ValueAxis horizontalAxis, 
                                            Rectangle2D dataArea, 
                                            double transX, double transXm1, 
                                            double transXp1, double transDXm1, 
                                            double transDXp1, boolean horizInverted, 
                                            int iMax) {
    
    if (indexX[i] == k) { // this is a new column
        if (i == 0) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea,
                    RectangleEdge.BOTTOM);
            transXm1 = transX;
            transXp1 = horizontalAxis.valueToJava2D(
                    x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }
        else if (i == iMax) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea,
                    RectangleEdge.BOTTOM);
            transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]],
                    dataArea, RectangleEdge.BOTTOM);
            transXp1 = transX;
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }
        else {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea,
                    RectangleEdge.BOTTOM);
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]],
                    dataArea, RectangleEdge.BOTTOM);
            transDXm1 = transDXp1;
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }

        if (horizInverted) {
            transX -= transDXp1;
        }
        else {
            transX -= transDXm1;
        }

        double transDX = transDXm1 + transDXp1;
        return new XTransformResult(transX, transDX, transDXm1, transDXp1);
    }
    else {
        return new XTransformResult(transX, transDX, transDXm1, transDXp1);
    }
}

private YTransformResult calculateYTransform(int k, int i, double[] y, int[] indexX, 
                                            ValueAxis verticalAxis, 
                                            Rectangle2D dataArea, 
                                            double transY, double transYm1, 
                                            double transYp1, double transDYm1, 
                                            double transDYp1, boolean vertInverted) {
    
    if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == y.length - 1) {
        // end of column
        transY = verticalAxis.valueToJava2D(y[k], dataArea,
                RectangleEdge.LEFT);
        transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea,
                RectangleEdge.LEFT);
        transYp1 = transY;
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }
    else {
        transY = verticalAxis.valueToJava2D(y[k], dataArea,
                RectangleEdge.LEFT);
        transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea,
                RectangleEdge.LEFT);
        transDYm1 = transDYp1;
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }
    
    if (vertInverted) {
        transY -= transDYm1;
    }
    else {
        transY -= transDYp1;
    }

    double transDY = transDYm1 + transDYp1;
    return new YTransformResult(transY, transDY, transDYm1, transDYp1);
}

private void renderRectangle(Graphics2D g2, Rectangle2D.Double rect, 
                             Number zValue, ColorBar colorBar) {
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
        g2.fill(rect);
    }
    else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }
}

private void handleEntity(EntityCollection entities, Rectangle2D.Double rect, 
                         ContourDataset data, int k) {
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

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot, 
                             double x, double y, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            // both axes
            crosshairState.updateCrosshairPoint(x, y, transX,
                    transY, PlotOrientation.VERTICAL);
        }
        else {
            // just the horizontal axis...
            crosshairState.updateCrosshairX(transX);
        }
    }
    else {
        if (plot.isRangeCrosshairLockedOnData()) {
            // just the vertical axis...
            crosshairState.updateCrosshairY(transY);
        }
    }
}

// Helper classes for returning multiple values
private static class XTransformResult {
    final double transX;
    final double transDX;
    final double transDXm1;
    final double transDXp1;
    
    XTransformResult(double transX, double transDX, double transDXm1, double transDXp1) {
        this.transX = transX;
        this.transDX = transDX;
        this.transDXm1 = transDXm1;
        this.transDXp1 = transDXp1;
    }
}

private static class YTransformResult {
    final double transY;
    final double transDY;
    final double transDYm1;
    final double transDYp1;
    
    YTransformResult(double transY, double transDY, double transDYm1, double transDYp1) {
        this.transY = transY;
        this.transDY = transDY;
        this.transDYm1 = transDYm1;
        this.transDYp1 = transDYp1;
    }
}