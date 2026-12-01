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

    processContours(g2, dataArea, entities, rect, horizontalAxis, verticalAxis, 
                   colorBar, data, crosshairState, x, y, zNumber, plot);

    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
}

private void processContours(Graphics2D g2, Rectangle2D dataArea, 
                            EntityCollection entities, Rectangle2D.Double rect,
                            ValueAxis horizontalAxis, ValueAxis verticalAxis,
                            ColorBar colorBar, ContourDataset data,
                            CrosshairState crosshairState, double[] x, double[] y,
                            Number[] zNumber, ContourPlot plot) {
    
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
    
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        
        ContourPointInfo pointInfo = calculateTransformations(k, i, xIndex, indexX, 
                                                               x, y, dataArea, horizontalAxis, 
                                                               verticalAxis, horizInverted, 
                                                               vertInverted, iMax);
        
        transX = pointInfo.transX;
        transY = pointInfo.transY;
        transDX = pointInfo.transDX;
        transDY = pointInfo.transDY;
        
        rect.setRect(transX, transY, transDX, transDY);
        
        // Draw the rectangle
        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
            g2.fill(rect);
        } else if (this.missingPaint != null) {
            g2.setPaint(this.missingPaint);
            g2.fill(rect);
        }

        // Add entity for the item
        if (entities != null) {
            addContourEntity(entities, rect, data, k);
        }

        // Update crosshair values
        updateCrosshairs(crosshairState, plot, x[k], y[k], transX, transY);
    }
}

private static class ContourPointInfo {
    double transX, transY, transDX, transDY;
    
    ContourPointInfo(double transX, double transY, double transDX, double transDY) {
        this.transX = transX;
        this.transY = transY;
        this.transDX = transDX;
        this.transDY = transDY;
    }
}

private ContourPointInfo calculateTransformations(int k, int i, int[] xIndex, int[] indexX,
                                                 double[] x, double[] y, Rectangle2D dataArea,
                                                 ValueAxis horizontalAxis, ValueAxis verticalAxis,
                                                 boolean horizInverted, boolean vertInverted, 
                                                 int iMax) {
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
            transDXm1 = transDXp1;
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }

        if (horizInverted) {
            transX -= transDXp1;
        } else {
            transX -= transDXm1;
        }

        transDX = transDXm1 + transDXp1;

        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYm1 = transY;
        if (k + 1 == y.length) {
            // Handle last element case
        } else {
            transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
            transDYm1 = Math.abs(0.5 * (transY - transYm1));
            transDYp1 = Math.abs(0.5 * (transY - transYp1));
        }
    } else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == x.length - 1) {
        // end of column
        transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
        transXm1 = horizontalAxis.valueToJava2D(x[k-1], dataArea, RectangleEdge.BOTTOM);
        if (horizInverted) {
            transX -= transDXp1;
        } else {
            transX -= transDXm1;
        }
        transDX = transDXm1 + transDXp1;
        
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        transYp1 = transY;
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    } else {
        transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
        if (horizInverted) {
            transX -= transDXp1;
        } else {
            transX -= transDXm1;
        }
        transDX = transDXm1 + transDXp1;
        
        transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
        transDYm1 = transDYp1;
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }
    
    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }

    transDY = transDYm1 + transDYp1;
    
    return new ContourPointInfo(transX, transY, transDX, transDY);
}

private void addContourEntity(EntityCollection entities, Rectangle2D.Double rect,
                             ContourDataset data, int index) {
    String tip = "";
    if (getToolTipGenerator() != null) {
        tip = this.toolTipGenerator.generateToolTip(data, index);
    }
    
    String url = null;
    // if (getURLGenerator() != null) {
    //     url = getURLGenerator().generateURL(data, series, item);
    // }
    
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