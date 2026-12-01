public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    Rectangle2D.Double rect = new Rectangle2D.Double();

    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

    double[] x = DatasetUtilities.createNumberArray(data.getXValues());
    double[] y = DatasetUtilities.createNumberArray(data.getYValues());
    Number[] zNumber = data.getZValues();

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();

    int iMax = xIndex[xIndex.length - 1];
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        if (indexX[i] == k) {
            double[] transXValues = calculateTransXValues(i, iMax, x, k, indexX, dataArea, horizontalAxis, horizInverted);
            double transY = calculateTransY(k, y, dataArea, verticalAxis);

            rect.setRect(transXValues[0], transY, transXValues[1], calculateTransDY(transY, y, k, dataArea, verticalAxis, vertInverted));
            fillRectangle(g2, colorBar, zNumber, k, rect, this.missingPaint);

            if (entities != null) {
                addEntity(entities, data, k, rect);
            }

            updateCrosshairState(crosshairState, plot, x, y, k, transXValues[0], transY);
        }
    }

    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
}

private double[] calculateTransXValues(int i, int iMax, double[] x, int k, int[] indexX, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
    double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    double transXm1 = i == 0 ? transX : horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
    double transXp1 = i == iMax ? transX : horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    double transDXm1 = Math.abs(0.5 * (transX - transXm1));
    double transDXp1 = Math.abs(0.5 * (transX - transXp1));

    if (horizInverted) {
        transX -= transDXp1;
    } else {
        transX -= transDXm1;
    }

    return new double[]{transX, transDXm1 + transDXp1};
}

private double calculateTransY(int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis) {
    return verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
}

private double calculateTransDY(double transY, double[] y, int k, Rectangle2D dataArea, ValueAxis verticalAxis, boolean vertInverted) {
    double transYm1 = transY;
    double transYp1 = k + 1 == y.length ? transY : verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    double transDYm1 = Math.abs(0.5 * (transY - transYm1));
    double transDYp1 = Math.abs(0.5 * (transY - transYp1));

    if (vertInverted) {
        transY -= transDYm1;
    } else {
        transY -= transDYp1;
    }

    return transDYm1 + transDYp1;
}

private void fillRectangle(Graphics2D g2, ColorBar colorBar, Number[] zNumber, int k, Rectangle2D.Double rect, Paint missingPaint) {
    if (zNumber[k] != null) {
        g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
        g2.fill(rect);
    } else if (missingPaint != null) {
        g2.setPaint(missingPaint);
        g2.fill(rect);
    }
}

private void addEntity(EntityCollection entities, ContourDataset data, int k, Rectangle2D.Double rect) {
    String tip = null;
    if (getToolTipGenerator() != null) {
        tip = this.toolTipGenerator.generateToolTip(data, k);
    }

    ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, null);
    entity.setIndex(k);
    entities.add(entity);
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