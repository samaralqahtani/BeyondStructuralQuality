private void drawBarShadow(Graphics2D g2, Rectangle2D bar, double positiveBase, double negativeBase, double value, int row, int column, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        boolean pegToBase = (value > 0.0 && positiveBase == getBase()) || (value <= 0.0 && negativeBase == getBase());
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, CategoryItemRendererState state, CategoryDataset dataset) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}