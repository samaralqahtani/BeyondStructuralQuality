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

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();

    double xx = domainAxis.valueToJava2D(x, dataArea, xAxisLocation);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, yAxisLocation);
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, yAxisLocation);

    addCoordinatesToState(plot.getOrientation(), drState, xx, yyLow, yyHigh);

    if (item == (dataset.getItemCount(series) - 1)) {
        drawShadedArea(g2, drState, series, item);
    }
}

private void addCoordinatesToState(PlotOrientation orientation, State drState, double xx, double yyLow, double yyHigh) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        drState.lowerCoordinates.add(new Double[]{yyLow, xx});
        drState.upperCoordinates.add(new Double[]{yyHigh, xx});
    } else if (orientation == PlotOrientation.VERTICAL) {
        drState.lowerCoordinates.add(new Double[]{xx, yyLow});
        drState.upperCoordinates.add(new Double[]{xx, yyHigh});
    }
}

private void drawShadedArea(Graphics2D g2, State drState, int series, int item) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, this.alpha));
    g2.setPaint(getItemFillPaint(series, item));

    GeneralPath area = createShadedArea(drState);
    g2.fill(area);
    g2.setComposite(originalComposite);

    drState.lowerCoordinates.clear();
    drState.upperCoordinates.clear();
}

private GeneralPath createShadedArea(State drState) {
    GeneralPath area = new GeneralPath();
    Double[] coords = drState.lowerCoordinates.get(0);
    area.moveTo(coords[0].floatValue(), coords[1].floatValue());

    for (int i = 1; i < drState.lowerCoordinates.size(); i++) {
        coords = drState.lowerCoordinates.get(i);
        area.lineTo(coords[0].floatValue(), coords[1].floatValue());
    }

    for (int i = drState.upperCoordinates.size() - 1; i >= 0; i--) {
        coords = drState.upperCoordinates.get(i);
        area.lineTo(coords[0].floatValue(), coords[1].floatValue());
    }

    area.closePath();
    return area;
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