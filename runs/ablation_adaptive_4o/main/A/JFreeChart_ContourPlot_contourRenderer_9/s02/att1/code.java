public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    EntityCollection entities = setupEntityCollection(info);
    Object originalAntiAlias = disableAntiAliasing(g2);

    Number[] xNumber = data.getXValues();
    Number[] yNumber = data.getYValues();
    Number[] zNumber = data.getZValues();
    double[] x = convertToDoubleArray(xNumber);
    double[] y = convertToDoubleArray(yNumber);

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = isAxisInverted(verticalAxis);
    boolean horizInverted = isAxisInverted(horizontalAxis);

    double transX = 0.0, transDX = 0.0, transY = 0.0, transDY = 0.0;
    int iMax = xIndex[xIndex.length - 1];
    Rectangle2D.Double rect = new Rectangle2D.Double();

    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        if (indexX[i] == k) {
            transX = calculateTransX(horizontalAxis, dataArea, x, indexX, i, k, iMax, horizInverted);
            transDX = calculateTransDX(horizontalAxis, dataArea, x, indexX, i, k, iMax);
            transY = calculateTransY(verticalAxis, dataArea, y, k, vertInverted);
            transDY = calculateTransDY(verticalAxis, dataArea, y, k);
        } else {
            transY = calculateTransY(verticalAxis, dataArea, y, k, vertInverted);
            transDY = calculateTransDY(verticalAxis, dataArea, y, k);
        }

        rect.setRect(transX, transY, transDX, transDY);
        fillRectangle(g2, colorBar, zNumber[k], rect);

        if (entities != null) {
            addEntity(entities, data, k, rect);
        }

        updateCrosshairState(plot, crosshairState, x[k], y[k], transX, transY);
    }

    restoreAntiAliasing(g2, originalAntiAlias);
}

private EntityCollection setupEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private Object disableAntiAliasing(Graphics2D g2) {
    Object originalAntiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
    return originalAntiAlias;
}

private void restoreAntiAliasing(Graphics2D g2, Object originalAntiAlias) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, originalAntiAlias);
}

private double[] convertToDoubleArray(Number[] numbers) {
    return Arrays.stream(numbers).mapToDouble(Number::doubleValue).toArray();
}

private boolean isAxisInverted(ValueAxis axis) {
    return (axis instanceof NumberAxis) && ((NumberAxis) axis).isInverted();
}

private double calculateTransX(ValueAxis axis, Rectangle2D dataArea, double[] x, int[] indexX, int i, int k, int iMax, boolean horizInverted) {
    double transX = axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transDXm1 = 0.0, transDXp1 = 0.0;

    if (i == 0 || i == iMax) {
        double transXm1 = (i == 0) ? transX : axis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        double transXp1 = (i == iMax) ? transX : axis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        transDXm1 = Math.abs(0.5 * (transX - transXm1));
        transDXp1 = Math.abs(0.5 * (transX - transXp1));
    } else {
        double transXp1 = axis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
        transDXp1 = Math.abs(0.5 * (transX - transXp1));
    }

    return horizInverted ? transX - transDXp1 : transX - transDXm1;
}

private double calculateTransDX(ValueAxis axis, Rectangle2D dataArea, double[] x, int[] indexX, int i, int k, int iMax) {
    double transXm1 = (i == 0) ? axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) : axis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
    double transXp1 = (i == iMax) ? axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) : axis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    double transDXm1 = Math.abs(0.5 * (axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - transXm1));
    double transDXp1 = Math.abs(0.5 * (axis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - transXp1));
    return transDXm1 + transDXp1;
}

private double calculateTransY(ValueAxis axis, Rectangle2D dataArea, double[] y, int k, boolean vertInverted) {
    double transY = axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transDYm1 = (k > 0) ? Math.abs(0.5 * (transY - axis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT))) : 0.0;
    double transDYp1 = (k < y.length - 1) ? Math.abs(0.5 * (transY - axis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT))) : 0.0;
    return vertInverted ? transY - transDYm1 : transY - transDYp1;
}

private double calculateTransDY(ValueAxis axis, Rectangle2D dataArea, double[] y, int k) {
    double transDYm1 = (k > 0) ? Math.abs(0.5 * (axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT) - axis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT))) : 0.0;
    double transDYp1 = (k < y.length - 1) ? Math.abs(0.5 * (axis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT) - axis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT))) : 0.0;
    return transDYm1 + transDYp1;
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