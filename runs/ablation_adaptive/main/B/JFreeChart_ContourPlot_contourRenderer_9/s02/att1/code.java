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

    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

    double[] x = data.getXValues();
    double[] y = data.getYValues();
    Number[] zNumber = data.getZValues();

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();

    int iMax = xIndex[xIndex.length - 1];
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        TranslatedPoint translatedPoint = getTranslatedPoint(i, iMax, k, x, y, indexX, dataArea, horizontalAxis, verticalAxis, horizInverted, vertInverted);
        rect.setRect(translatedPoint.transX, translatedPoint.transY, translatedPoint.transDX, translatedPoint.transDY);

        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
            g2.fill(rect);
        } else if (this.missingPaint != null) {
            g2.setPaint(this.missingPaint);
            g2.fill(rect);
        }

        Rectangle2D.Double entityArea = rect;
        if (entities != null) {
            addEntity(entities, data, k, entityArea);
        }

        updateCrosshairState(crosshairState, plot, x[k], y[k], translatedPoint.transX, translatedPoint.transY);
    }

    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void addEntity(EntityCollection entities, ContourDataset data, int k, Rectangle2D.Double entityArea) {
    String tip = getToolTipGenerator() != null ? this.toolTipGenerator.generateToolTip(data, k) : "";
    ContourEntity entity = new ContourEntity((Rectangle2D.Double) entityArea.clone(), tip, null);
    entity.setIndex(k);
    entities.add(entity);
}

private void updateCrosshairState(CrosshairState crosshairState, ContourPlot plot, double x, double y, double transX, double transY) {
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

private TranslatedPoint getTranslatedPoint(int i, int iMax, int k, double[] x, double[] y, int[] indexX, Rectangle2D dataArea, ValueAxis horizontalAxis, ValueAxis verticalAxis, boolean horizInverted, boolean vertInverted) {
    TranslatedPoint translatedPoint = new TranslatedPoint();
    if (indexX[i] == k) {
        translatedPoint = getTranslatedPointForNewColumn(i, iMax, k, x, indexX, dataArea, horizontalAxis, horizInverted);
    } else if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == x.length - 1) {
        translatedPoint = getTranslatedPointForEndOfColumn(k, y, dataArea, verticalAxis, vertInverted);
    } else {
        translatedPoint = getTranslatedPointForMiddleOfColumn(k, y, dataArea, verticalAxis, vertInverted);
    }
    return translatedPoint;
}

private TranslatedPoint getTranslatedPointForNewColumn(int i, int iMax, int k, double[] x, int[] indexX, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
    TranslatedPoint translatedPoint = new TranslatedPoint();
    translatedPoint.transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
    if (i == 0) {
        translatedPoint.transXm1 = translatedPoint.transX;
        translatedPoint.transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    } else if (i == iMax) {
        translatedPoint.transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
        translatedPoint.transXp1 = translatedPoint.transX;
    } else {
        translatedPoint.transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
    }
    translatedPoint.transDXm1 = Math.abs(0.5 * (translatedPoint.transX - translatedPoint.transXm1));
    translatedPoint.transDXp1 = Math.abs(0.5 * (translatedPoint.transX - translatedPoint.transXp1));
    translatedPoint.transX -= horizInverted ? translatedPoint.transDXp1 : translatedPoint.transDXm1;
    translatedPoint.transDX = translatedPoint.transDXm1 + translatedPoint.transDXp1;
    return translatedPoint;
}

private TranslatedPoint getTranslatedPointForMiddleOfColumn(int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis, boolean vertInverted) {
    TranslatedPoint translatedPoint = new TranslatedPoint();
    translatedPoint.transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    translatedPoint.transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
    translatedPoint.transDYm1 = translatedPoint.transDYp1;
    translatedPoint.transDYp1 = Math.abs(0.5 * (translatedPoint.transY - translatedPoint.transYp1));
    translatedPoint.transY -= vertInverted ? translatedPoint.transDYm1 : translatedPoint.transDYp1;
    translatedPoint.transDY = translatedPoint.transDYm1 + translatedPoint.transDYp1;
    return translatedPoint;
}

private TranslatedPoint getTranslatedPointForEndOfColumn(int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis, boolean vertInverted) {
    TranslatedPoint translatedPoint = new TranslatedPoint();
    translatedPoint.transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    translatedPoint.transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
    translatedPoint.transYp1 = translatedPoint.transY;
    translatedPoint.transDYm1 = Math.abs(0.5 * (translatedPoint.transY - translatedPoint.transYm1));
    translatedPoint.transDYp1 = Math.abs(0.5 * (translatedPoint.transY - translatedPoint.transYp1));
    translatedPoint.transY -= vertInverted ? translatedPoint.transDYm1 : translatedPoint.transDYp1;
    translatedPoint.transDY = translatedPoint.transDYm1 + translatedPoint.transDYp1;
    return translatedPoint;
}

private class TranslatedPoint {
    double transX;
    double transXm1;
    double transXp1;
    double transDXm1;
    double transDXp1;
    double transDX;
    double transY;
    double transYm1;
    double transYp1;
    double transDYm1;
    double transDYp1;
    double transDY;
}