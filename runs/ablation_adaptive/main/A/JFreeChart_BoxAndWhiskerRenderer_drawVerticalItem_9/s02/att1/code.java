public void drawVerticalItem(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             CategoryDataset dataset,
                             int row,
                             int column) {

    BoxAndWhiskerCategoryDataset bawDataset = (BoxAndWhiskerCategoryDataset) dataset;

    double categoryStart = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryWidth = calculateCategoryWidth(domainAxis, dataArea, plot, column);
    double xx = calculateXx(state, dataArea, categoryStart, categoryWidth, row);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);

    RectangleEdge location = plot.getRangeAxisEdge();

    drawBox(g2, state, dataArea, location, bawDataset, row, column, xx);
    drawMean(g2, state, dataArea, location, bawDataset, row, column, xx);
    drawMedian(g2, state, dataArea, location, bawDataset, row, column, xx);
    drawOutliers(g2, state, dataArea, location, bawDataset, row, column, xx, itemPaint);

    if (state.getInfo() != null) {
        collectEntityInformation(state, dataset, row, column);
    }
}

private double calculateCategoryWidth(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column) {
    double categoryEnd = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    return categoryEnd - domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateXx(CategoryItemRendererState state, Rectangle2D dataArea, double categoryStart, double categoryWidth, int row) {
    double xx = categoryStart;
    int seriesCount = getRowCount();
    int categoryCount = getColumnCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        double usedWidth = (state.getBarWidth() * seriesCount) + (seriesGap * (seriesCount - 1));
        double offset = (categoryWidth - usedWidth) / 2;
        xx = xx + offset + (row * (state.getBarWidth() + seriesGap));
    } else {
        double offset = (categoryWidth - state.getBarWidth()) / 2;
        xx = xx + offset;
    }

    return xx;
}

private void drawBox(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, RectangleEdge location, BoxAndWhiskerCategoryDataset bawDataset, int row, int column, double xx) {
    // implementation of drawBox
}

private void drawMean(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, RectangleEdge location, BoxAndWhiskerCategoryDataset bawDataset, int row, int column, double xx) {
    // implementation of drawMean
}

private void drawMedian(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, RectangleEdge location, BoxAndWhiskerCategoryDataset bawDataset, int row, int column, double xx) {
    // implementation of drawMedian
}

private void drawOutliers(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, RectangleEdge location, BoxAndWhiskerCategoryDataset bawDataset, int row, int column, double xx, Paint itemPaint) {
    // implementation of drawOutliers
}

private void collectEntityInformation(CategoryItemRendererState state, CategoryDataset dataset, int row, int column) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, box);
    }
}