public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    // Adjust the drawing area for the plot insets (if any)...
    prepareDrawingArea(g2, area);

    // Check that there is some data to display...
    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    // Calculate grid dimensions
    GridDimensions grid = calculateGridDimensions();
    
    // Initialize drawing parameters
    DrawingContext context = new DrawingContext(area, grid);
    
    // Pre-fetch section paints
    prefetchSectionPaints();

    // Draw each pie chart
    drawPieCharts(context, info, g2);
}

private void prepareDrawingArea(Graphics2D g2, Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private GridDimensions calculateGridDimensions() {
    int pieCount = (this.dataExtractOrder == TableOrder.BY_ROW) ? 
                   this.dataset.getRowCount() : this.dataset.getColumnCount();
    
    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / (double) displayCols);
    
    return new GridDimensions(pieCount, displayCols, displayRows);
}

private void drawPieCharts(DrawingContext context, PlotRenderingInfo info, Graphics2D g2) {
    int row = 0;
    int column = 0;
    int diff = context.grid.rows * context.grid.cols - context.grid.count;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < context.grid.count; pieIndex++) {
        rect.setBounds(
            (int)context.area.getX() + xoffset + (context.cellWidth * column),
            (int)context.area.getY() + (context.cellHeight * row),
            context.cellWidth, 
            context.cellHeight
        );

        drawSinglePieChart(rect, pieIndex, info, g2);

        ++column;
        if (column == context.grid.cols) {
            column = 0;
            ++row;

            if (row == context.grid.rows - 1 && diff != 0) {
                xoffset = (diff * context.cellWidth) / 2;
            }
        }
    }
}

private void drawSinglePieChart(Rectangle rect, int pieIndex, PlotRenderingInfo info, Graphics2D g2) {
    String title = getTitleForPieIndex(pieIndex);
    this.pieChart.setTitle(title);

    PieDataset piedataset = createPieDatasetForIndex(pieIndex);
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    // Update the section colors to match the global colors...
    updateSectionColors(piedataset, piePlot);

    ChartRenderingInfo subinfo = (info != null) ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);
    
    if (info != null && subinfo != null) {
        info.getOwner().getEntityCollection().addAll(subinfo.getEntityCollection());
        info.addSubplotInfo(subinfo.getPlotInfo());
    }
}

private String getTitleForPieIndex(int pieIndex) {
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        return this.dataset.getRowKey(pieIndex).toString();
    } else {
        return this.dataset.getColumnKey(pieIndex).toString();
    }
}

private PieDataset createPieDatasetForIndex(int pieIndex) {
    PieDataset dd = new CategoryToPieDataset(this.dataset, this.dataExtractOrder, pieIndex);
    
    if (this.limit > 0.0) {
        return DatasetUtilities.createConsolidatedPieDataset(dd, this.aggregatedItemsKey, this.limit);
    } else {
        return dd;
    }
}

private void updateSectionColors(PieDataset piedataset, PiePlot piePlot) {
    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint p = key.equals(this.aggregatedItemsKey) ? 
                  this.aggregatedItemsPaint : 
                  (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, p);
    }
}

// Helper classes to encapsulate data
private static class GridDimensions {
    final int count;
    final int cols;
    final int rows;
    
    GridDimensions(int count, int cols, int rows) {
        this.count = count;
        this.cols = cols;
        this.rows = rows;
    }
}

private class DrawingContext {
    final Rectangle2D area;
    final GridDimensions grid;
    final int cellWidth;
    final int cellHeight;
    
    DrawingContext(Rectangle2D area, GridDimensions grid) {
        this.area = area;
        this.grid = grid;
        this.cellWidth = (int) area.getWidth() / grid.cols;
        this.cellHeight = (int) area.getHeight() / grid.rows;
    }
}