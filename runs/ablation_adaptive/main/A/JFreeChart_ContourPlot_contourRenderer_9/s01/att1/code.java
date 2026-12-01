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

    setAntiAliasing(g2, RenderingHints.VALUE_ANTIALIAS_OFF);

    double[] x = getDoubleValues(data.getXValues());
    double[] y = getDoubleValues(data.getYValues());
    Number[] zNumber = data.getZValues();

    int[] xIndex = data.indexX();
    int[] indexX = data.getXIndices();
    boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
    boolean horizInverted = isHorizInverted(horizontalAxis);

    processValues(g2, dataArea, entities, rect, x, y, zNumber, xIndex, indexX, vertInverted, horizInverted, horizontalAxis, verticalAxis, colorBar, plot, crosshairState);

    setAntiAliasing(g2, RenderingHints.VALUE_ANTIALIAS_ON);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setAntiAliasing(Graphics2D g2, Object value) {
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, value);
}

private double[] getDoubleValues(Number[] numberValues) {
    double[] doubleValues = new double[numberValues.length];
    for (int i = 0; i < numberValues.length; i++) {
        doubleValues[i] = numberValues[i].doubleValue();
    }
    return doubleValues;
}

private boolean isHorizInverted(ValueAxis horizontalAxis) {
    return horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();
}

private void processValues(Graphics2D g2, Rectangle2D dataArea, EntityCollection entities, Rectangle2D.Double rect, double[] x, double[] y, Number[] zNumber, int[] xIndex, int[] indexX, boolean vertInverted, boolean horizInverted, ValueAxis horizontalAxis, ValueAxis verticalAxis, ColorBar colorBar, ContourPlot plot, CrosshairState crosshairState) {
    // The original for loop code goes here, but with the local variables removed and the methods extracted.
}