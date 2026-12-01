public void contourRenderer(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, ContourPlot plot, ValueAxis horizontalAxis, ValueAxis verticalAxis, ColorBar colorBar, ContourDataset data, CrosshairState crosshairState) {
    setupGraphics(g2);
    EntityCollection entities = setupEntityCollection(info);

    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();

    double[] x = convertToDoubleArray(xNumber);
    double[] y = convertToDoubleArray(yNumber);

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = isAxisInverted(verticalAxis);
    boolean horizInverted = isAxisInverted(horizontalAxis);

    processDataPoints(g2, dataArea, plot, horizontalAxis, verticalAxis, colorBar, data, crosshairState, entities, x, y, zNumber, xIndex, indexX, vertInverted, horizInverted);

    restoreGraphics(g2);
}

private void setupGraphics(Graphics2D g2) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
}

private EntityCollection setupEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double[] convertToDoubleArray(Number[] numbers) {
    return Arrays.stream(numbers).mapToDouble(Number::doubleValue).toArray();
}

private boolean isAxisInverted(ValueAxis axis) {
    return (axis instanceof NumberAxis) && ((NumberAxis) axis).isInverted();
}

private void processDataPoints(Graphics2D g2, Rectangle2D dataArea, ContourPlot plot, ValueAxis horizontalAxis, ValueAxis verticalAxis, ColorBar colorBar, ContourDataset data, CrosshairState crosshairState, EntityCollection entities, double[] x, double[] y, Number[] zNumber, int[] xIndex, int[] indexX, boolean vertInverted, boolean horizInverted) {
    Rectangle2D.Double rect = new Rectangle2D.Double();
    int iMax = xIndex[xIndex.length - 1];

    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        AxisTransformations transformations = calculateTransformations(horizontalAxis, verticalAxis, dataArea, x, y, xIndex, indexX, i, k, iMax, horizInverted, vertInverted);

        rect.setRect(transformations.transX, transformations.transY, transformations.transDX, transformations.transDY);
        fillRectangle(g2, colorBar, zNumber[k], rect);

        if (entities != null) {
            addEntity(entities, data, k, rect);
        }

        updateCrosshairState(plot, crosshairState, x[k], y[k], transformations.transX, transformations.transY);
    }
}

private AxisTransformations calculateTransformations(ValueAxis horizontalAxis, ValueAxis verticalAxis, Rectangle2D dataArea, double[] x, double[] y, int[] xIndex, int[] indexX, int i, int k, int iMax, boolean horizInverted, boolean vertInverted) {
    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDX = calculateDelta(horizontalAxis, dataArea, x, indexX, i, iMax, horizInverted, transX);

    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDY = calculateDelta(verticalAxis, dataArea, y, null, k, y.length - 1, vertInverted, transY);

    return new AxisTransformations(transX, transY, transDX, transDY);
}

private double calculateDelta(ValueAxis axis, Rectangle2D dataArea, double[] values, int[] indexX, int i, int maxIndex, boolean inverted, double transValue) {
    double transPrev = (i > 0) ? axis.valueToJava2D(values[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM) : transValue;
    double transNext = (i < maxIndex) ? axis.valueToJava2D(values[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM) : transValue;

    double deltaPrev = Math.abs(0.5 * (transValue - transPrev));
    double deltaNext = Math.abs(0.5 * (transValue - transNext));

    return inverted ? deltaPrev + deltaNext : deltaPrev + deltaNext;
}

private void fillRectangle(Graphics2D g2, ColorBar colorBar, Number zValue, Rectangle2D.Double rect) {
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
    }
    g2.fill(rect);
}

private void addEntity(EntityCollection entities, ContourDataset data, int index, Rectangle2D.Double rect) {
    String tooltip = (getToolTipGenerator() != null) ? this.toolTipGenerator.generateToolTip(data, index) : "";
    ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tooltip, null);
    entity.setIndex(index);
    entities.add(entity);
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

private void restoreGraphics(Graphics2D g2) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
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