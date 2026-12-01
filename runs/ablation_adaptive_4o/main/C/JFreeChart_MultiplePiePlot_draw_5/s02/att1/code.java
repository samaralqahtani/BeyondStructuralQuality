public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustAreaForInsets(area);
    drawBackground(g2, area);
    drawOutline(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = calculatePieCount();
    int[] gridDimensions = calculateGridDimensions(pieCount, area);
    int displayCols = gridDimensions[0];
    int displayRows = gridDimensions[1];

    prefetchSectionPaints();

    Rectangle rect = new Rectangle();
    int[] offsets = calculateOffsets(area, displayCols, displayRows);

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        updateRectangleBounds(rect, offsets, pieIndex, displayCols, displayRows, area);
        updatePieChartTitle(pieIndex);
        PieDataset pieDataset = createPieDataset(pieIndex);
        configurePiePlot(pieDataset, pieIndex);
        drawPieChart(g2, rect, info, pieIndex, displayCols, displayRows, pieCount);
    }
}

private void adjustAreaForInsets(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
}

private int calculatePieCount() {
    return (this.dataExtractOrder == TableOrder.BY_ROW) ? this.dataset.getRowCount() : this.dataset.getColumnCount();
}

private int[] calculateGridDimensions(int pieCount, Rectangle2D area) {
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / displayCols);

    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }

    return new int[]{displayCols, displayRows};
}

private int[] calculateOffsets(Rectangle2D area, int displayCols, int displayRows) {
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    return new int[]{x, y, width, height};
}

private void updateRectangleBounds(Rectangle rect, int[] offsets, int pieIndex, int displayCols, int displayRows, Rectangle2D area) {
    int x = offsets[0];
    int y = offsets[1];
    int width = offsets[2];
    int height = offsets[3];

    int row = pieIndex / displayCols;
    int column = pieIndex % displayCols;

    int diff = (displayRows * displayCols) - calculatePieCount();
    int xoffset = (row == displayRows - 1 && diff != 0) ? (diff * width) / 2 : 0;

    rect.setBounds(x + xoffset + (width * column), y + (height * row), width, height);
}

private void updatePieChartTitle(int pieIndex) {
    String title = (this.dataExtractOrder == TableOrder.BY_ROW) 
        ? this.dataset.getRowKey(pieIndex).toString() 
        : this.dataset.getColumnKey(pieIndex).toString();
    this.pieChart.setTitle(title);
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset baseDataset = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    return (this.limit > 0.0) 
        ? DatasetUtilities.createConsolidatedPieDataset(baseDataset, this.aggregatedItemsKey, this.limit) 
        : baseDataset;
}

private void configurePiePlot(PieDataset pieDataset, int pieIndex) {
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);

    for (int i = 0; i < pieDataset.getItemCount(); i++) {
        Comparable key = pieDataset.getKey(i);
        Paint paint = key.equals(this.aggregatedItemsKey) ? this.aggregatedItemsPaint : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, paint);
    }
}

private void drawPieChart(Graphics2D g2, Rectangle rect, PlotRenderingInfo info, int pieIndex, int displayCols, int displayRows, int pieCount) {
    ChartRenderingInfo subinfo = (info != null) ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);

    if (info != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}