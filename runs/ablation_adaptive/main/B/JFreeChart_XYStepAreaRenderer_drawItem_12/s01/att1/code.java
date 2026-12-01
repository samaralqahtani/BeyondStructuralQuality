public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    PlotOrientation orientation = plot.getOrientation();
    int itemCount = dataset.getItemCount(series);

    setupGraphics2D(g2, series, item);

    double transX1 = getTranslatedX1(domainAxis, dataArea, plot, dataset, series, item);
    double transY1 = getTranslatedY1(rangeAxis, dataArea, plot, dataset, series, item);

    if (this.pArea == null && !Double.isNaN(dataset.getYValue(series, item))) {
        initializeArea(plot, rangeAxis, dataArea, orientation, transX1);
    }

    double transX0 = 0;
    double transY0 = restrictValueToDataArea(getRangeBase(), plot, dataArea);

    if (item > 0) {
        handlePreviousDataPoint(plot, domainAxis, rangeAxis, dataArea, dataset, series, item, orientation, transX1, transY1);
    }

    Shape shape = handleCurrentDataPoint(plot, orientation, dataset, series, item, transX1, transY1);

    if (getPlotArea() && item > 0 && this.pArea != null
            && (item == (itemCount - 1) || Double.isNaN(dataset.getYValue(series, item)))) {
        finishArea(plot, rangeAxis, dataArea, orientation, transX1);
    }

    if (!Double.isNaN(dataset.getYValue(series, item))) {
        updateCrosshairValues(crosshairState, dataset.getXValue(series, item), dataset.getYValue(series, item),
                plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis), transX1, transY1, orientation);
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}