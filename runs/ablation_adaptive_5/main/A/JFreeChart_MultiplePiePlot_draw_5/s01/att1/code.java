public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = getPieCount();
    GridDimensions grid = calculateGridDimensions(pieCount, area);

    prefetchSectionPaints();
    drawPies(g2, area, info, pieCount, grid);
}

private int getPieCount() {
    return this.dataExtractOrder == TableOrder.BY_ROW
            ? this.dataset.getRowCount()
            : this.dataset.getColumnCount();
}

private GridDimensions calculateGridDimensions(int pieCount,
                                               Rectangle2D area) {
    int columns = (int) Math.ceil(Math.sqrt(pieCount));
    int rows = (int) Math.ceil((double) pieCount / columns);

    if (columns > rows && area.getWidth() < area.getHeight()) {
        int temporary = columns;
        columns = rows;
        rows = temporary;
    }

    return new GridDimensions(rows, columns);
}

private void drawPies(Graphics2D g2,
                      Rectangle2D area,
                      PlotRenderingInfo info,
                      int pieCount,
                      GridDimensions grid) {

    int x = (int) area.getX();
    int y = (int) area.getY();
    int cellWidth = (int) area.getWidth() / grid.columns;
    int cellHeight = (int) area.getHeight() / grid.rows;
    int unusedCells = grid.rows * grid.columns - pieCount;

    Rectangle pieArea = new Rectangle();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        int row = pieIndex / grid.columns;
        int column = pieIndex % grid.columns;
        int xOffset = calculateLastRowOffset(
                row, grid.rows, unusedCells, cellWidth);

        pieArea.setBounds(
                x + xOffset + cellWidth * column,
                y + cellHeight * row,
                cellWidth,
                cellHeight);

        preparePieChart(pieIndex);
        drawPieChart(g2, pieArea, info);
    }
}

private int calculateLastRowOffset(int row,
                                   int rowCount,
                                   int unusedCells,
                                   int cellWidth) {
    if (row == rowCount - 1 && unusedCells > 0) {
        return unusedCells * cellWidth / 2;
    }
    return 0;
}

private void preparePieChart(int pieIndex) {
    this.pieChart.setTitle(getPieTitle(pieIndex));

    PieDataset pieDataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();

    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);
    applySectionPaints(piePlot, pieDataset);
}

private String getPieTitle(int pieIndex) {
    Comparable key = this.dataExtractOrder == TableOrder.BY_ROW
            ? this.dataset.getRowKey(pieIndex)
            : this.dataset.getColumnKey(pieIndex);
    return key.toString();
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset pieDataset = new CategoryToPieDataset(
            this.dataset, this.dataExtractOrder, pieIndex);

    if (this.limit <= 0.0) {
        return pieDataset;
    }

    return DatasetUtilities.createConsolidatedPieDataset(
            pieDataset, this.aggregatedItemsKey, this.limit);
}

private void applySectionPaints(PiePlot piePlot, PieDataset pieDataset) {
    for (int itemIndex = 0;
         itemIndex < pieDataset.getItemCount();
         itemIndex++) {

        Comparable key = pieDataset.getKey(itemIndex);
        Paint paint = key.equals(this.aggregatedItemsKey)
                ? this.aggregatedItemsPaint
                : (Paint) this.sectionPaints.get(key);

        piePlot.setSectionPaint(key, paint);
    }
}

private void drawPieChart(Graphics2D g2,
                          Rectangle pieArea,
                          PlotRenderingInfo info) {
    ChartRenderingInfo subInfo = info == null
            ? null
            : new ChartRenderingInfo();

    this.pieChart.draw(g2, pieArea, subInfo);

    if (info != null) {
        info.getOwner()
                .getEntityCollection()
                .addAll(subInfo.getEntityCollection());
        info.addSubplotInfo(subInfo.getPlotInfo());
    }
}

private static final class GridDimensions {

    private final int rows;
    private final int columns;

    private GridDimensions(int rows, int columns) {
        this.rows = rows;
        this.columns = columns;
    }
}