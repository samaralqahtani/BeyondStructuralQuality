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

    DrawingContext context = createDrawingContext(area);
    
    prefetchSectionPaints();

    Rectangle rect = new Rectangle();
    int xoffset = 0;

    for (int pieIndex = 0; pieIndex < context.pieCount; pieIndex++) {
        updateRectangleBounds(rect, area, context, pieIndex, xoffset);
        
        String title = getPieTitle(pieIndex);
        this.pieChart.setTitle(title);

        PieDataset piedataset = createPieDataset(pieIndex);
        configurePiePlot(piedataset, pieIndex);

        ChartRenderingInfo subinfo = drawPieChart(g2, rect, info);
        
        if (info != null && subinfo != null) {
            info.getOwner().getEntityCollection().addAll(
                    subinfo.getEntityCollection());
            info.addSubplotInfo(subinfo.getPlotInfo());
        }

        xoffset = updateOffsets(context, pieIndex, xoffset);
    }
}

private void prepareDrawingArea(Graphics2D g2, Rectangle2D area) {
    RectangleInsets insets = getInsets();
    insets.trim(area);
    drawBackground(g2, area);
    drawOutline(g2, area);
}

private DrawingContext createDrawingContext(Rectangle2D area) {
    int pieCount = (this.dataExtractOrder == TableOrder.BY_ROW) 
                   ? this.dataset.getRowCount() 
                   : this.dataset.getColumnCount();

    int displayCols = (int) Math.ceil(Math.sqrt(pieCount));
    int displayRows = (int) Math.ceil((double) pieCount / (double) displayCols);

    if (displayCols > displayRows && area.getWidth() < area.getHeight()) {
        int temp = displayCols;
        displayCols = displayRows;
        displayRows = temp;
    }

    return new DrawingContext(pieCount, displayCols, displayRows);
}

private void updateRectangleBounds(Rectangle rect, Rectangle2D area, 
                                  DrawingContext context, int pieIndex, int xoffset) {
    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / context.displayCols;
    int height = ((int) area.getHeight()) / context.displayRows;
    
    int row = pieIndex / context.displayCols;
    int column = pieIndex % context.displayCols;

    rect.setBounds(x + xoffset + (width * column), 
                   y + (height * row), 
                   width, height);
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
    }
    return dd;
}

private void configurePiePlot(PieDataset piedataset, int pieIndex) {
    PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
    piePlot.setDataset(piedataset);
    piePlot.setPieIndex(pieIndex);

    for (int i = 0; i < piedataset.getItemCount(); i++) {
        Comparable key = piedataset.getKey(i);
        Paint p = key.equals(this.aggregatedItemsKey) 
                  ? this.aggregatedItemsPaint 
                  : (Paint) this.sectionPaints.get(key);
        piePlot.setSectionPaint(key, p);
    }
}

private ChartRenderingInfo drawPieChart(Graphics2D g2, Rectangle rect, 
                                       PlotRenderingInfo info) {
    ChartRenderingInfo subinfo = info != null ? new ChartRenderingInfo() : null;
    this.pieChart.draw(g2, rect, subinfo);
    return subinfo;
}

private int updateOffsets(DrawingContext context, int pieIndex, int xoffset) {
    int row = pieIndex / context.displayCols;
    int displayRows = context.displayRows;
    int displayCols = context.displayCols;
    int pieCount = context.pieCount;
    
    if (row == displayRows - 2) { // Next row would be the last
        int diff = (displayRows * displayCols) - pieCount;
        if (diff != 0) {
            return (diff * (((int) new Rectangle2D.Double().getWidth())) / displayCols) / 2;
        }
    }
    return xoffset;
}

private static class DrawingContext {
    final int pieCount;
    final int displayCols;
    final int displayRows;

    DrawingContext(int pieCount, int displayCols, int displayRows) {
        this.pieCount = pieCount;
        this.displayCols = displayCols;
        this.displayRows = displayRows;
    }
}