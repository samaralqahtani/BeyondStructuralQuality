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

    // Turn off anti-aliasing for performance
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
        TransformedCoordinates coords = calculateTransformedCoordinates(k, i, iMax, x, y, xIndex, indexX, horizontalAxis, verticalAxis, dataArea, horizInverted, vertInverted);

        rect.setRect(coords.transX, coords.transY, coords.transDX, coords.transDY);

        Paint paint = (zNumber[k] != null) ? colorBar.getPaint(zNumber[k].doubleValue()) : plot.getMissingPaint();
        if (paint != null) {
            g2.setPaint(paint);
            g2.fill(rect);
        }

        addEntity(entities, rect, k, plot, zNumber[k]);

        updateCrosshairState(plot, crosshairState, coords, x[k], y[k]);
    }
}

private TransformedCoordinates calculateTransformedCoordinates(int k, int i, int iMax, double[] x, double[] y, int[] xIndex, int[] indexX,
                                                               ValueAxis horizontalAxis, ValueAxis verticalAxis, Rectangle2D dataArea,
                                                               boolean horizInverted, boolean vertInverted) {

    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDX = calculateDeltaX(k, i, iMax, x, xIndex, indexX, horizontalAxis, dataArea, horizInverted);

    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDY = calculateDeltaY(k, y, verticalAxis, dataArea, vertInverted);

    return new TransformedCoordinates(transX, transY, transDX, transDY);
}

private double calculateDeltaX(int k, int i, int iMax, double[] x, int[] xIndex, int[] indexX, ValueAxis horizontalAxis, Rectangle2D dataArea, boolean horizInverted) {
    double transXm1 = (i > 0) ? horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM) : 0.0;
    double transXp1 = (i < iMax) ? horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM) : 0.0;

    double transDXm1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - transXm1));
    double transDXp1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - transXp1));

    return horizInverted ? transDXp1 + transDXm1 : transDXm1 + transDXp1;
}

private double calculateDeltaY(int k, double[] y, ValueAxis verticalAxis, Rectangle2D dataArea, boolean vertInverted) {
    double transYm1 = (k > 0) ? verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT) : 0.0;
    double transYp1 = (k < y.length - 1) ? verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT) : 0.0;

    double transDYm1 = Math.abs(0.5 * (verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT) - transYm1));
    double transDYp1 = Math.abs(0.5 * (verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT) - transYp1));

    return vertInverted ? transDYm1 + transDYp1 : transDYp1 + transDYm1;
}

private void addEntity(EntityCollection entities, Rectangle2D rect, int index, ContourPlot plot, Number zValue) {
    if (entities != null) {
        String tooltip = (plot.getToolTipGenerator() != null) ? plot.getToolTipGenerator().generateToolTip(plot.getDataset(), index) : null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tooltip, null);
        entity.setIndex(index);
        entities.add(entity);
    }
}

private void updateCrosshairState(ContourPlot plot, CrosshairState crosshairState, TransformedCoordinates coords, double xValue, double yValue) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(xValue, yValue, coords.transX, coords.transY, PlotOrientation.VERTICAL);
        } else {
            crosshairState.updateCrosshairX(coords.transX);
        }
    } else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(coords.transY);
    }
}

private static class TransformedCoordinates {
    double transX, transY, transDX, transDY;

    TransformedCoordinates(double transX, double transY, double transDX, double transDY) {
        this.transX = transX;
        this.transY = transY;
        this.transDX = transDX;
        this.transDY = transDY;
    }
}