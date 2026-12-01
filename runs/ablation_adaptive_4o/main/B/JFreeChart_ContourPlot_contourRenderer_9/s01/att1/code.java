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

    // Turn off anti-aliasing for better performance when filling rectangles
    Object originalAntiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

    // Extract data points
    double[] x = extractDoubleArray(data.getXValues());
    double[] y = extractDoubleArray(data.getYValues());
    Number[] zNumber = data.getZValues();

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = isAxisInverted(verticalAxis);
    boolean horizInverted = isAxisInverted(horizontalAxis);

    processDataPoints(g2, dataArea, plot, horizontalAxis, verticalAxis, colorBar, zNumber, x, y, xIndex, indexX, vertInverted, horizInverted, entities, crosshairState);

    // Restore original anti-aliasing setting
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, originalAntiAlias);
}

private double[] extractDoubleArray(Number[] numbers) {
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
                               Number[] zNumber,
                               double[] x,
                               double[] y,
                               int[] xIndex,
                               int[] indexX,
                               boolean vertInverted,
                               boolean horizInverted,
                               EntityCollection entities,
                               CrosshairState crosshairState) {

    Rectangle2D.Double rect = new Rectangle2D.Double();
    int iMax = xIndex[xIndex.length - 1];

    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        AxisTransformations transformations = calculateTransformations(k, i, iMax, x, y, xIndex, indexX, horizontalAxis, verticalAxis, dataArea, horizInverted, vertInverted);

        rect.setRect(transformations.transX, transformations.transY, transformations.transDX, transformations.transDY);

        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        } else if (plot.getMissingPaint() != null) {
            g2.setPaint(plot.getMissingPaint());
        }
        g2.fill(rect);

        addEntity(entities, rect, plot, k, zNumber[k]);
        updateCrosshairState(plot, crosshairState, x[k], y[k], transformations.transX, transformations.transY);
    }
}

private AxisTransformations calculateTransformations(int k, int i, int iMax, double[] x, double[] y, int[] xIndex, int[] indexX,
                                                     ValueAxis horizontalAxis, ValueAxis verticalAxis, Rectangle2D dataArea,
                                                     boolean horizInverted, boolean vertInverted) {
    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDX = calculateDeltaX(k, i, iMax, x, xIndex, indexX, horizontalAxis, dataArea, horizInverted, transX);

    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDY = calculateDeltaY(k, y, verticalAxis, dataArea, vertInverted, transY);

    return new AxisTransformations(transX, transY, transDX, transDY);
}

private double calculateDeltaX(int k, int i, int iMax, double[] x, int[] xIndex, int[] indexX, ValueAxis horizontalAxis,
                               Rectangle2D dataArea, boolean horizInverted, double transX) {
    double transXm1 = (i > 0) ? horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM) : transX;
    double transXp1 = (i < iMax) ? horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM) : transX;

    double transDXm1 = Math.abs(0.5 * (transX - transXm1));
    double transDXp1 = Math.abs(0.5 * (transX - transXp1));

    return horizInverted ? transDXp1 + transDXm1 : transDXm1 + transDXp1;
}

private double calculateDeltaY(int k, double[] y, ValueAxis verticalAxis, Rectangle2D dataArea, boolean vertInverted, double transY) {
    double transYm1 = (k > 0) ? verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT) : transY;
    double transYp1 = (k < y.length - 1) ? verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT) : transY;

    double transDYm1 = Math.abs(0.5 * (transY - transYm1));
    double transDYp1 = Math.abs(0.5 * (transY - transYp1));

    return vertInverted ? transDYm1 + transDYp1 : transDYp1 + transDYm1;
}

private void addEntity(EntityCollection entities, Rectangle2D rect, ContourPlot plot, int index, Number zValue) {
    if (entities != null) {
        String tooltip = (plot.getToolTipGenerator() != null) ? plot.getToolTipGenerator().generateToolTip(plot.getDataset(), index) : null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tooltip, null);
        entity.setIndex(index);
        entities.add(entity);
    }
}

private void updateCrosshairState(ContourPlot plot, CrosshairState crosshairState, double x, double y, double transX, double transY) {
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
    double transX, transY, transDX, transDY;

    AxisTransformations(double transX, double transY, double transDX, double transDY) {
        this.transX = transX;
        this.transY = transY;
        this.transDX = transDX;
        this.transDY = transDY;
    }
}