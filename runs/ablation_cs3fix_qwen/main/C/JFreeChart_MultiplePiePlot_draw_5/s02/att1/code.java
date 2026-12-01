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

    PieGridLayout layout = calculateGridLayout();
    prefetchSectionPaints();

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / layout.displayCols;
    int height = ((int) area.getHeight()) / layout.displayRows;
    int row = 0;
    int column = 0;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < layout.pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), y + (height * row),
                width, height);

        drawSinglePie(g2, rect, pieIndex, info);

        ++column;
        if (column == layout.displayCols) {
            column = 0;
            ++row;

            if (row == layout.displayRows - 1 && layout.diff != 0) {
                xoffset = (layout.diff * width) / 2;
            }
        }
    }
}

private PieGridLayout calculateGridLayout() {
    int pieCount = 0;
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        pieCount = this.dataset.getRowCount();
    } else {
        pieCount = this.dataset.getColumnCount();
    }

    // the columns variable is always >= rows
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / (double) displayCols);
    int diff = (displayRows * displayCols) - pieCount;

    return new PieGridLayout(pieCount, displayCols, displayRows, diff);
}

private void drawSinglePie(Graphics2D g2, Rectangle rect, int pieIndex, PlotRenderingInfo info) {
    String title = null;
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        title = this.dataset.getRowKey(pieIndex).toString();
    } else {
        title = this.dataset.getColumnKey(pieIndex).toString();
    }
    this.pieChart.setTitle(title);

    PieDataset piedataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    // update the section colors to match the global colors...
    updateSectionColors(piedataset, piePlot);

    ChartRenderingInfo subinfo = null;
    if (info != null) {
        subinfo = new ChartRenderingInfo();
    }
    this.pieChart.draw(g2, rect, subinfo);
    if (info != null) {
        info.getOwner().getEntityCollection().addAll(
                subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset,
            this.dataExtractOrder, pieIndex);
    if (this.limit > 0.0) {
        return DatasetUtilities.createConsolidatedPieDataset(
                dd, this.aggregatedItemsKey, this.limit);
    }
    return dd;
}

private void updateSectionColors(PieDataset piedataset, PiePlot piePlot) {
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

private static class PieGridLayout {
    final int pieCount;
    final int displayCols;
    final int displayRows;
    final int diff;

    PieGridLayout(int pieCount, int displayCols, int displayRows, int diff) {
        this.pieCount = pieCount;
        this.displayCols = displayCols;
        this.displayRows = displayRows;
        this.diff = diff;
    }
}