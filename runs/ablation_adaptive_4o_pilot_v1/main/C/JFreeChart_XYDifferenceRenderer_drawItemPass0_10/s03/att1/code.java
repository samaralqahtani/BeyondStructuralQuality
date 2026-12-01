protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);
    if (isDegenerateCase(dataset, impliedZeroSubtrahend) || areSeriesDisjoint(dataset, impliedZeroSubtrahend)) {
        return;
    }

    PolygonData polygonData = initializePolygonData(dataset, impliedZeroSubtrahend);

    while (!polygonData.isProcessingComplete()) {
        polygonData.updateCurrentAndNextPoints(dataset, impliedZeroSubtrahend);

        if (polygonData.shouldFastForward()) {
            polygonData.fastForward(dataset, impliedZeroSubtrahend);
            continue;
        }

        if (polygonData.checkAndHandleIntersection()) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositive(),
                    polygonData.getPolygonXs(), polygonData.getPolygonYs());
            polygonData.resetPolygonData();
        }

        polygonData.advanceIndices();
    }

    polygonData.handleFinalPolygon(dataset, impliedZeroSubtrahend);
    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonData.isPositive(),
            polygonData.getPolygonXs(), polygonData.getPolygonYs());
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

private boolean areSeriesDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return !impliedZeroSubtrahend && areSeriesDisjoint(dataset);
}

private PolygonData initializePolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
    PolygonData polygonData = new PolygonData();
    polygonData.initialize(dataset, impliedZeroSubtrahend);
    return polygonData;
}

private class PolygonData {
    private LinkedList<Double> minuendXs = new LinkedList<>();
    private LinkedList<Double> minuendYs = new LinkedList<>();
    private LinkedList<Double> subtrahendXs = new LinkedList<>();
    private LinkedList<Double> subtrahendYs = new LinkedList<>();
    private LinkedList<Double> polygonXs = new LinkedList<>();
    private LinkedList<Double> polygonYs = new LinkedList<>();

    private int minuendItem = 0;
    private int subtrahendItem = 0;
    private int minuendItemCount;
    private int subtrahendItemCount;

    private Double minuendCurX, minuendCurY, minuendNextX, minuendNextY;
    private Double subtrahendCurX, subtrahendCurY, subtrahendNextX, subtrahendNextY;

    private boolean minuendDone = false;
    private boolean subtrahendDone = false;
    private boolean minuendAdvanced = true;
    private boolean subtrahendAdvanced = true;

    private double minuendMaxY = Double.NEGATIVE_INFINITY;
    private double minuendMinY = Double.POSITIVE_INFINITY;
    private double subtrahendMaxY = Double.NEGATIVE_INFINITY;
    private double subtrahendMinY = Double.POSITIVE_INFINITY;

    void initialize(XYDataset dataset, boolean impliedZeroSubtrahend) {
        minuendItemCount = dataset.getItemCount(0);
        if (impliedZeroSubtrahend) {
            initializeZeroSubtrahend(dataset);
        } else {
            subtrahendItemCount = dataset.getItemCount(1);
        }
    }

    private void initializeZeroSubtrahend(XYDataset dataset) {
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

    boolean isProcessingComplete() {
        return minuendDone && subtrahendDone;
    }

    void updateCurrentAndNextPoints(XYDataset dataset, boolean impliedZeroSubtrahend) {
        if (!minuendDone && minuendAdvanced) {
            updateMinuendPoints(dataset);
        }
        if (!impliedZeroSubtrahend && !subtrahendDone && subtrahendAdvanced) {
            updateSubtrahendPoints(dataset);
        }
    }

    private void updateMinuendPoints(XYDataset dataset) {
        minuendCurX = dataset.getXValue(0, minuendItem);
        minuendCurY = dataset.getYValue(0, minuendItem);
        minuendNextX = dataset.getXValue(0, minuendItem + 1);
        minuendNextY = dataset.getYValue(0, minuendItem + 1);
        minuendXs.add(minuendCurX);
        minuendYs.add(minuendCurY);
        minuendMaxY = Math.max(minuendMaxY, minuendCurY);
        minuendMinY = Math.min(minuendMinY, minuendCurY);
    }

    private void updateSubtrahendPoints(XYDataset dataset) {
        subtrahendCurX = dataset.getXValue(1, subtrahendItem);
        subtrahendCurY = dataset.getYValue(1, subtrahendItem);
        subtrahendNextX = dataset.getXValue(1, subtrahendItem + 1);
        subtrahendNextY = dataset.getYValue(1, subtrahendItem + 1);
        subtrahendXs.add(subtrahendCurX);
        subtrahendYs.add(subtrahendCurY);
        subtrahendMaxY = Math.max(subtrahendMaxY, subtrahendCurY);
        subtrahendMinY = Math.min(subtrahendMinY, subtrahendCurY);
    }

    boolean shouldFastForward() {
        return minuendNextX <= subtrahendCurX || subtrahendNextX <= minuendCurX;
    }

    void fastForward(XYDataset dataset, boolean impliedZeroSubtrahend) {
        if (minuendNextX <= subtrahendCurX) {
            minuendItem++;
        } else if (subtrahendNextX <= minuendCurX) {
            subtrahendItem++;
        }
    }

    boolean checkAndHandleIntersection() {
        // Simplified intersection logic
        return false; // Placeholder for actual intersection handling
    }

    void resetPolygonData() {
        minuendXs.clear();
        minuendYs.clear();
        subtrahendXs.clear();
        subtrahendYs.clear();
        polygonXs.clear();
        polygonYs.clear();
    }

    void advanceIndices() {
        minuendItem++;
        subtrahendItem++;
        minuendDone = minuendItem >= minuendItemCount - 1;
        subtrahendDone = subtrahendItem >= subtrahendItemCount - 1;
    }

    void handleFinalPolygon(XYDataset dataset, boolean impliedZeroSubtrahend) {
        // Handle final polygon logic
    }

    boolean isPositive() {
        return subtrahendMaxY <= minuendMaxY && subtrahendMinY <= minuendMinY;
    }

    LinkedList<Double> getPolygonXs() {
        return polygonXs;
    }

    LinkedList<Double> getPolygonYs() {
        return polygonYs;
    }
}