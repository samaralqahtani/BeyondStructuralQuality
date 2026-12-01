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

    // Retrieve data points
    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();

    double[] x = convertToDoubleArray(xNumber);
    double[] y = convertToDoubleArray(yNumber);

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = (horizontalAxis instanceof NumberAxis) && ((NumberAxis) horizontalAxis).isInverted();

    processDataPoints(g2, dataArea, plot, horizontalAxis, verticalAxis, colorBar, entities, crosshairState, x, y, zNumber, xIndex, indexX, vertInverted, horizInverted);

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

private void processDataPoints(Graphics2D g2,
                               Rectangle2D dataArea,
                               ContourPlot plot,
                               ValueAxis horizontalAxis,
                               ValueAxis verticalAxis,
                               ColorBar colorBar,
                               EntityCollection entities,
                               CrosshairState crosshairState,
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
        AxisTransformations transformations = calculateTransformations(k, i, iMax, x, y, horizontalAxis, verticalAxis, dataArea, indexX, horizInverted, vertInverted);

        rect.setRect(transformations.transX, transformations.transY, transformations.transDX, transformations.transDY);

        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        } else if (plot.getMissingPaint() != null) {
            g2.setPaint(plot.getMissingPaint());
        }
        g2.fill(rect);

        addEntity(entities, rect, plot, data, k);
        updateCrosshair(crosshairState, plot, x[k], y[k], transformations.transX, transformations.transY);
    }
}

private AxisTransformations calculateTransformations(int k, int i, int iMax, double[] x, double[] y, ValueAxis horizontalAxis, ValueAxis verticalAxis, Rectangle2D dataArea, int[] indexX, boolean horizInverted, boolean vertInverted) {
    double transX, transDX, transY, transDY;
    double transXm1, transXp1, transDXm1, transDXp1;
    double transYm1, transYp1, transDYm1, transDYp1;

    transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);

    if (i == 0) {
        transXm1 = transX;
        transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    } else if (i == iMax) {
        transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        transXp1 = transX;
    } else {
        transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    }

    transDXm1 = Math.abs(0.5 * (transX - transXm1));
    transDXp1 = Math.abs(0.5 * (transX - transXp1));
    transDX = transDXm1 + transDXp1;

    if (horizInverted) {
        transX -= transDXp1;
    } else {
        transX -= transDXm1;
    }

    if (k == 0) {
        transYm1 = transY;
        transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    } else if (k == y.length - 1) {
        transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        transYp1 = transY;
    } else {
        transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
        transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    }

    transDYm1 = Math.abs(0.5 * (transY - transYm1));
    transDYp1 = Math.abs(0.5 * (transY - transYp1));
    transDY = transDYm1 + transDYp1;

    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }

    return new AxisTransformations(transX, transDX, transY, transDY);
}

private void addEntity(EntityCollection entities, Rectangle2D rect, ContourPlot plot, ContourDataset data, int index) {
    if (entities != null) {
        String tooltip = (plot.getToolTipGenerator() != null) ? plot.getToolTipGenerator().generateToolTip(data, index) : null;
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tooltip, null);
        entity.setIndex(index);
        entities.add(entity);
    }
}

private void updateCrosshair(CrosshairState crosshairState, ContourPlot plot, double x, double y, double transX, double transY) {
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
    final double transX, transDX, transY, transDY;

    AxisTransformations(double transX, double transDX, double transY, double transDY) {
        this.transX = transX;
        this.transDX = transDX;
        this.transY = transY;
        this.transDY = transDY;
    }
}