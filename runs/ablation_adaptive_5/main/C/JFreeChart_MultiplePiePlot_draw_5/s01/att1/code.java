public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    getInsets().trim(area);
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
    drawPies(g2, area, info, pieCount, displayCols, displayRows);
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

private void drawPies(Graphics2D g2,
                      Rectangle2D area,
                      PlotRenderingInfo info,
                      int pieCount,
                      int displayCols,
                      int displayRows) {

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    int unusedCells = displayRows * displayCols - pieCount;
    int xOffset = 0;
    Rectangle pieArea = new Rectangle();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        int row = pieIndex / displayCols;
        int column = pieIndex % displayCols;

        if (row == displayRows - 1 && unusedCells != 0) {
            xOffset = unusedCells * width / 2;
        }

        pieArea.setBounds(x + xOffset + width * column,
                y + height * row, width, height);
        drawPie(g2, pieArea, pieIndex, info);
    }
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

    ChartRenderingInfo subInfo = null;
    if (info != null) {
        subInfo = new ChartRenderingInfo();
    }

    this.pieChart.draw(g2, pieArea, subInfo);

    if (info != null) {
        info.getOwner().getEntityCollection().addAll(
                subInfo.getEntityCollection());
        info.addSubplotInfo(subInfo.getPlotInfo());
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
        return DatasetUtilities.createConsolidatedPieDataset(
                pieDataset, this.aggregatedItemsKey, this.limit);
    }
    return pieDataset;
}

private void applySectionPaints(PiePlot piePlot, PieDataset pieDataset) {
    for (int itemIndex = 0;
         itemIndex < pieDataset.getItemCount();
         itemIndex++) {

        Comparable key = pieDataset.getKey(itemIndex);
        Paint paint = (Paint) this.sectionPaints.get(key);

        if (key.equals(this.aggregatedItemsKey)) {
            paint = this.aggregatedItemsPaint;
        }

        piePlot.setSectionPaint(key, paint);
    }
}