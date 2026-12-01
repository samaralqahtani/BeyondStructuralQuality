public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    // Setup for entity collection
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    // Turn off anti-aliasing for performance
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

    processDataPoints(g2, dataArea, plot, horizontalAxis, verticalAxis, colorBar, crosshairState, entities, x, y, zNumber, xIndex, indexX, vertInverted, horizInverted);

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
                               CrosshairState crosshairState,
                               EntityCollection entities,
                               double[] x,
                               double[] y,
                               Number[] zNumber,
                               int[] xIndex,
                               int[] indexX,
                               boolean vertInverted,
                               boolean horizInverted) {

    Rectangle2D.Double rect = new Rectangle2D.Double();
    int iMax = xIndex[xIndex.length - 1];

    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        AxisTransform transform = calculateAxisTransform(horizontalAxis, verticalAxis, dataArea, x, y, indexX, i, k, iMax, horizInverted, vertInverted);

        rect.setRect(transform.transX, transform.transY, transform.transDX, transform.transDY);

        // Fill rectangle with appropriate paint
        Paint paint = (zNumber[k] != null) ? colorBar.getPaint(zNumber[k].doubleValue()) : plot.getMissingPaint();
        if (paint != null) {
            g2.setPaint(paint);
            g2.fill(rect);
        }

        // Add entity for the item
        if (entities != null) {
            addEntity(entities, rect, plot, data, k);
        }

        // Update crosshair values
        updateCrosshairValues(plot, crosshairState, x[k], y[k], transform.transX, transform.transY);
    }
}

private AxisTransform calculateAxisTransform(ValueAxis horizontalAxis,
                                             ValueAxis verticalAxis,
                                             Rectangle2D dataArea,
                                             double[] x,
                                             double[] y,
                                             int[] indexX,
                                             int i,
                                             int k,
                                             int iMax,
                                             boolean horizInverted,
                                             boolean vertInverted) {

    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDX = calculateDelta(horizontalAxis, dataArea, x, indexX, i, iMax, horizInverted, true);

    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDY = calculateDelta(verticalAxis, dataArea, y, indexX, k, y.length - 1, vertInverted, false);

    return new AxisTransform(transX, transY, transDX, transDY);
}

private double calculateDelta(ValueAxis axis,
                              Rectangle2D dataArea,
                              double[] values,
                              int[] indexX,
                              int currentIndex,
                              int maxIndex,
                              boolean inverted,
                              boolean isHorizontal) {

    double transCurrent = axis.valueToJava2D(values[currentIndex], dataArea, isHorizontal ? RectangleEdge.BOTTOM : RectangleEdge.LEFT);
    double transPrev = (currentIndex > 0) ? axis.valueToJava2D(values[indexX[currentIndex - 1]], dataArea, isHorizontal ? RectangleEdge.BOTTOM : RectangleEdge.LEFT) : transCurrent;
    double transNext = (currentIndex < maxIndex) ? axis.valueToJava2D(values[indexX[currentIndex + 1]], dataArea, isHorizontal ? RectangleEdge.BOTTOM : RectangleEdge.LEFT) : transCurrent;

    double deltaPrev = Math.abs(0.5 * (transCurrent - transPrev));
    double deltaNext = Math.abs(0.5 * (transCurrent - transNext));

    return inverted ? deltaPrev + deltaNext : deltaNext + deltaPrev;
}

private void addEntity(EntityCollection entities, Rectangle2D rect, ContourPlot plot, ContourDataset data, int index) {
    String tip = (plot.getToolTipGenerator() != null) ? plot.getToolTipGenerator().generateToolTip(data, index) : null;
    ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, null);
    entity.setIndex(index);
    entities.add(entity);
}

private void updateCrosshairValues(ContourPlot plot, CrosshairState crosshairState, double x, double y, double transX, double transY) {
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

private static class AxisTransform {
    double transX;
    double transY;
    double transDX;
    double transDY;

    AxisTransform(double transX, double transY, double transDX, double transDY) {
        this.transX = transX;
        this.transY = transY;
        this.transDX = transDX;
        this.transDY = transDY;
    }
}