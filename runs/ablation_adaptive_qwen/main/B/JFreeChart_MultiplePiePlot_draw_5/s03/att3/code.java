public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // adjust the drawing area for the plot insets (if any)...
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);

    // check that there is some data to display...
    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = calculatePieCount();
    Dimension displayGrid = calculateDisplayGrid(pieCount, area);
    int displayCols = displayGrid.width;
    int displayRows = displayGrid.height;

    prefetchSectionPaints();

    renderPies(g2, area, info, pieCount, displayCols, displayRows);
}

private int calculatePieCount() {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowCount();
    } else {
        return this.dataset.getColumnCount();
    }
}

private Dimension calculateDisplayGrid(int pieCount, Rectangle2D area) {
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / (double) displayCols);

    // swap rows and columns to match plotArea shape
    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }

    return new Dimension(displayCols, displayRows);
}

private void renderPies(Graphics2D g2, Rectangle2D area, PlotRenderingInfo info,
                       int pieCount, int displayCols, int displayRows) {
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
        rect.setBounds(x + xoffset + (width * column), y + (height * row),
                width, height);

        renderSinglePie(g2, info, pieIndex, rect);

        ++column;
        if (column == displayCols) {
            column = 0;
            ++row;

            if (row == displayRows - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
}

private void renderSinglePie(Graphics2D g2, PlotRenderingInfo info,
                            int pieIndex, Rectangle rect) {
    String title = getPieTitle(pieIndex);
    this.pieChart.setTitle(title);

    PieDataset piedataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    applySectionPaints(piePlot, piedataset);

    ChartRenderingInfo subinfo = null;
    if (info != null) {
        subinfo = new ChartRenderingInfo();
    }
    this.pieChart.draw(g2, rect, subinfo);
    if (info != null && subinfo.getEntityCollection() != null) {
        info.getOwner().getEntityCollection().addAll(
                subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private String getPieTitle(int pieIndex) {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowKey(pieIndex).toString();
    } else {
        return this.dataset.getColumnKey(pieIndex).toString();
    }
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset,
            this.dataExtractOrder, pieIndex);
    if (this.limit > 0.0) {
        return DatasetUtilities.createConsolidatedPieDataset(
                dd, this.aggregatedItemsKey, this.limit);
    } else {
        return dd;
    }
}

private void applySectionPaints(PiePlot piePlot, PieDataset piedataset) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint p;
        if (key.equals(this.aggregatedItemsKey)) {
            p = this.aggregatedItemsPaint;
        } else {
            p = (Paint) this.sectionPaints.get(key);
        }
        piePlot.setSectionPaint(key, p);
    }
}