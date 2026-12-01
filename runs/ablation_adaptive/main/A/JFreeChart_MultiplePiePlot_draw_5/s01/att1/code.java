public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustDrawingArea(area);
    checkDataAndDraw(g2, area);

    int pieCount = getPieCount();
    int[] displayDimensions = getDisplayDimensions(pieCount, area);
    int displayCols = displayDimensions[0];
    int displayRows = displayDimensions[1];

    prefetchSectionPaints();

    drawPieCharts(g2, area, pieCount, displayCols, displayRows, info);
}

private void adjustDrawingArea(Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private void checkDataAndDraw(Graphics2D g2, Rectangle2D area) {
    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }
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

private void drawPieCharts(Graphics2D g2, Rectangle2D area, int pieCount, int displayCols, int displayRows, PlotRenderingInfo info) {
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
        drawSinglePieChart(g2, area, pieCount, displayCols, displayRows, info, x, y, width, height, row, column, diff, xoffset, rect, pieIndex);
        updateColumnAndRow(displayCols, displayRows, diff, width, column, row, xoffset);
    }
}

private void drawSinglePieChart(Graphics2D g2, Rectangle2D area, int pieCount, int displayCols, int displayRows, PlotRenderingInfo info, int x, int y, int width, int height, int row, int column, int diff, int xoffset, Rectangle rect, int pieIndex) {
    rect.setBounds(x + xoffset + (width * column), y + (height * row), width, height);

    String title = this.dataExtractOrder == TableOrder.BY_ROW ? this.dataset.getRowKey(pieIndex).toString() : this.dataset.getColumnKey(pieIndex).toString();
    this.pieChart.setTitle(title);

    PieDataset piedataset = getPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    updateSectionColors(piedataset, piePlot);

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

private PieDataset getPieDataset(int pieIndex) {
    PieDataset piedataset = null;
    PieDataset dd = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    if (this.limit > 0.0) {
        piedataset = DatasetUtilities.createConsolidatedPieDataset(dd, this.aggregatedItemsKey, this.limit);
    } else {
        piedataset = dd;
    }
    return piedataset;
}

private void updateSectionColors(PieDataset piedataset, PiePlot piePlot) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint p = key.equals(this.aggregatedItemsKey) ? this.aggregatedItemsPaint : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, p);
    }
}

private void updateColumnAndRow(int displayCols, int displayRows, int diff, int width, int column, int row, int xoffset) {
    ++column;
    if (column == displayCols) {
        column = 0;
        ++row;

        if (row == displayRows - 1 && diff != 0) {
            xoffset = (diff * width) / 2;
        }
    }
}