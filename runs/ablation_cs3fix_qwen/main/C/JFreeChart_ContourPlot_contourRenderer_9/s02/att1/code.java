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
                      colorBar, data, crosshairState, entities, rect, x, y, 
                      zNumber, xIndex, indexX, vertInverted, horizInverted,
                      transX, transXm1, transXp1, transDXm1, transDXp1, transDX,
                      transY, transYm1, transYp1, transDYm1, transDYp1, transDY, 
                      iMax);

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
        updateTransformationCoordinates(k, i, x, y, dataArea, horizontalAxis, 
                                       verticalAxis, indexX, iMax, transX, 
                                       transXm1, transXp1, transDXm1, transDXp1);
        
        if (horizInverted) {
            transX -= transDXp1;
        } else {
            transX -= transDXm1;
        }
        transDX = transDXm1 + transDXp1;

        updateVerticalTransformation(k, y, dataArea, verticalAxis, transY, 
                                   transYm1, transYp1, transDYm1, transDYp1);
        
        if (vertInverted) {
            transY -= transDYm1;
        } else {
            transY -= transDYp1;
        }
        transDY = transDYm1 + transDYp1;

        renderCell(g2, rect, transX, transY, transDX, transDY, k, zNumber, 
                  colorBar, data, entities, crosshairState, plot, x, y, transX, transY);
    }
}

private void updateTransformationCoordinates(int k, int i, double[] x, double[] y,
                                           Rectangle2D dataArea, ValueAxis horizontalAxis,
                                           ValueAxis verticalAxis, int[] indexX, int iMax,
                                           double transX, double transXm1, double transXp1,
                                           double transDXm1, double transDXp1) {
    if (indexX[i] == k) { // this is a new column
        if (i == 0) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXm1 = transX;
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, 
                                                   RectangleEdge.BOTTOM);
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        } else if (i == iMax) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, 
                                                  RectangleEdge.BOTTOM);
            transXp1 = transX;
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        } else {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, 
                                                   RectangleEdge.BOTTOM);
            transDXm1 = transDXp1;
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }
    } else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == x.length - 1) {
        // end of column
        // Coordinates updated in updateVerticalTransformation
    } else {
        // middle of column
        // Coordinates updated in updateVerticalTransformation
    }
}

private void updateVerticalTransformation(int k, double[] y, Rectangle2D dataArea,
                                        ValueAxis verticalAxis, double transY,
                                        double transYm1, double transYp1,
                                        double transDYm1, double transDYp1) {
    if ((k < y.length - 1 && k > 0 && (k == xIndex[xIndex[k]] || 
         (xIndex[k] < indexX.length - 1 && indexX[xIndex[k] + 1] - 1 == k))) || 
        k == x.length - 1) {
        // end of column or single point
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        transYp1 = transY;
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    } else {
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
        transDYm1 = transDYp1;
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }
}

private void renderCell(Graphics2D g2, Rectangle2D.Double rect, double transX, 
                       double transY, double transDX, double transDY, int k,
                       Number[] zNumber, ColorBar colorBar, ContourDataset data,
                       EntityCollection entities, CrosshairState crosshairState,
                       ContourPlot plot, double[] x, double[] y, double transformedX,
                       double transformedY) {
    
    rect.setRect(transX, transY, transDX, transDY);
    
    if (zNumber[k] != null) {
        g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }

    // add an entity for the item...
    if (entities != null) {
        String tip = "";
        if (getToolTipGenerator() != null) {
            tip = this.toolTipGenerator.generateToolTip(data, k);
        }
        String url = null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), 
                                                tip, url);
        entity.setIndex(k);
        entities.add(entity);
    }

    // update crosshair values
    updateCrosshairs(crosshairState, plot, x, y, k, transformedX, transformedY);
}

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot,
                             double[] x, double[] y, int k, double transX, 
                             double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            // both axes
            crosshairState.updateCrosshairPoint(x[k], y[k], transX, transY, 
                                              PlotOrientation.VERTICAL);
        } else {
            // just the horizontal axis...
            crosshairState.updateCrosshairX(transX);
        }
    } else {
        if (plot.isRangeCrosshairLockedOnData()) {
            // just the vertical axis...
            crosshairState.updateCrosshairY(transY);
        }
    }
}