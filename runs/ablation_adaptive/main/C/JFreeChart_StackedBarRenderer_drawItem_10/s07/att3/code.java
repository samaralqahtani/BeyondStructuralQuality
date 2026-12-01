private double[] calculateBaseValues(CategoryDataset dataset, int row, int column, double value, CategoryItemRendererState state) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                double total = DataUtilities.calculateColumnTotal(dataset, column,
                        state.getVisibleSeriesArray());
                d = d / total;
            }
            if (d > 0) {
                positiveBase = positiveBase + d;
            }
            else {
                negativeBase = negativeBase + d;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private void drawBarShadow(Graphics2D g2, Rectangle2D bar, double positiveBase, double negativeBase, boolean positive, RectangleEdge barBase, int row, int column) {
    if (getShadowsVisible()) {
        boolean pegToBase = (positive && (positiveBase == getBase()))
                || (!positive && (negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, pegToBase);
    }
}