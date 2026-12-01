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
        drawDeviation(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item);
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
                           XYItemRendererState state,
                           Rectangle2D dataArea,
                           XYPlot plot,
                           ValueAxis domainAxis,
                           ValueAxis rangeAxis,
                           XYDataset dataset,
                           int series,
                           int item) {

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    State deviationState = (State) state;

    addDeviationCoordinates(deviationState, intervalDataset, dataArea, plot,
            domainAxis, rangeAxis, series, item);

    if (item == dataset.getItemCount(series) - 1) {
        fillDeviationArea(g2, deviationState, series, item);
    }
}

private void addDeviationCoordinates(State state,
                                     IntervalXYDataset dataset,
                                     Rectangle2D dataArea,
                                     XYPlot plot,
                                     ValueAxis domainAxis,
                                     ValueAxis rangeAxis,
                                     int series,
                                     int item) {

    double x = dataset.getXValue(series, item);
    double yLow = dataset.getStartYValue(series, item);
    double yHigh = dataset.getEndYValue(series, item);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double translatedX = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double translatedLow = rangeAxis.valueToJava2D(
            yLow, dataArea, rangeEdge);
    double translatedHigh = rangeAxis.valueToJava2D(
            yHigh, dataArea, rangeEdge);

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        state.lowerCoordinates.add(
                new double[] {translatedLow, translatedX});
        state.upperCoordinates.add(
                new double[] {translatedHigh, translatedX});
    }
    else {
        state.lowerCoordinates.add(
                new double[] {translatedX, translatedLow});
        state.upperCoordinates.add(
                new double[] {translatedX, translatedHigh});
    }
}

private void fillDeviationArea(Graphics2D g2,
                               State state,
                               int series,
                               int item) {

    GeneralPath area = createDeviationPath(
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

private GeneralPath createDeviationPath(List lowerCoordinates,
                                        List upperCoordinates) {

    GeneralPath area = new GeneralPath();
    appendCoordinates(area, lowerCoordinates, false);
    appendCoordinates(area, upperCoordinates, true);
    area.closePath();
    return area;
}

private void appendCoordinates(GeneralPath path,
                               List coordinates,
                               boolean reverse) {

    int size = coordinates.size();
    int index = reverse ? size - 1 : 0;
    int increment = reverse ? -1 : 1;

    while (index >= 0 && index < size) {
        double[] point = (double[]) coordinates.get(index);
        if (path.getCurrentPoint() == null) {
            path.moveTo((float) point[0], (float) point[1]);
        }
        else {
            path.lineTo((float) point[0], (float) point[1]);
        }
        index += increment;
    }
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