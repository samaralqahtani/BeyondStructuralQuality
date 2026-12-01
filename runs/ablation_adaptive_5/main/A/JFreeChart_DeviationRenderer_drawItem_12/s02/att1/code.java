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
        drawShadedAreaItem(g2, state, dataArea, plot, domainAxis, rangeAxis,
                (IntervalXYDataset) dataset, series, item);
    }

    if (isLinePass(pass)) {
        drawLineItem(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item, pass);
    } else if (isItemPass(pass)) {
        drawShapeItem(g2, dataArea, info, plot, domainAxis, rangeAxis,
                dataset, series, item, crosshairState, pass);
    }
}

private void drawShadedAreaItem(Graphics2D g2,
                                XYItemRendererState rendererState,
                                Rectangle2D dataArea,
                                XYPlot plot,
                                ValueAxis domainAxis,
                                ValueAxis rangeAxis,
                                IntervalXYDataset dataset,
                                int series,
                                int item) {

    State state = (State) rendererState;
    addAreaCoordinates(state, dataArea, plot, domainAxis, rangeAxis,
            dataset, series, item);

    if (isLastItem(dataset, series, item)) {
        fillShadedArea(g2, state, series, item);
        clearAreaCoordinates(state);
    }
}

private void addAreaCoordinates(State state,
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
    double yLow = rangeAxis.valueToJava2D(
            dataset.getStartYValue(series, item), dataArea, rangeEdge);
    double yHigh = rangeAxis.valueToJava2D(
            dataset.getEndYValue(series, item), dataArea, rangeEdge);

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        state.lowerCoordinates.add(new double[] {yLow, x});
        state.upperCoordinates.add(new double[] {yHigh, x});
    } else if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        state.lowerCoordinates.add(new double[] {x, yLow});
        state.upperCoordinates.add(new double[] {x, yHigh});
    }
}

private boolean isLastItem(XYDataset dataset, int series, int item) {
    return item == dataset.getItemCount(series) - 1;
}

private void fillShadedArea(Graphics2D g2,
                            State state,
                            int series,
                            int item) {

    GeneralPath area = createAreaPath(state);
    Composite originalComposite = g2.getComposite();

    try {
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, this.alpha));
        g2.setPaint(getItemFillPaint(series, item));
        g2.fill(area);
    } finally {
        g2.setComposite(originalComposite);
    }
}

private GeneralPath createAreaPath(State state) {
    GeneralPath area = new GeneralPath();

    double[] coordinates = getCoordinates(state.lowerCoordinates, 0);
    area.moveTo((float) coordinates[0], (float) coordinates[1]);

    for (int i = 1; i < state.lowerCoordinates.size(); i++) {
        appendLine(area, getCoordinates(state.lowerCoordinates, i));
    }

    for (int i = state.upperCoordinates.size() - 1; i >= 0; i--) {
        appendLine(area, getCoordinates(state.upperCoordinates, i));
    }

    area.closePath();
    return area;
}

private double[] getCoordinates(List coordinates, int index) {
    return (double[]) coordinates.get(index);
}

private void appendLine(GeneralPath path, double[] coordinates) {
    path.lineTo((float) coordinates[0], (float) coordinates[1]);
}

private void clearAreaCoordinates(State state) {
    state.lowerCoordinates.clear();
    state.upperCoordinates.clear();
}

private void drawLineItem(Graphics2D g2,
                          XYItemRendererState rendererState,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          int series,
                          int item,
                          int pass) {

    State state = (State) rendererState;
    if (item == 0) {
        state.seriesPath.reset();
        state.setLastPointGood(false);
    }

    if (getItemLineVisible(series, item)) {
        drawPrimaryLineAsPath(rendererState, g2, plot, dataset, pass,
                series, item, domainAxis, rangeAxis, dataArea);
    }
}

private void drawShapeItem(Graphics2D g2,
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

    drawSecondaryPass(g2, plot, dataset, pass, series, item,
            domainAxis, dataArea, rangeAxis, crosshairState, entities);
}