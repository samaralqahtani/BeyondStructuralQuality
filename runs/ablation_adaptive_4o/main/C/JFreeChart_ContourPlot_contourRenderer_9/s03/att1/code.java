public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    // Setup for optional entity info
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    // Turn off anti-aliasing for rectangle filling
    Object originalAntiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

    // Extract data points
    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();

    double[] x = convertToDoubleArray(xNumber);
    double[] y = convertToDoubleArray(yNumber);

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = isAxisInverted(verticalAxis);
    boolean horizInverted = isAxisInverted(horizontalAxis);

    processDataPoints(g2, dataArea, plot, horizontalAxis, verticalAxis, colorBar, entities, x, y, zNumber, xIndex, indexX, vertInverted, horizInverted, crosshairState);

    // Restore original anti-aliasing setting
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, originalAntiAlias);
}

private double[] convertToDoubleArray(Number[] numbers) {
    double[] result = new double[numbers.length];
    for (int i = 0; i < numbers.length; i++) {
        result[i] = numbers[i].doubleValue();
    }
    return result;
}

private boolean isAxisInverted(ValueAxis axis) {
    return (axis instanceof NumberAxis) && ((NumberAxis) axis).isInverted();
}

private void processDataPoints(Graphics2D g2,
                               Rectangle2D dataArea,
                               ContourPlot plot,
                               ValueAxis horizontalAxis,
                               ValueAxis verticalAxis,
                               ColorBar colorBar,
                               EntityCollection entities,
                               double[] x,
                               double[] y,
                               Number[] zNumber,
                               int[] xIndex,
                               int[] indexX,
                               boolean vertInverted,
                               boolean horizInverted,
                               CrosshairState crosshairState) {

    Rectangle2D.Double rect = new Rectangle2D.Double();
    int iMax = xIndex[xIndex.length - 1];

    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        double transX = calculateTransX(horizontalAxis, dataArea, x, indexX, i, k, horizInverted);
        double transDX = calculateTransDX(horizontalAxis, dataArea, x, indexX, i, k, horizInverted, iMax);

        double transY = calculateTransY(verticalAxis, dataArea, y, k, vertInverted);
        double transDY = calculateTransDY(verticalAxis, dataArea, y, k, vertInverted);

        rect.setRect(transX, transY, transDX, transDY);

        fillRectangle(g2, colorBar, zNumber, k, rect);

        addEntity(entities, rect, data, k);

        updateCrosshair(plot, crosshairState, x[k], y[k], transX, transY);
    }
}

private double calculateTransX(ValueAxis axis, Rectangle2D dataArea, double[] x, int[] indexX, int i, int k, boolean inverted) {
    double transX = axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDXm1 = 0.0, transDXp1 = 0.0;

    if (i > 0) {
        double transXm1 = axis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        transDXm1 = Math.abs(0.5 * (transX - transXm1));
    }
    if (i < indexX.length - 1) {
        double transXp1 = axis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        transDXp1 = Math.abs(0.5 * (transX - transXp1));
    }

    return inverted ? transX - transDXp1 : transX - transDXm1;
}

private double calculateTransDX(ValueAxis axis, Rectangle2D dataArea, double[] x, int[] indexX, int i, int k, boolean inverted, int iMax) {
    double transDXm1 = 0.0, transDXp1 = 0.0;

    if (i > 0) {
        double transXm1 = axis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        double transX = axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
        transDXm1 = Math.abs(0.5 * (transX - transXm1));
    }
    if (i < iMax) {
        double transXp1 = axis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        double transX = axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
        transDXp1 = Math.abs(0.5 * (transX - transXp1));
    }

    return transDXm1 + transDXp1;
}

private double calculateTransY(ValueAxis axis, Rectangle2D dataArea, double[] y, int k, boolean inverted) {
    double transY = axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDYm1 = 0.0, transDYp1 = 0.0;

    if (k > 0) {
        double transYm1 = axis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
    }
    if (k < y.length - 1) {
        double transYp1 = axis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }

    return inverted ? transY - transDYm1 : transY - transDYp1;
}

private double calculateTransDY(ValueAxis axis, Rectangle2D dataArea, double[] y, int k, boolean inverted) {
    double transDYm1 = 0.0, transDYp1 = 0.0;

    if (k > 0) {
        double transYm1 = axis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        double transY = axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transDYm1 = Math.abs(0.5 * (transY - transYm1));
    }
    if (k < y.length - 1) {
        double transYp1 = axis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
        double transY = axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        transDYp1 = Math.abs(0.5 * (transY - transYp1));
    }

    return transDYm1 + transDYp1;
}

private void fillRectangle(Graphics2D g2, ColorBar colorBar, Number[] zNumber, int k, Rectangle2D.Double rect) {
    if (zNumber[k] != null) {
        g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
    }
    g2.fill(rect);
}

private void addEntity(EntityCollection entities, Rectangle2D.Double rect, ContourDataset data, int k) {
    if (entities != null) {
        String tip = (getToolTipGenerator() != null) ? this.toolTipGenerator.generateToolTip(data, k) : "";
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, null);
        entity.setIndex(k);
        entities.add(entity);
    }
}

private void updateCrosshair(ContourPlot plot, CrosshairState crosshairState, double x, double y, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(x, y, transX, transY, PlotOrientation.VERTICAL);
        } else {
            crosshairState.updateCrosshairX(transX);
        }
    } else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(transY);
    }
}