public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    if (!isItemVisible(row, column, dataset)) {
        return;
    }

    if (!(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
        return;
    }

    StatisticalCategoryDataset statDataset = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateX1(domainAxis, dataArea, plot, dataset, row, column, state);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    drawStandardDeviationLines(g2, statDataset, row, column, pass, orientation, x1, y1, dataArea, plot, rangeAxis);

    Shape hotspot = drawShapes(g2, row, column, pass, orientation, x1, y1, dataset);

    drawItemLine(g2, statDataset, row, column, pass, orientation, x1, y1, dataArea, plot, rangeAxis, domainAxis);

    addEntityToCollection(state, hotspot, dataset, row, column, x1, y1);
}

private boolean isItemVisible(int row, int column, CategoryDataset dataset) {
    return getItemVisible(row, column) && dataset instanceof StatisticalCategoryDataset;
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return 0;
    }
    int visibleRowCount = state.getVisibleSeriesCount();

    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private void drawStandardDeviationLines(Graphics2D g2, StatisticalCategoryDataset statDataset, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea, CategoryPlot plot, ValueAxis rangeAxis) {
    // method body
}

private Shape drawShapes(Graphics2D g2, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, CategoryDataset dataset) {
    // method body
}

private void drawItemLine(Graphics2D g2, StatisticalCategoryDataset statDataset, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea, CategoryPlot plot, ValueAxis rangeAxis, CategoryAxis domainAxis) {
    // method body
}

private void addEntityToCollection(CategoryItemRendererState state, Shape hotspot, CategoryDataset dataset, int row, int column, double x1, double y1) {
    // method body
}