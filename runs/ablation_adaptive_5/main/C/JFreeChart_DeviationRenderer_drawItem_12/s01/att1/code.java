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
        return;
    }

    if (isItemPass(pass)) {
        EntityCollection entities = null;
        if (info != null) {
            entities = info.getOwner().getEntityCollection();
        }

        drawSecondaryPass(g2, plot, dataset, pass, series, item,
                domainAxis, dataArea, rangeAxis, crosshairState, entities);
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

    if (item != dataset.getItemCount(series) - 1) {
        return;
    }

    fillDeviationArea(g2, state, series, item);
    state.lowerCoordinates.clear();
    state.upperCoordinates.clear();
}

private void addDeviationCoordinates(State state,
                                     Rectangle2D dataArea,
                                     XYPlot plot,
                                     ValueAxis domainAxis,
                                     ValueAxis rangeAxis,
                                     IntervalXYDataset dataset,
                                     int series,
                                     int item) {

    double x = dataset.getXValue(series, item);
    double yLow = dataset.getStartYValue(series, item);
    double yHigh = dataset.getEndYValue(series, item);

    double xx = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double yyLow = rangeAxis.valueToJava2D(
            yLow, dataArea, plot.getRangeAxisEdge());
    double yyHigh = rangeAxis.valueToJava2D(
            yHigh, dataArea, plot.getRangeAxisEdge());

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        state.lowerCoordinates.add(new double[] {yyLow, xx});
        state.upperCoordinates.add(new double[] {yyHigh, xx});
    }
    else {
        state.lowerCoordinates.add(new double[] {xx, yyLow});
        state.upperCoordinates.add(new double[] {xx, yyHigh});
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
}

private GeneralPath createDeviationPath(List lowerCoordinates,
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