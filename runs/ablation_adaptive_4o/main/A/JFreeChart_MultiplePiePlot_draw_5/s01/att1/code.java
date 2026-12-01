public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustAreaForInsets(area);
    drawBackgroundAndOutline(g2, area);

    if (isDatasetEmpty()) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = calculatePieCount();
    Dimension gridDimensions = calculateGridDimensions(pieCount, area);
    prefetchSectionPaints();

    drawPies(g2, area, info, pieCount, gridDimensions);
}

private void adjustAreaForInsets(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private void drawBackgroundAndOutline(Graphics2D g2, Rectangle2D area) {
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private boolean isDatasetEmpty() {
    return DatasetUtilities.isEmptyOrNull(this.dataset);
}

private int calculatePieCount() {
    return this.dataExtractOrder == TableOrder.BY_ROW ? this.dataset.getRowCount() : this.dataset.getColumnCount();
}

private Dimension calculateGridDimensions(int pieCount, Rectangle2D area) {
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / displayCols);

    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        return new Dimension(displayRows, displayCols);
    }
    return new Dimension(displayCols, displayRows);
}

private void drawPies(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info, int pieCount, Dimension gridDimensions) {
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = (int) area.getWidth() / gridDimensions.width;
    int height = (int) area.getHeight() / gridDimensions.height;

    int diff = (gridDimensions.height * gridDimensions.width) - pieCount;
    int xOffset = 0;

    for (int pieIndex = 0, row = 0, column = 0; pieIndex < pieCount; pieIndex++) {
        Rectangle rect = calculatePieBounds(x, y, width, height, row, column, xOffset);
        setupPieChart(pieIndex);
        drawPieChart(g2, rect, info, pieIndex);

        column++;
        if (column == gridDimensions.width) {
            column = 0;
            row++;
            if (row == gridDimensions.height - 1 && diff != 0) {
                xOffset = (diff * width) / 2;
            }
        }
    }
}

private Rectangle calculatePieBounds(int x, int y, int width, int height, int row, int column, int xOffset) {
    return new Rectangle(x + xOffset + (width * column), y + (height * row), width, height);
}

private void setupPieChart(int pieIndex) {
    String title = getPieTitle(pieIndex);
    this.pieChart.setTitle(title);

    PieDataset pieDataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);

    updateSectionColors(pieDataset, piePlot);
}

private String getPieTitle(int pieIndex) {
    return this.dataExtractOrder == TableOrder.BY_ROW
            ? this.dataset.getRowKey(pieIndex).toString()
            : this.dataset.getColumnKey(pieIndex).toString();
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset baseDataset = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    return this.limit > 0.0
            ? DatasetUtilities.createConsolidatedPieDataset(baseDataset, this.aggregatedItemsKey, this.limit)
            : baseDataset;
}

private void updateSectionColors(PieDataset pieDataset, PiePlot piePlot) {
    for (int i = 0; i < pieDataset.getItemCount(); i++) {
        Comparable key = pieDataset.getKey(i);
        Paint paint = key.equals(this.aggregatedItemsKey) ? this.aggregatedItemsPaint : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, paint);
    }
}

private void drawPieChart(Graphics2D g2, Rectangle rect, PlotRenderingInfo info, int pieIndex) {
    ChartRenderingInfo subinfo = (info != null) ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);

    if (info != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}