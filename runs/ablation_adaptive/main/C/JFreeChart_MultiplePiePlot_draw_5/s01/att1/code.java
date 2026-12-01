public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustDrawingArea(area);
    checkDataAndDraw(g2, area, info);
}

private void adjustDrawingArea(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private void checkDataAndDraw(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info) {
    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }
    int pieCount = getPieCount();
    int[] displayDimensions = getDisplayDimensions(pieCount, area);
    prefetchSectionPaints();
    drawPieCharts(g2, area, info, pieCount, displayDimensions);
}

private int getPieCount() {
    return this.dataExtractOrder == TableOrder.BY_ROW ? this.dataset.getRowCount() : this.dataset.getColumnCount();
}

private int[] getDisplayDimensions(int pieCount, Rectangle2D area) {
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / (double) displayCols);
    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }
    return new int[]{displayCols, displayRows};
}

private void drawPieCharts(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info, int pieCount, int[] displayDimensions) {
    int displayCols = displayDimensions[0];
    int displayRows = displayDimensions[1];
    int diff = (displayRows * displayCols) - pieCount;
    int xoffset = 0;
    Rectangle rect = new Rectangle();
    int row = 0;
    int column = 0;
    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        drawPieChart(g2, area, info, displayCols, displayRows, diff, xoffset, rect, row, column, pieIndex);
        column = updateColumn(displayCols, column);
        if (column == 0) {
            row = updateRow(displayRows, diff, row);
            if (row == displayRows - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
}

private void drawPieChart(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info, int displayCols, int displayRows, int diff, int xoffset, Rectangle rect, int row, int column, int pieIndex) {
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    rect.setBounds(x + xoffset + (width * column), y + (height * row), width, height);
    String title = this.dataExtractOrder == TableOrder.BY_ROW ? this.dataset.getRowKey(pieIndex).toString() : this.dataset.getColumnKey(pieIndex).toString();
    this.pieChart.setTitle(title);
    PieDataset piedataset = getPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);
    updateSectionColors(piedataset, piePlot);
    ChartRenderingInfo subinfo = info != null ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);
    if (info != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private PieDataset getPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    return this.limit > 0.0 ? DatasetUtilities.createConsolidatedPieDataset(dd, this.aggregatedItemsKey, this.limit) : dd;
}

private void updateSectionColors(PieDataset piedataset, PiePlot piePlot) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint p = key.equals(this.aggregatedItemsKey) ? this.aggregatedItemsPaint : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, p);
    }
}

private int updateColumn(int displayCols, int column) {
    return ++column == displayCols ? 0 : column;
}

private int updateRow(int displayRows, int diff, int row) {
    return ++row;
}