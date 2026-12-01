public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustAreaForInsets(area);
    checkAndHandleEmptyDataset(g2, area);
    int pieCount = getPieCount();
    int[] displayDimensions = calculateDisplayDimensions(pieCount, area);
    prefetchSectionPaints();
    drawPieCharts(g2, area, info, pieCount, displayDimensions);
}

private void adjustAreaForInsets(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private void checkAndHandleEmptyDataset(Graphics2D g2, Rectangle2D area) {
    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }
}

private int getPieCount() {
    return this.dataExtractOrder == TableOrder.BY_ROW ? this.dataset.getRowCount() : this.dataset.getColumnCount();
}

private int[] calculateDisplayDimensions(int pieCount, Rectangle2D area) {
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
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    int row = 0;
    int column = 0;
    int diff = (displayRows * displayCols) - pieCount;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), y + (height * row), width, height);
        String title = this.dataExtractOrder == TableOrder.BY_ROW ? this.dataset.getRowKey(pieIndex).toString() : this.dataset.getColumnKey(pieIndex).toString();
        this.pieChart.setTitle(title);
        PieDataset piedataset = createPieDataset(pieIndex);
        PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
        piePlot.setDataset(piedataset);
        piePlot.setPieIndex(pieIndex);
        updateSectionColors(piedataset, piePlot);
        drawPieChart(g2, rect, info, piePlot);
        updateDisplayPosition(displayCols, displayRows, diff, row, column, xoffset);
    }
}

private PieDataset createPieDataset(int pieIndex) {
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

private void drawPieChart(Graphics2D g2, Rectangle rect, PlotRenderingInfo info, PiePlot piePlot) {
    ChartRenderingInfo subinfo = null;
    if (info != null) {
        subinfo = new ChartRenderingInfo();
    }
    this.pieChart.draw(g2, rect, subinfo);
    if (info != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private void updateDisplayPosition(int displayCols, int displayRows, int diff, int row, int column, int xoffset) {
    ++column;
    if (column == displayCols) {
        column = 0;
        ++row;
        if (row == displayRows - 1 && diff != 0) {
            xoffset = (diff * width) / 2;
        }
    }
}