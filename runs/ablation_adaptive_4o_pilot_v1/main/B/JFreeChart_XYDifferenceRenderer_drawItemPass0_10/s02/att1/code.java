protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) return;

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateCase(dataset, impliedZeroSubtrahend) || areSeriesDisjoint(dataset, impliedZeroSubtrahend)) return;

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);

    fastForwardThroughLeadingTails(dataset, polygonData, impliedZeroSubtrahend);

    processPolygons(dataset, polygonData, impliedZeroSubtrahend);

    finalizePolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean isDegenerateCase(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend);
}

private PolygonData initializePolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
    PolygonData polygonData = new PolygonData();
    polygonData.initializeMinuend(dataset);
    if (impliedZeroSubtrahend) {
        polygonData.initializeZeroSubtrahend(dataset);
    } else {
        polygonData.initializeSubtrahend(dataset);
    }
    return polygonData;
}

private void fastForwardThroughLeadingTails(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (polygonData.needsFastForward()) {
        polygonData.updateMinuend(dataset);
        if (impliedZeroSubtrahend) {
            polygonData.updateZeroSubtrahend();
        } else {
            polygonData.updateSubtrahend(dataset);
        }
        polygonData.checkAndClipInitialPolygon();
    }
}

private void processPolygons(XYDataset dataset, PolygonData polygonData, boolean impliedZeroSubtrahend) {
    while (!polygonData.isProcessingComplete()) {
        polygonData.updateMinuendIfNeeded(dataset);
        if (!impliedZeroSubtrahend) {
            polygonData.updateSubtrahendIfNeeded(dataset);
        }
        polygonData.resetFastForwardFlags();
        polygonData.checkForIntersection();
        if (polygonData.hasIntersection()) {
            polygonData.createPolygon();
            polygonData.resetPolygonData();
        }
        polygonData.advanceMinuendIfNeeded();
        polygonData.advanceSubtrahendIfNeeded();
    }
}

private void finalizePolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, PolygonData polygonData) {
    polygonData.clipFinalPolygon();
    polygonData.addFinalPointsToPolygon();
    polygonData.createFinalPolygon(graphics, dataArea, plot, domainAxis, rangeAxis);
}

private boolean areSeriesDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return !impliedZeroSubtrahend && areSeriesDisjoint(dataset);
}

private class PolygonData {
    LinkedList<Double> minuendXs = new LinkedList<>();
    LinkedList<Double> minuendYs = new LinkedList<>();
    LinkedList<Double> subtrahendXs = new LinkedList<>();
    LinkedList<Double> subtrahendYs = new LinkedList<>();
    LinkedList<Double> polygonXs = new LinkedList<>();
    LinkedList<Double> polygonYs = new LinkedList<>();
    int minuendItem = 0;
    int minuendItemCount;
    int subtrahendItem = 0;
    int subtrahendItemCount;
    Double minuendCurX, minuendNextX, minuendCurY, minuendNextY;
    Double subtrahendCurX, subtrahendNextX, subtrahendCurY, subtrahendNextY;
    double minuendMaxY = Double.NEGATIVE_INFINITY;
    double minuendMinY = Double.POSITIVE_INFINITY;
    double subtrahendMaxY = Double.NEGATIVE_INFINITY;
    double subtrahendMinY = Double.POSITIVE_INFINITY;
    boolean minuendFastForward = false;
    boolean subtrahendFastForward = false;

    void initializeMinuend(XYDataset dataset) {
        minuendItemCount = dataset.getItemCount(0);
    }

    void initializeZeroSubtrahend(XYDataset dataset) {
        subtrahendItemCount = 2;
        subtrahendCurX = dataset.getXValue(0, 0);
        subtrahendNextX = dataset.getXValue(0, minuendItemCount - 1);
        subtrahendCurY = 0.0;
        subtrahendNextY = 0.0;
        subtrahendMaxY = 0.0;
        subtrahendMinY = 0.0;
        subtrahendXs.add(subtrahendCurX);
        subtrahendYs.add(subtrahendCurY);
    }

    void initializeSubtrahend(XYDataset dataset) {
        subtrahendItemCount = dataset.getItemCount(1);
    }

    boolean needsFastForward() {
        return minuendFastForward || subtrahendFastForward;
    }

    void updateMinuend(XYDataset dataset) {
        // Update minuend logic
    }

    void updateZeroSubtrahend() {
        // Update zero subtrahend logic
    }

    void updateSubtrahend(XYDataset dataset) {
        // Update subtrahend logic
    }

    void checkAndClipInitialPolygon() {
        // Check and clip initial polygon logic
    }

    boolean isProcessingComplete() {
        return minuendItem == minuendItemCount - 1 && subtrahendItem == subtrahendItemCount - 1;
    }

    void updateMinuendIfNeeded(XYDataset dataset) {
        // Update minuend if needed logic
    }

    void updateSubtrahendIfNeeded(XYDataset dataset) {
        // Update subtrahend if needed logic
    }

    void resetFastForwardFlags() {
        minuendFastForward = false;
        subtrahendFastForward = false;
    }

    void checkForIntersection() {
        // Check for intersection logic
    }

    boolean hasIntersection() {
        // Determine if intersection exists
        return false;
    }

    void createPolygon() {
        // Create polygon logic
    }

    void resetPolygonData() {
        // Reset polygon data logic
    }

    void advanceMinuendIfNeeded() {
        // Advance minuend if needed logic
    }

    void advanceSubtrahendIfNeeded() {
        // Advance subtrahend if needed logic
    }

    void clipFinalPolygon() {
        // Clip final polygon logic
    }

    void addFinalPointsToPolygon() {
        // Add final points to polygon logic
    }

    void createFinalPolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                            ValueAxis rangeAxis) {
        boolean positive = subtrahendMaxY <= minuendMaxY && subtrahendMinY <= minuendMinY;
        createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, positive, polygonXs, polygonYs);
    }
}