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

    if (!getItemVisible(series, item)) {
        return;
    }

    if (pass == 0) {
        handleFirstPass(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, series, item);
    } else if (isLinePass(pass)) {
        handleLinePass(state, g2, plot, dataset, pass, series, item, domainAxis, rangeAxis, dataArea);
    } else if (isItemPass(pass)) {
        handleItemPass(g2, info, plot, dataset, pass, series, item, domainAxis, dataArea, rangeAxis, crosshairState);
    }
}

private void handleFirstPass(Graphics2D g2,
                             XYItemRendererState state,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item) {

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    State drState = (State) state;

    double x = intervalDataset.getXValue(series, item);
    double yLow = intervalDataset.getStartYValue(series, item);
    double yHigh = intervalDataset.getEndYValue(series, item);

    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, plot.getRangeAxisEdge());
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, plot.getRangeAxisEdge());

    addCoordinates(drState, plot.getOrientation(), xx, yyLow, yyHigh);

    if (isLastItemInSeries(dataset, series, item)) {
        drawShadedArea(g2, drState, series, item);
        clearCoordinates(drState);
    }
}

private void addCoordinates(State drState, PlotOrientation orientation, double xx, double yyLow, double yyHigh) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        drState.lowerCoordinates.add(new double[]{yyLow, xx});
        drState.upperCoordinates.add(new double[]{yyHigh, xx});
    } else if (orientation == PlotOrientation.VERTICAL) {
        drState.lowerCoordinates.add(new double[]{xx, yyLow});
        drState.upperCoordinates.add(new double[]{xx, yyHigh});
    }
}

private boolean isLastItemInSeries(XYDataset dataset, int series, int item) {
    return item == (dataset.getItemCount(series) - 1);
}

private void drawShadedArea(Graphics2D g2, State drState, int series, int item) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, this.alpha));
    g2.setPaint(getItemFillPaint(series, item));

    GeneralPath area = createShadedArea(drState);
    g2.fill(area);
    g2.setComposite(originalComposite);
}

private GeneralPath createShadedArea(State drState) {
    GeneralPath area = new GeneralPath();
    double[] coords = drState.lowerCoordinates.get(0);
    area.moveTo((float) coords[0], (float) coords[1]);

    for (int i = 1; i < drState.lowerCoordinates.size(); i++) {
        coords = drState.lowerCoordinates.get(i);
        area.lineTo((float) coords[0], (float) coords[1]);
    }

    for (int i = drState.upperCoordinates.size() - 1; i >= 0; i--) {
        coords = drState.upperCoordinates.get(i);
        area.lineTo((float) coords[0], (float) coords[1]);
    }

    area.closePath();
    return area;
}

private void clearCoordinates(State drState) {
    drState.lowerCoordinates.clear();
    drState.upperCoordinates.clear();
}

private void handleLinePass(XYItemRendererState state,
                            Graphics2D g2,
                            XYPlot plot,
                            XYDataset dataset,
                            int pass,
                            int series,
                            int item,
                            ValueAxis domainAxis,
                            ValueAxis rangeAxis,
                            Rectangle2D dataArea) {

    State s = (State) state;
    if (item == 0) {
        s.seriesPath.reset();
        s.setLastPointGood(false);
    }

    if (getItemLineVisible(series, item)) {
        drawPrimaryLineAsPath(state, g2, plot, dataset, pass, series, item, domainAxis, rangeAxis, dataArea);
    }
}

private void handleItemPass(Graphics2D g2,
                            PlotRenderingInfo info,
                            XYPlot plot,
                            XYDataset dataset,
                            int pass,
                            int series,
                            int item,
                            ValueAxis domainAxis,
                            Rectangle2D dataArea,
                            ValueAxis rangeAxis,
                            CrosshairState crosshairState) {

    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    drawSecondaryPass(g2, plot, dataset, pass, series, item, domainAxis, dataArea, rangeAxis, crosshairState, entities);
}