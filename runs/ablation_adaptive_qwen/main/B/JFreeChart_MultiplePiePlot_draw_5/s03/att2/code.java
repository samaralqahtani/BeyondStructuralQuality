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

    PieGridLayout gridLayout = calculateGridLayout();
    prefetchSectionPaints();

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / gridLayout.displayCols;
    int height = ((int) area.getHeight()) / gridLayout.displayRows;
    
    Rectangle rect = new Rectangle();
    int row = 0;
    int column = 0;
    int xoffset = 0;

    for (int pieIndex = 0; pieIndex < gridLayout.pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), 
                       y + (height * row), width, height);

        drawSinglePie(g2, info, pieIndex, rect);

        ++column;
        if (column == gridLayout.displayCols) {
            column = 0;
            ++row;

            if (row == gridLayout.displayRows - 1 && gridLayout.diff != 0) {
                xoffset = (gridLayout.diff * width) / 2;
            }
        }
    }
}

private PieGridLayout calculateGridLayout() {
    PieGridLayout layout = new PieGridLayout();
    
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        layout.pieCount = this.dataset.getRowCount();
    } else {
        layout.pieCount = this.dataset.getColumnCount();
    }

    // the columns variable is always >= rows
    layout.displayCols = (int) Math.ceil(Math.sqrt(layout.pieCount));
    layout.displayRows = (int) Math.ceil((double) layout.pieCount / (double) layout.displayCols);

    // swap rows and columns to match plotArea shape
    if (layout.displayCols > layout.displayRows) {
        int temp = layout.displayCols;
        layout.displayCols = layout.displayRows;
        layout.displayRows = temp;
    }

    layout.diff = (layout.displayRows * layout.displayCols) - layout.pieCount;
    return layout;
}

private void drawSinglePie(Graphics2D g2, PlotRenderingInfo info, 
                          int pieIndex, Rectangle rect) {
    
    String title = getTitleForPie(pieIndex);
    this.pieChart.setTitle(title);

    PieDataset piedataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    applySectionPaints(piedataset, piePlot);

    ChartRenderingInfo subinfo = null;
    if (info != null) {
        subinfo = new ChartRenderingInfo();
    }
    this.pieChart.draw(g2, rect, subinfo);
    
    if (info != null && subinfo != null) {
        info.getOwner().getEntityCollection().addAll(
                subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private String getTitleForPie(int pieIndex) {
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

private void applySectionPaints(PieDataset piedataset, PiePlot piePlot) {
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
    int pieCount;
    int displayCols;
    int displayRows;
    int diff;
}