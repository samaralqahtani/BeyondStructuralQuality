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
        drawShadingPass(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item);
    }

    if (isLinePass(pass)) {
        drawLinePass(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item, pass);
    } else if (isItemPass(pass)) {
        drawItemPass(g2, dataArea, info, plot, domainAxis, rangeAxis,
                dataset, series, item, crosshairState, pass);
    }
}

private void drawShadingPass(Graphics2D g2,
                             XYItemRendererState state,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item) {

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    State rendererState = (State) state;

    addIntervalCoordinates(rendererState, intervalDataset, dataArea, plot,
            domainAxis, rangeAxis, series, item);

    if (item == dataset.getItemCount(series) - 1) {
        fillIntervalArea(g2, rendererState, series, item);
    }
}

private void addIntervalCoordinates(State state,
                                    IntervalXYDataset dataset,
                                    Rectangle2D dataArea,
                                    XYPlot plot,
                                    ValueAxis domainAxis,
                                    ValueAxis rangeAxis,
                                    int series,
                                    int item) {

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double x = domainAxis.valueToJava2D(
            dataset.getXValue(series, item), dataArea, domainEdge);
    double yLow = rangeAxis.valueToJava2D(
            dataset.getStartYValue(series, item), dataArea, rangeEdge);
    double yHigh = rangeAxis.valueToJava2D(
            dataset.getEndYValue(series, item), dataArea, rangeEdge);

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        state.lowerCoordinates.add(new double[] {yLow, x});
        state.upperCoordinates.add(new double[] {yHigh, x});
    } else {
        state.lowerCoordinates.add(new double[] {x, yLow});
        state.upperCoordinates.add(new double[] {x, yHigh});
    }
}

private void fillIntervalArea(Graphics2D g2,
                              State state,
                              int series,
                              int item) {

    GeneralPath area = createIntervalPath(state);
    Composite originalComposite = g2.getComposite();

    try {
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, this.alpha));
        g2.setPaint(getItemFillPaint(series, item));
        g2.fill(area);
    } finally {
        g2.setComposite(originalComposite);
        state.lowerCoordinates.clear();
        state.upperCoordinates.clear();
    }
}

private GeneralPath createIntervalPath(State state) {
    GeneralPath area = new GeneralPath();

    double[] coordinates = getCoordinates(state.lowerCoordinates, 0);
    area.moveTo((float) coordinates[0], (float) coordinates[1]);

    for (int i = 1; i < state.lowerCoordinates.size(); i++) {
        coordinates = getCoordinates(state.lowerCoordinates, i);
        area.lineTo((float) coordinates[0], (float) coordinates[1]);
    }

    for (int i = state.upperCoordinates.size() - 1; i >= 0; i--) {
        coordinates = getCoordinates(state.upperCoordinates, i);
        area.lineTo((float) coordinates[0], (float) coordinates[1]);
    }

    area.closePath();
    return area;
}

private double[] getCoordinates(java.util.List coordinates, int index) {
    return (double[]) coordinates.get(index);
}

private void drawLinePass(Graphics2D g2,
                          XYItemRendererState state,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          int series,
                          int item,
                          int pass) {

    if (item == 0) {
        State rendererState = (State) state;
        rendererState.seriesPath.reset();
        rendererState.setLastPointGood(false);
    }

    if (getItemLineVisible(series, item)) {
        drawPrimaryLineAsPath(state, g2, plot, dataset, pass, series, item,
                domainAxis, rangeAxis, dataArea);
    }
}

private void drawItemPass(Graphics2D g2,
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

    EntityCollection entities = info == null
            ? null
            : info.getOwner().getEntityCollection();

    drawSecondaryPass(g2, plot, dataset, pass, series, item, domainAxis,
            dataArea, rangeAxis, crosshairState, entities);
}