public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    EntityCollection entities = getEntityCollection(info);
    Rectangle2D.Double rect = new Rectangle2D.Double();

    disableAntiAliasing(g2);

    double[] x = getXValues(data);
    double[] y = getYValues(data);
    Number[] zNumber = data.getZValues();

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = isHorizInverted(horizontalAxis);

    double transX, transXm1, transXp1, transDXm1, transDXp1, transDX;
    double transY, transYm1, transYp1, transDYm1, transDYp1, transDY;
    int iMax = xIndex[xIndex.length - 1];
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        if (indexX[i] == k) { // this is a new column
            transX = calculateTransX(i, iMax, x, k, dataArea, horizontalAxis, horizInverted);
            transDX = calculateTransDX(transX, transXm1, transXp1);

            transY = calculateTransY(y, k, dataArea, verticalAxis, vertInverted);
            transDY = calculateTransDY(transY, transYm1, transYp1);
        } else {
            transY = calculateTransYEndOfColumn(i, indexX, y, k, x, dataArea, verticalAxis, vertInverted);
            transDY = calculateTransDY(transY, transYm1, transYp1);
        }

        rect.setRect(transX, transY, transDX, transDY);
        fillRectangle(g2, zNumber, k, rect);

        addEntity(entities, data, k, rect);
        updateCrosshairState(crosshairState, plot, x, y, k, transX, transY);
    }

    restoreAntiAliasing(g2);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void disableAntiAliasing(Graphics2D g2) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
}

private double[] getXValues(ContourDataset data) {
    return Arrays.stream(data.getXValues()).mapToDouble(Number::doubleValue).toArray();
}

private double[] getYValues(ContourDataset data) {
    return Arrays.stream(data.getYValues()).mapToDouble(Number::doubleValue).toArray();
}

private boolean isHorizInverted(ValueAxis horizontalAxis) {
    return horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();
}

private double calculateTransX(int i, int iMax, double[] x, int k, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transXm1 = i == 0 ? transX : horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
    double transXp1 = i == iMax ? transX : horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    double transDXm1 = Math.abs(0.5 * (transX - transXm1));
    double transDXp1 = Math.abs(0.5 * (transX - transXp1));
    return horizInverted ? transX - transDXp1 : transX - transDXm1;
}

private double calculateTransDX(double transX, double transXm1, double transXp1) {
    double transDXm1 = Math.abs(0.5 * (transX - transXm1));
    double transDXp1 = Math.abs(0.5 * (transX - transXp1));
    return transDXm1 + transDXp1;
}

private double calculateTransY(double[] y, int k, Rectangle2D dataArea, ValueAxis verticalAxis, boolean vertInverted) {
    double transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    double transYm1 = transY;
    double transYp1 = k + 1 == y.length ? transY : verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    double transDYm1 = Math.abs(0.5 * (transY - transYm1));
    double transDYp1 = Math.abs(0.5 * (transY - transYp1));
    return vertInverted ? transY - transDYm1 : transY - transDYp1;
}

private double calculateTransDY(double transY, double transYm1, double transYp1) {
    double transDYm1 = Math.abs(0.5 * (transY - transYm1));
    double transDYp1 = Math.abs(0.5 * (transY - transYp1));
    return transDYm1 + transDYp1;
}

private void fillRectangle(Graphics2D g2, Number[] zNumber, int k, Rectangle2D.Double rect) {
    if (zNumber[k] != null) {
        g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        g2.fill(rect);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rect);
    }
}

private void addEntity(EntityCollection entities, ContourDataset data, int k, Rectangle2D.Double rect) {
    if (entities != null) {
        String tip = getToolTipGenerator() != null ? this.toolTipGenerator.generateToolTip(data, k) : "";
        ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, null);
        entity.setIndex(k);
        entities.add(entity);
    }
}

private void updateCrosshairState(CrosshairState crosshairState, ContourPlot plot, double[] x, double[] y, int k, double transX, double transY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(x[k], y[k], transX, transY, PlotOrientation.VERTICAL);
        } else {
            crosshairState.updateCrosshairX(transX);
        }
    } else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(transY);
    }
}

private void restoreAntiAliasing(Graphics2D g2) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
}