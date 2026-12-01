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

    if (!((0 == x_series) && (0 == x_item))) {
        return;
    }

    boolean b_impliedZeroSubtrahend = (1 == x_dataset.getSeriesCount());

    // check if either series is a degenerate case (i.e. less than 2 points)
    if (isEitherSeriesDegenerate(x_dataset, b_impliedZeroSubtrahend)) {
        return;
    }

    // check if series are disjoint (i.e. domain-spans do not overlap)
    if (!b_impliedZeroSubtrahend && areSeriesDisjoint(x_dataset)) {
        return;
    }

    // polygon definitions
    LinkedList l_minuendXs    = new LinkedList();
    LinkedList l_minuendYs    = new LinkedList();
    LinkedList l_subtrahendXs = new LinkedList();
    LinkedList l_subtrahendYs = new LinkedList();
    LinkedList l_polygonXs    = new LinkedList();
    LinkedList l_polygonYs    = new LinkedList();

    // state
    State state = new State(x_dataset, b_impliedZeroSubtrahend);

    // fast-forward through leading tails
    fastForwardThroughLeadingTails(state, x_dataset, b_impliedZeroSubtrahend);

    // start of algorithm
    while (!state.b_minuendDone && !state.b_subtrahendDone) {
        updateState(state, x_dataset, b_impliedZeroSubtrahend);

        if (state.b_intersect) {
            createPolygonFromIntersect(state, x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis);
        }

        // advance the minuend if needed
        if (state.l_x2 <= state.l_x4) {
            state.l_minuendItem++;
            state.b_minuendAdvanced = true;
        } else {
            state.b_minuendAdvanced = false;
        }

        // advance the subtrahend if needed
        if (state.l_x4 <= state.l_x2) {
            state.l_subtrahendItem++;
            state.b_subtrahendAdvanced = true;
        } else {
            state.b_subtrahendAdvanced = false;
        }

        state.b_minuendDone    = (state.l_minuendItem == (state.l_minuendItemCount - 1));
        state.b_subtrahendDone = (state.l_subtrahendItem == (state.l_subtrahendItemCount - 1));
    }

    // check if the final polygon needs to be clipped
    checkFinalPolygonNeedsToBeClipped(state, x_dataset);

    // create the polygon
    createFinalPolygon(state, x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis);
}