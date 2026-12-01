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

    double transX = 0.0, transXm1 = 0.0, transXp1 = 0.0, transDXm1 = 0.0, transDXp1 = 0.0, transDX = 0.0;
    double transY = 0.0, transYm1 = 0.0, transYp1 = 0.0, transDYm1 = 0.0, transDYp1 = 0.0, transDY = 0.0;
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