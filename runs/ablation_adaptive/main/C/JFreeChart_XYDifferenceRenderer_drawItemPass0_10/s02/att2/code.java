protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, CrosshairState crosshairState) {
    if (series != 0 || item != 0) {
        return;
    }

    boolean impliedZeroSubtrahend = (dataset.getSeriesCount() == 1);

    if (isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) || (!impliedZeroSubtrahend && areSeriesDisjoint(dataset))) {
        return;
    }

    LinkedList<Double> minuendXs = new LinkedList<>();
    LinkedList<Double> minuendYs = new LinkedList<>();
    LinkedList<Double> subtrahendXs = new LinkedList<>();
    LinkedList<Double> subtrahendYs = new LinkedList<>();
    LinkedList<Double> polygonXs = new LinkedList<>();
    LinkedList<Double> polygonYs = new LinkedList<>();

    State state = new State(dataset, impliedZeroSubtrahend);

    fastForwardThroughLeadingTails(state, dataset, impliedZeroSubtrahend);

    while (!state.isMinuendDone() && !state.isSubtrahendDone()) {
        state.updateState(dataset, impliedZeroSubtrahend);

        if (state.isIntersect()) {
            createPolygonFromIntersect(state, graphics, dataArea, plot, domainAxis, rangeAxis);
        }

        if (state.getX2() <= state.getX4()) {
            state.incrementMinuendItem();
        } else {
            state.setMinuendAdvanced(false);
        }

        if (state.getX4() <= state.getX2()) {
            state.incrementSubtrahendItem();
        } else {
            state.setSubtrahendAdvanced(false);
        }

        state.setMinuendDone(state.getMinuendItem() == (state.getMinuendItemCount() - 1));
        state.setSubtrahendDone(state.getSubtrahendItem() == (state.getSubtrahendItemCount() - 1));
    }

    checkFinalPolygonNeedsToBeClipped(state, dataset);

    createFinalPolygon(state, graphics, dataArea, plot, domainAxis, rangeAxis);
}