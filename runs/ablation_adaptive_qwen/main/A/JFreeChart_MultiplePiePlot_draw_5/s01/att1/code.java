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

    GridDimensions gridDims = calculateGridDimensions();
    prefetchSectionPaints();

    renderPieCharts(g2, area, gridDims, info);
}

private void prepareDrawingArea(Graphics2D g2, Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private GridDimensions calculateGridDimensions() {
    int pieCount = getPieCount();
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / (double) displayCols);

    // swap rows and columns to match plotArea shape
    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }

    return new GridDimensions(pieCount, displayCols, displayRows);
}

private int getPieCount() {
    return this.dataExtractOrder == TableOrder.BY_ROW ? 
           this.dataset.getRowCount() : 
           this.dataset.getColumnCount();
}

private void renderPieCharts(Graphics2D g2, Rectangle2D area, GridDimensions gridDims, PlotRenderingInfo info) {
    int width = ((int) area.getWidth()) / gridDims.displayCols;
    int height = ((int) area.getHeight()) / gridDims.displayRows;
    int diff = (gridDims.displayRows * gridDims.displayCols) - gridDims.pieCount;
    
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < gridDims.pieCount; pieIndex++) {
        GridPosition position = calculateGridPosition(pieIndex, gridDims, diff, xoffset);
        
        rect.setBounds(
            (int)area.getX() + position.xoffset + (width * position.column), 
            (int)area.getY() + (height * position.row),
            width, 
            height
        );

        renderSinglePieChart(g2, pieIndex, rect, info);
        
        xoffset = position.xoffset;
    }
}

private GridPosition calculateGridPosition(int pieIndex, GridDimensions gridDims, int diff, int currentXOffset) {
    int column = pieIndex % gridDims.displayCols;
    int row = pieIndex / gridDims.displayCols;
    int xoffset = currentXOffset;
    
    if (column == gridDims.displayCols - 1 && row == gridDims.displayRows - 2 && diff != 0) {
        xoffset = (diff * (((int) area.getWidth()) / gridDims.displayCols)) / 2;
    }
    
    return new GridPosition(row, column, xoffset);
}

private void renderSinglePieChart(Graphics2D g2, int pieIndex, Rectangle rect, PlotRenderingInfo info) {
    String title = getChartTitle(pieIndex);
    this.pieChart.setTitle(title);

    PieDataset pieDataset = createPieDataset(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(pieDataset);
    piePlot.setPieIndex(pieIndex);

    updateSectionColors(pieDataset, piePlot);
    
    ChartRenderingInfo subinfo = renderChartWithInfo(g2, rect, info);
    
    if (info != null && subinfo != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private String getChartTitle(int pieIndex) {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowKey(pieIndex).toString();
    } else {
        return this.dataset.getColumnKey(pieIndex).toString();
    }
}

private PieDataset createPieDataset(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    if (this.limit > 0.0) {
        return DatasetUtilities.createConsolidatedPieDataset(dd, this.aggregatedItemsKey, this.limit);
    }
    return dd;
}

private void updateSectionColors(PieDataset pieDataset, PiePlot piePlot) {
    for (int i = 0; i < pieDataset.getItemCount(); i++) {
        Comparable key = pieDataset.getKey(i);
        Paint paint = key.equals(this.aggregatedItemsKey) ? 
                      this.aggregatedItemsPaint : 
                      (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, paint);
    }
}

private ChartRenderingInfo renderChartWithInfo(Graphics2D g2, Rectangle rect, PlotRenderingInfo info) {
    ChartRenderingInfo subinfo = info != null ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);
    return subinfo;
}

// Helper classes to encapsulate related data
private static class GridDimensions {
    final int pieCount;
    final int displayCols;
    final int displayRows;
    
    GridDimensions(int pieCount, int displayCols, int displayRows) {
        this.pieCount = pieCount;
        this.displayCols = displayCols;
        this.displayRows = displayRows;
    }
}

private static class GridPosition {
    final int row;
    final int column;
    final int xoffset;
    
    GridPosition(int row, int column, int xoffset) {
        this.row = row;
        this.column = column;
        this.xoffset = xoffset;
    }
}