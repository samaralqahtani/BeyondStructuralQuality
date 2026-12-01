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
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    // Turn off anti-aliasing for better rectangle rendering performance
    Object originalAntiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

    // Retrieve data points
    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();

    double[] x = convertToDoubleArray(xNumber);
    double[] y = convertToDoubleArray(yNumber);

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = isAxisInverted(verticalAxis);
    boolean horizInverted = isAxisInverted(horizontalAxis);

    processDataPoints(g2, dataArea, plot, horizontalAxis, verticalAxis, colorBar, entities, crosshairState,
            x, y, zNumber, xIndex, indexX, vertInverted, horizInverted);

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

private void processDataPoints(Graphics2D g2, Rectangle2D dataArea, ContourPlot plot, ValueAxis horizontalAxis,
                               ValueAxis verticalAxis, ColorBar colorBar, EntityCollection entities,
                               CrosshairState crosshairState, double[] x, double[] y, Number[] zNumber,
                               int[] xIndex, int[] indexX, boolean vertInverted, boolean horizInverted) {

    Rectangle2D.Double rect = new Rectangle2D.Double();
    int iMax = xIndex[xIndex.length - 1];

    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        AxisTransformations transformations = calculateTransformations(k, i, iMax, x, y, xIndex, indexX,
                horizontalAxis, verticalAxis, dataArea, horizInverted, vertInverted);

        rect.setRect(transformations.transX, transformations.transY, transformations.transDX, transformations.transDY);

        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        } else if (plot.getMissingPaint() != null) {
            g2.setPaint(plot.getMissingPaint());
        }
        g2.fill(rect);

        addEntity(entities, rect, plot, data, k);
        updateCrosshairState(plot, crosshairState, x[k], y[k], transformations.transX, transformations.transY);
    }
}

private AxisTransformations calculateTransformations(int k, int i, int iMax, double[] x, double[] y, int[] xIndex,
                                                     int[] indexX, ValueAxis horizontalAxis, ValueAxis verticalAxis,
                                                     Rectangle2D dataArea, boolean horizInverted, boolean vertInverted) {

    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDXm1 = 0.0, transDXp1 = 0.0;

    if (i == 0) {
        transDXp1 = calculateDeltaX(horizontalAxis, x, indexX, i, dataArea);
    } else if (i == iMax) {
        transDXm1 = calculateDeltaX(horizontalAxis, x, indexX, i - 1, dataArea);
    } else {
        transDXm1 = calculateDeltaX(horizontalAxis, x, indexX, i - 1, dataArea);
        transDXp1 = calculateDeltaX(horizontalAxis, x, indexX, i + 1, dataArea);
    }

    double transDX = transDXm1 + transDXp1;
    transX -= horizInverted ? transDXp1 : transDXm1;

    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDYm1 = 0.0, transDYp1 = 0.0;

    if (k > 0) {
        transDYm1 = calculateDeltaY(verticalAxis, y, k - 1, dataArea);
    }
    if (k < y.length - 1) {
        transDYp1 = calculateDeltaY(verticalAxis, y, k + 1, dataArea);
    }

    double transDY = transDYm1 + transDYp1;
    transY -= vertInverted ? transDYm1 : transDYp1;

    return new AxisTransformations(transX, transY, transDX, transDY);
}

private double calculateDeltaX(ValueAxis axis, double[] x, int[] indexX, int i, Rectangle2D dataArea) {
    return Math.abs(0.5 * (axis.valueToJava2D(x[indexX[i]], dataArea, RectangleEdge.BOTTOM)
            - axis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM)));
}

private double calculateDeltaY(ValueAxis axis, double[] y, int k, Rectangle2D dataArea) {
    return Math.abs(0.5 * (axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT)
            - axis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT)));
}

private void addEntity(EntityCollection entities, Rectangle2D rect, ContourPlot plot, ContourDataset data, int index) {
    if (entities != null) {
        String tooltip = (plot.getToolTipGenerator() != null)
                ? plot.getToolTipGenerator().generateToolTip(data, index)
                : null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tooltip, null);
        entity.setIndex(index);
        entities.add(entity);
    }
}

private void updateCrosshairState(ContourPlot plot, CrosshairState crosshairState, double x, double y,
                                  double transX, double transY) {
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

private static class AxisTransformations {
    final double transX, transY, transDX, transDY;

    AxisTransformations(double transX, double transY, double transDX, double transDY) {
        this.transX = transX;
        this.transY = transY;
        this.transDX = transDX;
        this.transDY = transDY;
    }
}