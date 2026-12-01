public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustAreaForInsets(area);
    drawBackgroundAndOutline(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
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

private int calculatePieCount() {
    return (this.dataExtractOrder == TableOrder.BY_ROW) ? this.dataset.getRowCount() : this.dataset.getColumnCount();
}

private Dimension calculateGridDimensions(int pieCount, Rectangle2D area) {
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / displayCols);

    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }

    return new Dimension(displayCols, displayRows);
}

private void drawPies(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info, int pieCount, Dimension gridDimensions) {
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / gridDimensions.width;
    int height = ((int) area.getHeight()) / gridDimensions.height;

    int row = 0;
    int column = 0;
    int diff = (gridDimensions.height * gridDimensions.width) - pieCount;
    int xoffset = 0;

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        Rectangle rect = calculatePieBounds(x, y, width, height, row, column, xoffset);
        setupPieChart(pieIndex);

        drawSinglePie(g2, rect, info, pieIndex);

        column = updateColumn(column, gridDimensions.width);
        row = updateRow(row, column, gridDimensions.width, gridDimensions.height, diff, width);
        xoffset = calculateXOffset(row, gridDimensions.height, diff, width);
    }
}

private Rectangle calculatePieBounds(int x, int y, int width, int height, int row, int column, int xoffset) {
    return new Rectangle(x + xoffset + (width * column), y + (height * row), width, height);
}

private void setupPieChart(int pieIndex) {
    String title = (this.dataExtractOrder == TableOrder.BY_ROW) 
        ? this.dataset.getRowKey(pieIndex).toString() 
        : this.dataset.getColumnKey(pieIndex).toString();
    this.pieChart.setTitle(title);

    PieDataset piedataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    updateSectionPaints(piePlot, piedataset);
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    return (this.limit > 0.0) 
        ? DatasetUtilities.createConsolidatedPieDataset(dd, this.aggregatedItemsKey, this.limit) 
        : dd;
}

private void updateSectionPaints(PiePlot piePlot, PieDataset piedataset) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint paint = key.equals(this.aggregatedItemsKey) ? this.aggregatedItemsPaint : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, paint);
    }
}

private void drawSinglePie(Graphics2D g2, Rectangle rect, PlotRenderingInfo info, int pieIndex) {
    ChartRenderingInfo subinfo = (info != null) ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);

    if (info != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private int updateColumn(int column, int displayCols) {
    return (column + 1) % displayCols;
}

private int updateRow(int row, int column, int displayCols, int displayRows, int diff, int width) {
    if (column == 0) {
        row++;
    }
    return row;
}

private int calculateXOffset(int row, int displayRows, int diff, int width) {
    return (row == displayRows - 1 && diff != 0) ? (diff * width) / 2 : 0;
}