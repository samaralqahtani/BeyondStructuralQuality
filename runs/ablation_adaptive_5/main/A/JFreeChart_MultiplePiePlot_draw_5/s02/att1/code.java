public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    prepareDrawingArea(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = getPieCount();
    GridLayout layout = createGridLayout(area, pieCount);

    prefetchSectionPaints();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        Rectangle pieArea = layout.getCellBounds(pieIndex, pieCount);
        drawPie(g2, pieArea, pieIndex, info);
    }
}

private void prepareDrawingArea(Graphics2D g2, Rectangle2D area) {
    getInsets().trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private int getPieCount() {
    return this.dataExtractOrder == TableOrder.BY_ROW
            ? this.dataset.getRowCount()
            : this.dataset.getColumnCount();
}

private GridLayout createGridLayout(Rectangle2D area, int pieCount) {
    int columns = (int) Math.ceil(Math.sqrt(pieCount));
    int rows = (int) Math.ceil((double) pieCount / columns);

    if (columns > rows && area.getWidth() < area.getHeight()) {
        int temporary = columns;
        columns = rows;
        rows = temporary;
    }

    return new GridLayout(area, rows, columns);
}

private void drawPie(Graphics2D g2,
                     Rectangle pieArea,
                     int pieIndex,
                     PlotRenderingInfo info) {

    this.pieChart.setTitle(getPieTitle(pieIndex));

    PieDataset pieDataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();

    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);
    applySectionPaints(piePlot, pieDataset);

    ChartRenderingInfo subInfo = info == null
            ? null
            : new ChartRenderingInfo();

    this.pieChart.draw(g2, pieArea, subInfo);

    if (info != null) {
        mergeRenderingInfo(info, subInfo);
    }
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
    for (int itemIndex = 0; itemIndex < pieDataset.getItemCount(); itemIndex++) {
        Comparable key = pieDataset.getKey(itemIndex);
        Paint paint = key.equals(this.aggregatedItemsKey)
                ? this.aggregatedItemsPaint
                : (Paint) this.sectionPaints.get(key);

        piePlot.setSectionPaint(key, paint);
    }
}

private void mergeRenderingInfo(PlotRenderingInfo info,
                                ChartRenderingInfo subInfo) {
    info.getOwner()
            .getEntityCollection()
            .addAll(subInfo.getEntityCollection());
    info.addSubplotInfo(subInfo.getPlotInfo());
}

private static final class GridLayout {

    private final int x;
    private final int y;
    private final int rows;
    private final int columns;
    private final int cellWidth;
    private final int cellHeight;

    private GridLayout(Rectangle2D area, int rows, int columns) {
        this.x = (int) area.getX();
        this.y = (int) area.getY();
        this.rows = rows;
        this.columns = columns;
        this.cellWidth = (int) area.getWidth() / columns;
        this.cellHeight = (int) area.getHeight() / rows;
    }

    private Rectangle getCellBounds(int index, int itemCount) {
        int row = index / this.columns;
        int column = index % this.columns;
        int xOffset = getLastRowOffset(row, itemCount);

        return new Rectangle(
                this.x + xOffset + this.cellWidth * column,
                this.y + this.cellHeight * row,
                this.cellWidth,
                this.cellHeight);
    }

    private int getLastRowOffset(int row, int itemCount) {
        if (row != this.rows - 1) {
            return 0;
        }

        int emptyCells = this.rows * this.columns - itemCount;
        return emptyCells * this.cellWidth / 2;
    }
}