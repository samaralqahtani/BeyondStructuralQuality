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
    int[] grid = calculateGrid(pieCount, area);
    int displayCols = grid[0];
    int displayRows = grid[1];

    prefetchSectionPaints();

    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    int emptyCells = displayRows * displayCols - pieCount;
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        Rectangle pieArea = createPieArea(
                area, pieIndex, displayCols, displayRows,
                width, height, emptyCells);

        PieDataset pieDataset = createPieDataset(pieIndex);
        configurePieChart(piePlot, pieDataset, pieIndex);
        drawPie(g2, pieArea, info);
    }
}

private void prepareDrawingArea(Graphics2D g2, Rectangle2D area) {
    getInsets().trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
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

private Rectangle createPieArea(Rectangle2D area,
                                int pieIndex,
                                int columns,
                                int rows,
                                int width,
                                int height,
                                int emptyCells) {

    int row = pieIndex / columns;
    int column = pieIndex % columns;
    int xOffset = 0;

    if (row == rows - 1 && emptyCells != 0) {
        xOffset = emptyCells * width / 2;
    }

    return new Rectangle(
            (int) area.getX() + xOffset + width * column,
            (int) area.getY() + height * row,
            width,
            height);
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

private void configurePieChart(PiePlot piePlot,
                               PieDataset pieDataset,
                               int pieIndex) {

    this.pieChart.setTitle(getPieTitle(pieIndex));
    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);
    applySectionPaints(piePlot, pieDataset);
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

private void drawPie(Graphics2D g2,
                     Rectangle pieArea,
                     PlotRenderingInfo info) {

    ChartRenderingInfo subinfo = null;
    if (info != null) {
        subinfo = new ChartRenderingInfo();
    }

    this.pieChart.draw(g2, pieArea, subinfo);

    if (info != null) {
        info.getOwner().getEntityCollection().addAll(
                subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}