protected void drawItemPass0(Graphics2D x_graphics,
                             Rectangle2D x_dataArea,
                             PlotRenderingInfo x_info,
                             XYPlot x_plot,
                             ValueAxis x_domainAxis,
                             ValueAxis x_rangeAxis,
                             XYDataset x_dataset,
                             int x_series,
                             int x_item,
                             CrosshairState x_crosshairState) {

    if (isInvalidSeries(x_series, x_item)) {
        return;
    }

    boolean b_impliedZeroSubtrahend = (1 == x_dataset.getSeriesCount());

    if (isEitherSeriesDegenerate(x_dataset, b_impliedZeroSubtrahend) || areSeriesDisjoint(x_dataset, b_impliedZeroSubtrahend)) {
        return;
    }

    LinkedList<Double> l_minuendXs = new LinkedList<>();
    LinkedList<Double> l_minuendYs = new LinkedList<>();
    LinkedList<Double> l_subtrahendXs = new LinkedList<>();
    LinkedList<Double> l_subtrahendYs = new LinkedList<>();
    LinkedList<Double> l_polygonXs = new LinkedList<>();
    LinkedList<Double> l_polygonYs = new LinkedList<>();

    State state = initializeState(x_dataset, b_impliedZeroSubtrahend);

    fastForwardThroughLeadingTails(x_dataset, b_impliedZeroSubtrahend, state);

    while (!state.b_minuendDone && !state.b_subtrahendDone) {
        updateState(x_dataset, b_impliedZeroSubtrahend, state);

        if (state.b_intersect) {
            createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, state, l_polygonXs, l_polygonYs);
        }

        advanceState(x_dataset, state);
    }

    checkFinalPolygon(x_dataset, state);

    createFinalPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, state, l_polygonXs, l_polygonYs);
}