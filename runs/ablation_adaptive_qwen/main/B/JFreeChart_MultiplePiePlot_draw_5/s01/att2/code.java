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
    int width = ((int) area.getWidth()) / layout.columns;
    int height = ((int) area.getHeight()) / layout.rows;
    int row = 0;
    int column = 0;
    int diff = (layout.rows * layout.columns) - layout.pieCount;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < layout.pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), y + (height * row),
                width, height);

        String title = getPieTitle(pieIndex);
        this.pieChart.setTitle(title);

        PieDataset piedataset = createPieDataset(pieIndex);
        PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
        piePlot.setDataset(piedataset);
        piePlot.setPieIndex(pieIndex);

        updateSectionColors(piePlot, piedataset);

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

        ++column;
        if (column == layout.columns) {
            column = 0;
            ++row;

            if (row == layout.rows - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
}

private PieGridLayout calculateGridLayout() {
    int pieCount = 0;
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        pieCount = this.dataset.getRowCount();
    }
    else {
        pieCount = this.dataset.getColumnCount();
    }

    // the columns variable is always >= rows
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows
        = (int) Math.ceil((double) pieCount / (double) displayCols);

    // swap rows and columns to match plotArea shape
    Rectangle2D area = new Rectangle2D.Double(0, 0, 100, 100); // dummy area for comparison
    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }

    return new PieGridLayout(pieCount, displayRows, displayCols);
}

private String getPieTitle(int pieIndex) {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowKey(pieIndex).toString();
    }
    else {
        return this.dataset.getColumnKey(pieIndex).toString();
    }
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset,
            this.dataExtractOrder, pieIndex);
    if (this.limit > 0.0) {
        return DatasetUtilities.createConsolidatedPieDataset(
                dd, this.aggregatedItemsKey, this.limit);
    }
    else {
        return dd;
    }
}

private void updateSectionColors(PiePlot piePlot, PieDataset piedataset) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint p;
        if (key.equals(this.aggregatedItemsKey)) {
            p = this.aggregatedItemsPaint;
        }
        else {
            p = (Paint) this.sectionPaints.get(key);
        }
        piePlot.setSectionPaint(key, p);
    }
}

private static class PieGridLayout {
    final int pieCount;
    final int rows;
    final int columns;

    PieGridLayout(int pieCount, int rows, int columns) {
        this.pieCount = pieCount;
        this.rows = rows;
        this.columns = columns;
    }
}