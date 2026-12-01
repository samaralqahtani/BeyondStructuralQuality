public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor, PlotState parentState, PlotRenderingInfo info) {
    adjustAreaForInsets(area);
    drawBackgroundAndOutline(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = calculatePieCount();
    int[] gridDimensions = calculateGridDimensions(pieCount, area);
    int displayCols = gridDimensions[0];
    int displayRows = gridDimensions[1];

    prefetchSectionPaints();

    drawPieCharts(g2, area, pieCount, displayCols, displayRows, info);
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

private void drawPieCharts(Graphics2D g2, Rectangle2D area, int pieCount, int displayCols, int displayRows, PlotRenderingInfo info) {
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayCols;
    int height = ((int) area.getHeight()) / displayRows;
    int diff = (displayRows * displayCols) - pieCount;
    int xoffset = 0;

    Rectangle rect = new Rectangle();
    int row = 0, column = 0;

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), y + (height * row), width, height);
        configurePieChart(pieIndex);
        drawSinglePieChart(g2, rect, pieIndex, info);

        column++;
        if (column == displayCols) {
            column = 0;
            row++;
            if (row == displayRows - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
}

private void configurePieChart(int pieIndex) {
    String title = (this.dataExtractOrder == TableOrder.BY_ROW) ?
            this.dataset.getRowKey(pieIndex).toString() :
            this.dataset.getColumnKey(pieIndex).toString();
    this.pieChart.setTitle(title);

    PieDataset piedataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    updateSectionColors(piePlot, piedataset);
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    return (this.limit > 0.0) ?
            DatasetUtilities.createConsolidatedPieDataset(dd, this.aggregatedItemsKey, this.limit) :
            dd;
}

private void updateSectionColors(PiePlot piePlot, PieDataset piedataset) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint paint = key.equals(this.aggregatedItemsKey) ? this.aggregatedItemsPaint : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, paint);
    }
}

private void drawSinglePieChart(Graphics2D g2, Rectangle rect, int pieIndex, PlotRenderingInfo info) {
    ChartRenderingInfo subinfo = (info != null) ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);

    if (info != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}