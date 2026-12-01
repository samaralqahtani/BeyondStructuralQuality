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

    PieGridInfo gridInfo = calculateGridDimensions();
    prefetchSectionPaints();

    int x = (int) area.getX();
    int y = (int) area.getY();
    int width = ((int) area.getWidth()) / gridInfo.displayCols;
    int height = ((int) area.getHeight()) / gridInfo.displayRows;
    int row = 0;
    int column = 0;
    int diff = (gridInfo.displayRows * gridInfo.displayCols) - gridInfo.pieCount;
    int xoffset = 0;
    Rectangle rect = new Rectangle();

    for (int pieIndex = 0; pieIndex < gridInfo.pieCount; pieIndex++) {
        rect.setBounds(x + xoffset + (width * column), y + (height * row),
                width, height);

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
        if (info != null) {
            info.getOwner().getEntityCollection().addAll(
                    subinfo.getEntityCollection());
            info.addSubplotInfo(subinfo.getPlotInfo());
        }

        updateGridPosition(gridInfo, row, column, diff, displayCols, height, xoffset);
        ++column;
        if (column == gridInfo.displayCols) {
            column = 0;
            ++row;

            if (row == gridInfo.displayRows - 1 && diff != 0) {
                xoffset = (diff * width) / 2;
            }
        }
    }
}

private PieGridInfo calculateGridDimensions() {
    PieGridInfo gridInfo = new PieGridInfo();
    
    if (this.dataExtractOrder == TableOrder.BY_ROW) {
        gridInfo.pieCount = this.dataset.getRowCount();
    } else {
        gridInfo.pieCount = this.dataset.getColumnCount();
    }

    // the columns variable is always >= rows
    gridInfo.displayCols = (int) Math.ceil(Math.sqrt(gridInfo.pieCount));
    gridInfo.displayRows = (int) Math.ceil((double) gridInfo.pieCount / (double) gridInfo.displayCols);

    // swap rows and columns to match plotArea shape
    if (gridInfo.displayCols > gridInfo.displayRows) {
        int temp = gridInfo.displayCols;
        gridInfo.displayCols = gridInfo.displayRows;
        gridInfo.displayRows = temp;
    }
    
    return gridInfo;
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

private void updateGridPosition(PieGridInfo gridInfo, int row, int column, 
                               int diff, int displayCols, int height, int xoffset) {
    if (column == gridInfo.displayCols) {
        if (row == gridInfo.displayRows - 1 && diff != 0) {
            xoffset = (diff * height) / 2;
        }
    }
}

private static class PieGridInfo {
    int pieCount;
    int displayCols;
    int displayRows;
}