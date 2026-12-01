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
    
    // Pre-calculate transformation values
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
    
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        
        // Process column start
        if (indexX[i] == k) {
            processColumnStart(k, i, iMax, x, indexX, horizontalAxis, dataArea, 
                             vertInverted, horizInverted, rect, g2, colorBar, zNumber,
                             entities, data, crosshairState, plot, xIndex, y, 
                             verticalAxis, info);
        }
        // Process column end
        else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == x.length - 1) {
            processColumnEnd(k, x, y, dataArea, horizontalAxis, verticalAxis, 
                           rect, g2, colorBar, zNumber, entities, data, crosshairState, 
                           plot, xIndex, indexX, horizInverted, vertInverted);
        }
        // Process middle points
        else {
            processMiddlePoint(k, y, dataArea, verticalAxis, rect, g2, colorBar, 
                              zNumber, entities, data, crosshairState, plot, 
                              horizInverted, vertInverted);
        }
    }

    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
}

private void processColumnStart(int k, int i, int iMax, double[] x, int[] indexX,
                               ValueAxis horizontalAxis, Rectangle2D dataArea,
                               boolean vertInverted, boolean horizInverted,
                               Rectangle2D.Double rect, Graphics2D g2, ColorBar colorBar,
                               Number[] zNumber, EntityCollection entities,
                               ContourDataset data, CrosshairState crosshairState,
                               ContourPlot plot, int[] xIndex, double[] y,
                               ValueAxis verticalAxis, PlotRenderingInfo info) {
    
    double transX, transXm1, transXp1, transDXm1, transDXp1;
    double transY, transYm1, transYp1, transDYm1, transDYp1;
    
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
        // transDXm1 is carried over from previous iteration
        transDXp1 = Math.abs(0.5 * (transX - transXp1));
    }

    if (horizInverted) {
        transX -= transDXp1;
    } else {
        transX -= transDXm1;
    }

    double transDX = transDXm1 + transDXp1;

    transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    transYm1 = transY;
    
    if (k + 1 == y.length) {
        return;
    }
    
    transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    transDYm1 = Math.abs(0.5 * (transY - transYm1));
    transDYp1 = Math.abs(0.5 * (transY - transYp1));

    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }

    double transDY = transDYm1 + transDYp1;
    rect.setRect(transX, transY, transDX, transDY);
    
    renderCell(g2, rect, zNumber[k], colorBar, entities, data, k, info, 
               crosshairState, plot, x[k], y[k], transX, transY);
}

private void processColumnEnd(int k, double[] x, double[] y, Rectangle2D dataArea,
                             ValueAxis horizontalAxis, ValueAxis verticalAxis,
                             Rectangle2D.Double rect, Graphics2D g2, ColorBar colorBar,
                             Number[] zNumber, EntityCollection entities,
                             ContourDataset data, CrosshairState crosshairState,
                             ContourPlot plot, int[] xIndex, int[] indexX,
                             boolean horizInverted, boolean vertInverted) {
    
    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
    double transYp1 = transY;
    double transDYm1 = Math.abs(0.5 * (transY - transYm1));
    double transDYp1 = Math.abs(0.5 * (transY - transYp1));

    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }

    double transDY = transDYm1 + transDYp1;
    rect.setRect(transX, transY, rect.width, transDY);
    
    renderCell(g2, rect, zNumber[k], colorBar, entities, data, k, null, 
               crosshairState, plot, x[k], y[k], transX, transY);
}

private void processMiddlePoint(int k, double[] y, Rectangle2D dataArea,
                                ValueAxis verticalAxis, Rectangle2D.Double rect,
                                Graphics2D g2, ColorBar colorBar, Number[] zNumber,
                                EntityCollection entities, ContourDataset data,
                                CrosshairState crosshairState, ContourPlot plot,
                                boolean horizInverted, boolean vertInverted) {
    
    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    // transDYm1 is carried over from previous iteration
    double transDYp1 = Math.abs(0.5 * (transY - transYp1));

    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }

    double transDY = transDYm1 + transDYp1;
    rect.setRect(rect.x, transY, rect.width, transDY);
    
    renderCell(g2, rect, zNumber[k], colorBar, entities, data, k, null, 
               crosshairState, plot, 0, y[k], 0, transY);
}

private void renderCell(Graphics2D g2, Rectangle2D.Double rect, Number zValue,
                       ColorBar colorBar, EntityCollection entities,
                       ContourDataset data, int index, PlotRenderingInfo info,
                       CrosshairState crosshairState, ContourPlot plot,
                       double x, double y, double transX, double transY) {
    
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }

    // add an entity for the item...
    if (entities != null) {
        String tip = "";
        if (getToolTipGenerator() != null) {
            tip = this.toolTipGenerator.generateToolTip(data, index);
        }
        String url = null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, url);
        entity.setIndex(index);
        entities.add(entity);
    }

    // update crosshair values
    updateCrosshairs(crosshairState, plot, x, y, transX, transY);
}

private void updateCrosshairs(CrosshairState crosshairState, ContourPlot plot,
                             double x, double y, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            // both axes
            crosshairState.updateCrosshairPoint(x, y, transX, transY, PlotOrientation.VERTICAL);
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