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
        drawDeviation(g2, (State) state, dataArea, plot, domainAxis,
                rangeAxis, (IntervalXYDataset) dataset, series, item);
    }

    if (isLinePass(pass)) {
        drawSeriesLine(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item, pass);
    }
    else if (isItemPass(pass)) {
        drawItemShape(g2, dataArea, info, plot, domainAxis, rangeAxis,
                dataset, series, item, crosshairState, pass);
    }
}

private void drawDeviation(Graphics2D g2,
                           State state,
                           Rectangle2D dataArea,
                           XYPlot plot,
                           ValueAxis domainAxis,
                           ValueAxis rangeAxis,
                           IntervalXYDataset dataset,
                           int series,
                           int item) {

    addDeviationCoordinates(state, dataArea, plot, domainAxis, rangeAxis,
            dataset, series, item);

    if (item == dataset.getItemCount(series) - 1) {
        fillDeviationArea(g2, state, series, item);
    }
}

private void addDeviationCoordinates(State state,
                                     Rectangle2D dataArea,
                                     XYPlot plot,
                                     ValueAxis domainAxis,
                                     ValueAxis rangeAxis,
                                     IntervalXYDataset dataset,
                                     int series,
                                     int item) {

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double x = domainAxis.valueToJava2D(
            dataset.getXValue(series, item), dataArea, domainEdge);
    double low = rangeAxis.valueToJava2D(
            dataset.getStartYValue(series, item), dataArea, rangeEdge);
    double high = rangeAxis.valueToJava2D(
            dataset.getEndYValue(series, item), dataArea, rangeEdge);

    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        state.lowerCoordinates.add(new double[] {low, x});
        state.upperCoordinates.add(new double[] {high, x});
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        state.lowerCoordinates.add(new double[] {x, low});
        state.upperCoordinates.add(new double[] {x, high});
    }
}

private void fillDeviationArea(Graphics2D g2,
                               State state,
                               int series,
                               int item) {

    GeneralPath area = createDeviationArea(
            state.lowerCoordinates, state.upperCoordinates);
    Composite originalComposite = g2.getComposite();

    try {
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, this.alpha));
        g2.setPaint(getItemFillPaint(series, item));
        g2.fill(area);
    }
    finally {
        g2.setComposite(originalComposite);
    }

    state.lowerCoordinates.clear();
    state.upperCoordinates.clear();
}

private GeneralPath createDeviationArea(List lowerCoordinates,
                                        List upperCoordinates) {

    GeneralPath area = new GeneralPath();
    double[] coordinates = (double[]) lowerCoordinates.get(0);
    area.moveTo((float) coordinates[0], (float) coordinates[1]);

    int i;
    for (i = 1; i < lowerCoordinates.size(); i++) {
        coordinates = (double[]) lowerCoordinates.get(i);
        area.lineTo((float) coordinates[0], (float) coordinates[1]);
    }

    for (i = upperCoordinates.size() - 1; i >= 0; i--) {
        coordinates = (double[]) upperCoordinates.get(i);
        area.lineTo((float) coordinates[0], (float) coordinates[1]);
    }

    area.closePath();
    return area;
}

private void drawSeriesLine(Graphics2D g2,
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
        State deviationState = (State) state;
        deviationState.seriesPath.reset();
        deviationState.setLastPointGood(false);
    }

    if (getItemLineVisible(series, item)) {
        drawPrimaryLineAsPath(state, g2, plot, dataset, pass, series, item,
                domainAxis, rangeAxis, dataArea);
    }
}

private void drawItemShape(Graphics2D g2,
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

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    drawSecondaryPass(g2, plot, dataset, pass, series, item, domainAxis,
            dataArea, rangeAxis, crosshairState, entities);
}