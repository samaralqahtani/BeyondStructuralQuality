public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    prepareDrawingArea(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    DrawingLayout layout = calculateLayout();
    prefetchSectionPaints();

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / layout.displayCols;
    int height = ((int) area.getHeight()) / layout.displayRows;
    
    Rectangle rect = new Rectangle();
    int row = 0;
    int column = 0;
    int xoffset = 0;

    for (int pieIndex = 0; pieIndex < layout.pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), y + (height * row),
                width, height);

        drawSinglePie(g2, info, pieIndex, rect);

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

private void prepareDrawingArea(Graphics2D g2, Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private DrawingLayout calculateLayout() {
    DrawingLayout layout = new DrawingLayout();
    
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        layout.pieCount = this.dataset.getRowCount();
    } else {
        layout.pieCount = this.dataset.getColumnCount();
    }

    layout.displayCols = (int) Math.ceil(Math.sqrt(layout.pieCount));
    layout.displayRows = (int) Math.ceil((double) layout.pieCount / (double) layout.displayCols);

    // swap rows and columns to match plotArea shape
    Rectangle2D area = new Rectangle2D.Double(); // dummy area for checking dimensions
    if (layout.displayCols > layout.displayRows && area.getWidth() < area.getHeight()) {
        int temp = layout.displayCols;
        layout.displayCols = layout.displayRows;
        layout.displayRows = temp;
    }

    layout.diff = (layout.displayRows * layout.displayCols) - layout.pieCount;
    return layout;
}

private void drawSinglePie(Graphics2D g2, PlotRenderingInfo info, int pieIndex, Rectangle rect) {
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

private static class DrawingLayout {
    int pieCount;
    int displayCols;
    int displayRows;
    int diff;
}