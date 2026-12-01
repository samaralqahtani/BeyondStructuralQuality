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
    PieGrid grid = new PieGrid(area, pieCount);
    prefetchSectionPaints();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        drawPie(g2, grid.getBounds(pieIndex), pieIndex, info);
    }
}

private int getPieCount() {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowCount();
    }
    return this.dataset.getColumnCount();
}

private void drawPie(Graphics2D g2,
                     Rectangle bounds,
                     int pieIndex,
                     PlotRenderingInfo info) {

    this.pieChart.setTitle(getPieTitle(pieIndex));

    PieDataset pieDataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    configurePiePlot(piePlot, pieDataset, pieIndex);

    ChartRenderingInfo chartInfo = null;
    if (info != null) {
        chartInfo = new ChartRenderingInfo();
    }

    this.pieChart.draw(g2, bounds, chartInfo);
    addRenderingInfo(info, chartInfo);
}

private String getPieTitle(int pieIndex) {
    Comparable key;
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        key = this.dataset.getRowKey(pieIndex);
    }
    else {
        key = this.dataset.getColumnKey(pieIndex);
    }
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

private void configurePiePlot(PiePlot piePlot,
                              PieDataset pieDataset,
                              int pieIndex) {

    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);

    for (int itemIndex = 0;
         itemIndex < pieDataset.getItemCount();
         itemIndex++) {

        Comparable key = pieDataset.getKey(itemIndex);
        piePlot.setSectionPaint(key, getSectionPaint(key));
    }
}

private Paint getSectionPaint(Comparable key) {
    if (key.equals(this.aggregatedItemsKey)) {
        return this.aggregatedItemsPaint;
    }
    return (Paint) this.sectionPaints.get(key);
}

private void addRenderingInfo(PlotRenderingInfo plotInfo,
                              ChartRenderingInfo chartInfo) {

    if (plotInfo == null) {
        return;
    }

    plotInfo.getOwner().getEntityCollection().addAll(
            chartInfo.getEntityCollection());
    plotInfo.addSubplotInfo(chartInfo.getPlotInfo());
}

private static class PieGrid {

    private final int x;
    private final int y;
    private final int rows;
    private final int columns;
    private final int cellWidth;
    private final int cellHeight;
    private final int emptyCells;

    PieGrid(Rectangle2D area, int pieCount) {
        int calculatedColumns = (int) Math.ceil(Math.sqrt(pieCount));
        int calculatedRows = (int) Math.ceil(
                (double) pieCount / (double) calculatedColumns);

        if (calculatedColumns > calculatedRows
                && area.getWidth() < area.getHeight()) {
            int temporary = calculatedColumns;
            calculatedColumns = calculatedRows;
            calculatedRows = temporary;
        }

        this.x = (int) area.getX();
        this.y = (int) area.getY();
        this.rows = calculatedRows;
        this.columns = calculatedColumns;
        this.cellWidth = ((int) area.getWidth()) / this.columns;
        this.cellHeight = ((int) area.getHeight()) / this.rows;
        this.emptyCells = (this.rows * this.columns) - pieCount;
    }

    Rectangle getBounds(int pieIndex) {
        int row = pieIndex / this.columns;
        int column = pieIndex % this.columns;
        int xOffset = 0;

        if (row == this.rows - 1 && this.emptyCells != 0) {
            xOffset = (this.emptyCells * this.cellWidth) / 2;
        }

        return new Rectangle(
                this.x + xOffset + (this.cellWidth * column),
                this.y + (this.cellHeight * row),
                this.cellWidth,
                this.cellHeight);
    }
}