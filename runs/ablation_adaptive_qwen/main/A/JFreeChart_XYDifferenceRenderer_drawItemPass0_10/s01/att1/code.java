protected void drawItemPass0(Graphics2D graphics,
                             Rectangle2D dataArea,
                             PlotRenderingInfo info,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = hasSingleSeries(dataset);

    if (shouldSkipDrawing(dataset, impliedZeroSubtrahend)) {
        return;
    }

    PolygonData polygonData = new PolygonData(dataset, impliedZeroSubtrahend);
    IntersectionState state = new IntersectionState(polygonData);

    initializeFastForward(state, dataset, impliedZeroSubtrahend);
    
    processIntersectionAlgorithm(state, dataset, impliedZeroSubtrahend);
    
    finalizePolygon(state, dataset);
    
    renderFinalPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, 
                      state, polygonData);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean hasSingleSeries(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean shouldSkipDrawing(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) ||
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private void initializeFastForward(IntersectionState state, XYDataset dataset, 
                                  boolean impliedZeroSubtrahend) {
    fastForwardToOverlappingRegion(state, dataset, impliedZeroSubtrahend);
    handleInitialClipping(state, dataset, impliedZeroSubtrahend);
}

private void processIntersectionAlgorithm(IntersectionState state, 
                                         XYDataset dataset, 
                                         boolean impliedZeroSubtrahend) {
    while (!state.isMinuendDone() && !state.isSubtrahendDone()) {
        updateCurrentPoints(state, dataset, impliedZeroSubtrahend);
        handleIntersection(state);
        advancePointers(state);
    }
}

private void updateCurrentPoints(IntersectionState state, XYDataset dataset, 
                                boolean impliedZeroSubtrahend) {
    if (state.shouldUpdateMinuend()) {
        updateMinuendPoint(state, dataset);
    }
    
    if (!impliedZeroSubtrahend && state.shouldUpdateSubtrahend()) {
        updateSubtrahendPoint(state, dataset);
    }
}

private void handleIntersection(IntersectionState state) {
    IntersectionResult result = computeIntersection(state);
    
    if (result.hasIntersection()) {
        processIntersectionPoint(state, result);
    }
    
    state.resetFastForwardFlags();
}

private void advancePointers(IntersectionState state) {
    state.advanceMinuendIfNeeded();
    state.advanceSubtrahendIfNeeded();
    state.updateDoneStatus();
}

private void finalizePolygon(IntersectionState state, XYDataset dataset) {
    handleFinalClipping(state, dataset);
    addFinalPoints(state, dataset);
}

private void renderFinalPolygon(Graphics2D graphics, Rectangle2D dataArea, 
                               XYPlot plot, ValueAxis domainAxis, 
                               ValueAxis rangeAxis, IntersectionState state, 
                               PolygonData polygonData) {
    boolean isPositive = determinePolygonPositivity(state);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, 
                  isPositive, polygonData.polygonXs, polygonData.polygonYs);
}

// Helper classes to encapsulate data and state
private static class PolygonData {
    final LinkedList<Double> minuendXs = new LinkedList<>();
    final LinkedList<Double> minuendYs = new LinkedList<>();
    final LinkedList<Double> subtrahendXs = new LinkedList<>();
    final LinkedList<Double> subtrahendYs = new LinkedList<>();
    final LinkedList<Double> polygonXs = new LinkedList<>();
    final LinkedList<Double> polygonYs = new LinkedList<>();
    
    double minuendMaxY = Double.NEGATIVE_INFINITY;
    double minuendMinY = Double.POSITIVE_INFINITY;
    double subtrahendMaxY = Double.NEGATIVE_INFINITY;
    double subtrahendMinY = Double.POSITIVE_INFINITY;
    
    PolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
        // Initialize based on dataset properties
    }
}

private static class IntersectionState {
    private final PolygonData polygonData;
    private int minuendItem = 0;
    private int subtrahendItem = 0;
    private boolean minuendDone = false;
    private boolean subtrahendDone = false;
    private boolean minuendAdvanced = true;
    private boolean subtrahendAdvanced = true;
    private boolean minuendAtIntersect = false;
    private boolean subtrahendAtIntersect = false;
    private boolean colinear = false;
    
    IntersectionState(PolygonData polygonData) {
        this.polygonData = polygonData;
    }
    
    boolean isMinuendDone() { return minuendDone; }
    boolean isSubtrahendDone() { return subtrahendDone; }
    boolean shouldUpdateMinuend() { 
        return !minuendDone && minuendAdvanced; 
    }
    boolean shouldUpdateSubtrahend() { 
        return !subtrahendDone && subtrahendAdvanced; 
    }
    
    void resetFastForwardFlags() {
        // Reset fast forward flags
    }
    
    void advanceMinuendIfNeeded() {
        // Advance logic
    }
    
    void advanceSubtrahendIfNeeded() {
        // Advance logic
    }
    
    void updateDoneStatus() {
        // Update done status
    }
}

private static class IntersectionResult {
    private final Double intersectX;
    private final Double intersectY;
    private final boolean hasIntersection;
    private final boolean minuendAtIntersect;
    private final boolean subtrahendAtIntersect;
    
    IntersectionResult(Double intersectX, Double intersectY, 
                      boolean hasIntersection, boolean minuendAtIntersect, 
                      boolean subtrahendAtIntersect) {
        this.intersectX = intersectX;
        this.intersectY = intersectY;
        this.hasIntersection = hasIntersection;
        this.minuendAtIntersect = minuendAtIntersect;
        this.subtrahendAtIntersect = subtrahendAtIntersect;
    }
    
    boolean hasIntersection() { return hasIntersection; }
    Double getIntersectX() { return intersectX; }
    Double getIntersectY() { return intersectY; }
    boolean isMinuendAtIntersect() { return minuendAtIntersect; }
    boolean isSubtrahendAtIntersect() { return subtrahendAtIntersect; }
}