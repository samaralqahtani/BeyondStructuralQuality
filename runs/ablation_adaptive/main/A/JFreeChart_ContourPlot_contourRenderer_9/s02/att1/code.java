public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    EntityCollection entities = getEntities(info);
    Rectangle2D.Double rect = new Rectangle2D.Double();

    Object antiAlias = setupGraphics(g2);

    double[] x = getValues(data.getXValues());
    double[] y = getValues(data.getYValues());
    Number[] zNumber = data.getZValues();

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = isHorizInverted(horizontalAxis);

    int iMax = xIndex[xIndex.length - 1];
    for (int k = 0; k < x.length; k++) {
        int i = xIndex[k];
        if (indexX[i] == k) {
            handleNewColumn(i, iMax, x, k, dataArea, horizontalAxis, horizInverted, y, verticalAxis, vertInverted, rect, zNumber, colorBar, g2, entities, data, plot, crosshairState);
        } else {
            handleExistingColumn(i, indexX, k, x, y, dataArea, horizontalAxis, verticalAxis, vertInverted, rect, zNumber, colorBar, g2, entities, data, plot, crosshairState);
        }
    }

    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private Object setupGraphics(Graphics2D g2) {
    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
    return antiAlias;
}

private double[] getValues(Number[] numbers) {
    double[] values = new double[numbers.length];
    for (int i = 0; i < values.length; i++) {
        values[i] = numbers[i].doubleValue();
    }
    return values;
}

private boolean isHorizInverted(ValueAxis horizontalAxis) {
    return horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();
}

private void handleNewColumn(int i, int iMax, double[] x, int k, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted, double[] y, ValueAxis verticalAxis, boolean vertInverted, Rectangle2D.Double rect, Number[] zNumber, ColorBar colorBar, Graphics2D g2, EntityCollection entities, ContourDataset data, ContourPlot plot, CrosshairState crosshairState) {
    // code for handling new column
}

private void handleExistingColumn(int i, int[] indexX, int k, double[] x, double[] y, Rectangle2D dataArea, ValueAxis horizontalAxis, ValueAxis verticalAxis, boolean vertInverted, Rectangle2D.Double rect, Number[] zNumber, ColorBar colorBar, Graphics2D g2, EntityCollection entities, ContourDataset data, ContourPlot plot, CrosshairState crosshairState) {
    // code for handling existing column
}