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
        handleShadingPass(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, series, item);
    } else if (isLinePass(pass)) {
        handleLinePass(state, g2, plot, dataset, pass, series, item, domainAxis, rangeAxis, dataArea);
    } else if (isItemPass(pass)) {
        handleItemPass(g2, info, plot, dataset, pass, series, item, domainAxis, dataArea, rangeAxis, crosshairState);
    }
}

private void handleShadingPass(Graphics2D g2,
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

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();

    double xx = domainAxis.valueToJava2D(x, dataArea, xAxisLocation);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, yAxisLocation);
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, yAxisLocation);

    addCoordinatesToState(drState, plot.getOrientation(), xx, yyLow, yyHigh);

    if (item == (dataset.getItemCount(series) - 1)) {
        drawShadedArea(g2, drState, series, item);
    }
}

private void addCoordinatesToState(State drState, PlotOrientation orientation, double xx, double yyLow, double yyHigh) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        drState.lowerCoordinates.add(new double[]{yyLow, xx});
        drState.upperCoordinates.add(new double[]{yyHigh, xx});
    } else if (orientation == PlotOrientation.VERTICAL) {
        drState.lowerCoordinates.add(new double[]{xx, yyLow});
        drState.upperCoordinates.add(new double[]{xx, yyHigh});
    }
}

private void drawShadedArea(Graphics2D g2, State drState, int series, int item) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, this.alpha));
    g2.setPaint(getItemFillPaint(series, item));

    GeneralPath area = new GeneralPath();
    buildShadedAreaPath(area, drState);

    g2.fill(area);
    g2.setComposite(originalComposite);

    drState.lowerCoordinates.clear();
    drState.upperCoordinates.clear();
}

private void buildShadedAreaPath(GeneralPath area, State drState) {
    double[] coords = (double[]) drState.lowerCoordinates.get(0);
    area.moveTo((float) coords[0], (float) coords[1]);

    for (int i = 1; i < drState.lowerCoordinates.size(); i++) {
        coords = (double[]) drState.lowerCoordinates.get(i);
        area.lineTo((float) coords[0], (float) coords[1]);
    }

    int count = drState.upperCoordinates.size();
    coords = (double[]) drState.upperCoordinates.get(count - 1);
    area.lineTo((float) coords[0], (float) coords[1]);

    for (int i = count - 2; i >= 0; i--) {
        coords = (double[]) drState.upperCoordinates.get(i);
        area.lineTo((float) coords[0], (float) coords[1]);
    }

    area.closePath();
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

    if (item == 0) {
        State s = (State) state;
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