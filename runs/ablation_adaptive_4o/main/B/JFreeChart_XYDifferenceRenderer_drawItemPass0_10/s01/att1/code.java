protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;

    if (isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) || 
        (!impliedZeroSubtrahend && areSeriesDisjoint(dataset))) {
        return;
    }

    LinkedList<Double> minuendXs = new LinkedList<>();
    LinkedList<Double> minuendYs = new LinkedList<>();
    LinkedList<Double> subtrahendXs = new LinkedList<>();
    LinkedList<Double> subtrahendYs = new LinkedList<>();
    LinkedList<Double> polygonXs = new LinkedList<>();
    LinkedList<Double> polygonYs = new LinkedList<>();

    SeriesState minuendState = initializeSeriesState(dataset, 0);
    SeriesState subtrahendState = impliedZeroSubtrahend ? initializeZeroSubtrahendState(dataset) : initializeSeriesState(dataset, 1);

    fastForwardLeadingTails(dataset, minuendState, subtrahendState, impliedZeroSubtrahend, minuendXs, minuendYs, subtrahendXs, subtrahendYs);

    processSeries(dataset, graphics, dataArea, plot, domainAxis, rangeAxis, impliedZeroSubtrahend, 
                  minuendState, subtrahendState, minuendXs, minuendYs, subtrahendXs, subtrahendYs, polygonXs, polygonYs);

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, minuendState, subtrahendState, 
                    minuendXs, minuendYs, subtrahendXs, subtrahendYs, polygonXs, polygonYs);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private SeriesState initializeSeriesState(XYDataset dataset, int seriesIndex) {
    SeriesState state = new SeriesState();
    state.itemCount = dataset.getItemCount(seriesIndex);
    return state;
}

private SeriesState initializeZeroSubtrahendState(XYDataset dataset) {
    SeriesState state = new SeriesState();
    state.itemCount = 2;
    state.currentX = dataset.getXValue(0, 0);
    state.nextX = dataset.getXValue(0, dataset.getItemCount(0) - 1);
    state.currentY = 0.0;
    state.nextY = 0.0;
    return state;
}

private void fastForwardLeadingTails(XYDataset dataset, SeriesState minuendState, SeriesState subtrahendState, 
                                     boolean impliedZeroSubtrahend, LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, 
                                     LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    boolean fastForwardDone = false;
    while (!fastForwardDone) {
        updateCurrentAndNextPoints(dataset, minuendState, 0);
        if (impliedZeroSubtrahend) {
            updateZeroSubtrahendPoints(subtrahendState);
        } else {
            updateCurrentAndNextPoints(dataset, subtrahendState, 1);
        }

        if (minuendState.nextX <= subtrahendState.currentX) {
            minuendState.item++;
            continue;
        }

        if (subtrahendState.nextX <= minuendState.currentX) {
            subtrahendState.item++;
            continue;
        }

        clipInitialPolygon(minuendState, subtrahendState, minuendXs, minuendYs, subtrahendXs, subtrahendYs);
        fastForwardDone = true;
    }
}

private void updateCurrentAndNextPoints(XYDataset dataset, SeriesState state, int seriesIndex) {
    state.currentX = dataset.getXValue(seriesIndex, state.item);
    state.currentY = dataset.getYValue(seriesIndex, state.item);
    state.nextX = dataset.getXValue(seriesIndex, state.item + 1);
    state.nextY = dataset.getYValue(seriesIndex, state.item + 1);
}

private void updateZeroSubtrahendPoints(SeriesState state) {
    state.currentX = state.currentX;
    state.currentY = 0.0;
    state.nextX = state.nextX;
    state.nextY = 0.0;
}

private void clipInitialPolygon(SeriesState minuendState, SeriesState subtrahendState, 
                                LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, 
                                LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    if (subtrahendState.currentX < minuendState.currentX && minuendState.currentX < subtrahendState.nextX) {
        double slope = (subtrahendState.nextY - subtrahendState.currentY) / 
                       (subtrahendState.nextX - subtrahendState.currentX);
        subtrahendState.currentY = slope * minuendState.currentX + 
                                   (subtrahendState.currentY - slope * subtrahendState.currentX);
        subtrahendXs.add(subtrahendState.currentX);
        subtrahendYs.add(subtrahendState.currentY);
    }

    if (minuendState.currentX < subtrahendState.currentX && subtrahendState.currentX < minuendState.nextX) {
        double slope = (minuendState.nextY - minuendState.currentY) / 
                       (minuendState.nextX - minuendState.currentX);
        minuendState.currentY = slope * subtrahendState.currentX + 
                                (minuendState.currentY - slope * minuendState.currentX);
        minuendXs.add(minuendState.currentX);
        minuendYs.add(minuendState.currentY);
    }
}

private void processSeries(XYDataset dataset, Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, 
                           ValueAxis domainAxis, ValueAxis rangeAxis, boolean impliedZeroSubtrahend, 
                           SeriesState minuendState, SeriesState subtrahendState, LinkedList<Double> minuendXs, 
                           LinkedList<Double> minuendYs, LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs, 
                           LinkedList<Double> polygonXs, LinkedList<Double> polygonYs) {
    while (!minuendState.isDone() && !subtrahendState.isDone()) {
        updateSeriesPoints(dataset, minuendState, subtrahendState, impliedZeroSubtrahend, minuendXs, minuendYs, subtrahendXs, subtrahendYs);

        Double intersectX = null;
        Double intersectY = null;
        boolean intersect = checkIntersection(minuendState, subtrahendState, intersectX, intersectY);

        if (intersect) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, minuendState, subtrahendState, 
                          minuendXs, minuendYs, subtrahendXs, subtrahendYs, polygonXs, polygonYs, intersectX, intersectY);
        }

        advanceSeries(minuendState, subtrahendState);
    }
}

private void updateSeriesPoints(XYDataset dataset, SeriesState minuendState, SeriesState subtrahendState, 
                                boolean impliedZeroSubtrahend, LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, 
                                LinkedList<Double> subtrahendXs, LinkedList<Double> subtrahendYs) {
    if (!minuendState.isDone() && minuendState.shouldAdvance()) {
        updateCurrentAndNextPoints(dataset, minuendState, 0);
        minuendXs.add(minuendState.currentX);
        minuendYs.add(minuendState.currentY);
    }

    if (!impliedZeroSubtrahend && !subtrahendState.isDone() && subtrahendState.shouldAdvance()) {
        updateCurrentAndNextPoints(dataset, subtrahendState, 1);
        subtrahendXs.add(subtrahendState.currentX);
        subtrahendYs.add(subtrahendState.currentY);
    }
}

private boolean checkIntersection(SeriesState minuendState, SeriesState subtrahendState, Double intersectX, Double intersectY) {
    // Simplified intersection logic
    return false; // Placeholder for actual intersection logic
}

private void createPolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, 
                           ValueAxis rangeAxis, SeriesState minuendState, SeriesState subtrahendState, 
                           LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, LinkedList<Double> subtrahendXs, 
                           LinkedList<Double> subtrahendYs, LinkedList<Double> polygonXs, LinkedList<Double> polygonYs, 
                           Double intersectX, Double intersectY) {
    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);
    polygonXs.add(intersectX);
    polygonYs.add(intersectY);
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean positive = subtrahendState.maxY <= minuendState.maxY && subtrahendState.minY <= minuendState.minY;
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive, polygonXs, polygonYs);

    minuendXs.clear();
    minuendYs.clear();
    subtrahendXs.clear();
    subtrahendYs.clear();
    polygonXs.clear();
    polygonYs.clear();
}

private void advanceSeries(SeriesState minuendState, SeriesState subtrahendState) {
    if (minuendState.nextX <= subtrahendState.nextX) {
        minuendState.item++;
    }
    if (subtrahendState.nextX <= minuendState.nextX) {
        subtrahendState.item++;
    }
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, 
                             ValueAxis rangeAxis, SeriesState minuendState, SeriesState subtrahendState, 
                             LinkedList<Double> minuendXs, LinkedList<Double> minuendYs, LinkedList<Double> subtrahendXs, 
                             LinkedList<Double> subtrahendYs, LinkedList<Double> polygonXs, LinkedList<Double> polygonYs) {
    minuendXs.add(minuendState.nextX);
    minuendYs.add(minuendState.nextY);
    subtrahendXs.add(subtrahendState.nextX);
    subtrahendYs.add(subtrahendState.nextY);

    polygonXs.addAll(minuendXs);
    polygonYs.addAll(minuendYs);
    Collections.reverse(subtrahendXs);
    Collections.reverse(subtrahendYs);
    polygonXs.addAll(subtrahendXs);
    polygonYs.addAll(subtrahendYs);

    boolean positive = subtrahendState.maxY <= minuendState.maxY && subtrahendState.minY <= minuendState.minY;
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive, polygonXs, polygonYs);
}

private static class SeriesState {
    int item = 0;
    int itemCount;
    double currentX, currentY, nextX, nextY;
    double maxY = Double.NEGATIVE_INFINITY;
    double minY = Double.POSITIVE_INFINITY;

    boolean isDone() {
        return item >= itemCount - 1;
    }

    boolean shouldAdvance() {
        return true;
    }
}