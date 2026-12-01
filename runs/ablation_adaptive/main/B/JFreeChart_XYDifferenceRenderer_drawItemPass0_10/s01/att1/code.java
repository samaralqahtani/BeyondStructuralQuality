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

    if (!isInitialItem(x_series, x_item)) {
        return;
    }

    boolean b_impliedZeroSubtrahend = isSingleSeries(x_dataset);

    if (isEitherSeriesDegenerate(x_dataset, b_impliedZeroSubtrahend) || areSeriesDisjoint(x_dataset, b_impliedZeroSubtrahend)) {
        return;
    }

    LinkedList<Double> l_minuendXs = new LinkedList<>();
    LinkedList<Double> l_minuendYs = new LinkedList<>();
    LinkedList<Double> l_subtrahendXs = new LinkedList<>();
    LinkedList<Double> l_subtrahendYs = new LinkedList<>();
    LinkedList<Double> l_polygonXs = new LinkedList<>();
    LinkedList<Double> l_polygonYs = new LinkedList<>();

    State state = initializeState(x_dataset, b_impliedZeroSubtrahend, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs);

    fastForwardThroughLeadingTails(x_dataset, b_impliedZeroSubtrahend, state, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs);

    while (!state.isMinuendDone() && !state.isSubtrahendDone()) {
        updateStateForCurrentIteration(x_dataset, b_impliedZeroSubtrahend, state, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs);

        if (state.isIntersect()) {
            handleIntersection(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, state, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs, l_polygonXs, l_polygonYs);
        }

        advanceState(x_dataset, state);
    }

    checkAndHandleFinalPolygonClipping(x_dataset, state, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs);

    createFinalPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, state, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs, l_polygonXs, l_polygonYs);
}