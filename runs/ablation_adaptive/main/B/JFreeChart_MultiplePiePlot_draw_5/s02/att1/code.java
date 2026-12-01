public void draw(Graphics2D g2,
                 Rectangle2D area,
                 Point2D anchor,
                 PlotState parentState,
                 PlotRenderingInfo info) {

    adjustAreaForInsets(area);
    drawBackgroundAndOutline(g2, area);

    if (DatasetUtilities.isEmptyOrNull(this.dataset)) {
        drawNoDataMessage(g2, area);
        return;
    }

    int pieCount = getPieCount();

    int[] displayDimensions = calculateDisplayDimensions(pieCount, area);
    int displayCols = displayDimensions[0];
    int displayRows = displayDimensions[1];

    prefetchSectionPaints();

    int[] areaDimensions = calculateAreaDimensions(area, displayCols, displayRows);
    int width = areaDimensions[0];
    int height = areaDimensions[1];

    int row = 0;
    int column = 0;
    int diff = (displayRows * displayCols) - pieCount;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < pieCount; pieIndex++) {
        setRectangleBounds(rect, area, xoffset, width, height, column, row);

        String title = getTitle(pieIndex);
        this.pieChart.setTitle(title);

        PieDataset piedataset = getPieDataset(pieIndex);
        PiePlot piePlot = (PiePlot) this.pieChart.getPlot();
        piePlot.setDataset(piedataset);
        piePlot.setPieIndex(pieIndex);

        updateSectionColors(piedataset, piePlot);

        ChartRenderingInfo subinfo = drawPieChart(g2, rect, info);

        if (info != null) {
            info.getOwner().getEntityCollection().addAll(
                    subinfo.getEntityCollection());
            info.addSubplotInfo(subinfo.getPlotInfo());
        }

        column = updateColumn(displayCols, column);
        if (column == 0) {
            row = updateRow(displayRows, diff, width, row);
            if (row == displayRows - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
}