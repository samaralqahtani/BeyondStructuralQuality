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

    setAntiAliasing(g2, RenderingHints.VALUE_ANTIALIAS_OFF);

    double[] x = getDoubleValues(data.getXValues());
    double[] y = getDoubleValues(data.getYValues());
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
        if (indexX[i] == k) {
            transX = calculateTransX(i, iMax, x, k, indexX, dataArea, horizontalAxis, horizInverted);
            transDX = calculateTransDX(transX, transXm1, transXp1);
            transY = calculateTransY(k, y, dataArea, verticalAxis);
            transDY = calculateTransDY(transY, transYm1, transYp1, vertInverted);
        } else {
            transY = calculateTransY(k, y, dataArea, verticalAxis);
            transDY = calculateTransDY(transY, transYm1, transYp1, vertInverted);
        }

        rect.setRect(transX, transY, transDX, transDY);
        fillRectangle(g2, colorBar, zNumber, k, rect);

        addEntity(entities, data, k, rect);
        updateCrosshairState(crosshairState, plot, x, y, k, transX, transY);
    }

    setAntiAliasing(g2, RenderingHints.VALUE_ANTIALIAS_ON);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void setAntiAliasing(Graphics2D g2, Object value) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, value);
}

private double[] getDoubleValues(Number[] values) {
    double[] doubleValues = new double[values.length];
    for (int i = 0; i < doubleValues.length; i++) {
        doubleValues[i] = values[i].doubleValue();
    }
    return doubleValues;
}

private boolean isHorizInverted(ValueAxis horizontalAxis) {
    return horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();
}

private double calculateTransX(int i, int iMax, double[] x, int k, int[] indexX, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    if (i == 0) {
        transXm1 = transX;
        transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    } else if (i == iMax) {
        transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        transXp1 = transX;
    } else {
        transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    }

    if (horizInverted) {
        transX -= transDXp1;
    } else {
        transX -= transDXm1;
    }
    return transX;
}

private double calculateTransDX(double transX, double transXm1, double transXp1) {
    transDXm1 = Math.abs(0.5 * (transX - transXm1));
    transDXp1 = Math.abs(0.5 * (transX - transXp1));
    return transDXm1 + transDXp1;
}

private double calculateTransY(int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis) {
    return verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
}

private double calculateTransDY(double transY, double transYm1, double transYp1, boolean vertInverted) {
    transDYm1 = Math.abs(0.5 * (transY - transYm1));
    transDYp1 = Math.abs(0.5 * (transY - transYp1));
    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }
    return transDYm1 + transDYp1;
}

private void fillRectangle(Graphics2D g2, ColorBar colorBar, Number[] zNumber, int k, Rectangle2D.Double rect) {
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
        String tip = "";
        if (getToolTipGenerator() != null) {
            tip = this.toolTipGenerator.generateToolTip(data, k);
        }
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
    } else {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairY(transY);
        }
    }
}