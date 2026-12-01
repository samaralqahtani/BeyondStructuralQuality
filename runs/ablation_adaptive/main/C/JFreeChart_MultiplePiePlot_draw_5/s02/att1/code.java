public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    adjustDrawingArea(area);
    checkDataAndDraw(g2, area);

    int pieCount = getPieCount();
    int[] displayDimensions = getDisplayDimensions(pieCount, area);

    prefetchSectionPaints();

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / displayDimensions[0];
    int height = ((int) area.getHeight()) / displayDimensions[1];
    int row = 0;
    int column = 0;
    int diff = (displayDimensions[1] * displayDimensions[0]) - pieCount;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        drawPie(g2, info, pieCount, displayDimensions, x, y, width, height, row, column, diff, xoffset, rect, pieIndex);
        column = updateColumn(displayDimensions, column);
        if (column == 0) {
            row = updateRow(displayDimensions, row, diff, width);
            if (row == displayDimensions[1] - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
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
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowCount();
    } else {
        return this.dataset.getColumnCount();
    }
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

private void drawPie(Graphics2D g2, PlotRenderingInfo info, int pieCount, int[] displayDimensions, int x, int y, int width, int height, int row, int column, int diff, int xoffset, Rectangle rect, int pieIndex) {
    rect.setBounds(x + xoffset + (width * column), y + (height * row), width, height);

    String title = getTitle(pieIndex);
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

private String getTitle(int pieIndex) {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowKey(pieIndex).toString();
    } else {
        return this.dataset.getColumnKey(pieIndex).toString();
    }
}

private PieDataset getPieDataset(int pieIndex) {
    PieDataset piedataset;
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
        Paint p;
        if (key.equals(this.aggregatedItemsKey)) {
            p = this.aggregatedItemsPaint;
        } else {
            p = (Paint) this.sectionPaints.get(key);
        }
        piePlot.setSectionPaint(key, p);
    }
}

private int updateColumn(int[] displayDimensions, int column) {
    ++column;
    if (column == displayDimensions[0]) {
        column = 0;
    }
    return column;
}

private int updateRow(int[] displayDimensions, int row, int diff, int width) {
    ++row;
    if (row == displayDimensions[1] - 1 && diff != 0) {
        xoffset = (diff * width) / 2;
    }
    return row;
}