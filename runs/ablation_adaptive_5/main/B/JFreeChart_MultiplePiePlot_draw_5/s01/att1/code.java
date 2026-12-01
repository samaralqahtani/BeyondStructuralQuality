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
    int[] grid = calculateGrid(pieCount, area);
    int displayCols = grid[0];
    int displayRows = grid[1];

    prefetchSectionPaints();

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    int missingCells = displayRows * displayCols - pieCount;
    Rectangle pieArea = new Rectangle();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        int row = pieIndex / displayCols;
        int column = pieIndex % displayCols;
        int xOffset = getRowOffset(
                row, displayRows, missingCells, width);

        pieArea.setBounds(
                x + xOffset + width * column,
                y + height * row,
                width,
                height);

        drawPie(g2, pieArea, pieIndex, info);
    }
}

private int getPieCount() {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowCount();
    }
    return this.dataset.getColumnCount();
}

private int[] calculateGrid(int pieCount, Rectangle2D area) {
    int columns = (int) Math.ceil(Math.sqrt(pieCount));
    int rows = (int) Math.ceil((double) pieCount / (double) columns);

    if (columns > rows && area.getWidth() < area.getHeight()) {
        int temporary = columns;
        columns = rows;
        rows = temporary;
    }

    return new int[] {columns, rows};
}

private int getRowOffset(int row,
                         int rowCount,
                         int missingCells,
                         int cellWidth) {
    if (row == rowCount - 1 && missingCells != 0) {
        return missingCells * cellWidth / 2;
    }
    return 0;
}

private void drawPie(Graphics2D g2,
                     Rectangle pieArea,
                     int pieIndex,
                     PlotRenderingInfo info) {

    this.pieChart.setTitle(getPieTitle(pieIndex));

    PieDataset pieDataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    configurePiePlot(piePlot, pieDataset, pieIndex);

    ChartRenderingInfo subInfo = null;
    if (info != null) {
        subInfo = new ChartRenderingInfo();
    }

    this.pieChart.draw(g2, pieArea, subInfo);

    if (info != null) {
        addSubplotInfo(info, subInfo);
    }
}

private String getPieTitle(int pieIndex) {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowKey(pieIndex).toString();
    }
    return this.dataset.getColumnKey(pieIndex).toString();
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset pieDataset = new CategoryToPieDataset(
            this.dataset, this.dataExtractOrder, pieIndex);

    if (this.limit > 0.0) {
        pieDataset = DatasetUtilities.createConsolidatedPieDataset(
                pieDataset, this.aggregatedItemsKey, this.limit);
    }

    return pieDataset;
}

private void configurePiePlot(PiePlot piePlot,
                              PieDataset pieDataset,
                              int pieIndex) {

    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);

    for (int item = 0; item < pieDataset.getItemCount(); item++) {
        Comparable key = pieDataset.getKey(item);
        piePlot.setSectionPaint(key, getSectionPaint(key));
    }
}

private Paint getSectionPaint(Comparable key) {
    if (key.equals(this.aggregatedItemsKey)) {
        return this.aggregatedItemsPaint;
    }
    return (Paint) this.sectionPaints.get(key);
}

private void addSubplotInfo(PlotRenderingInfo info,
                            ChartRenderingInfo subInfo) {
    info.getOwner().getEntityCollection().addAll(
            subInfo.getEntityCollection());
    info.addSubplotInfo(subInfo.getPlotInfo());
}