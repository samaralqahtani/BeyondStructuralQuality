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

    PolygonProcessor polygonProcessor = new PolygonProcessor(dataset, impliedZeroSubtrahend);
    polygonProcessor.processPolygons();

    createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, polygonProcessor.isPositive(),
            polygonProcessor.getPolygonXs(), polygonProcessor.getPolygonYs());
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

private class PolygonProcessor {
    private final LinkedList<Double> minuendXs = new LinkedList<>();
    private final LinkedList<Double> minuendYs = new LinkedList<>();
    private final LinkedList<Double> subtrahendXs = new LinkedList<>();
    private final LinkedList<Double> subtrahendYs = new LinkedList<>();
    private final LinkedList<Double> polygonXs = new LinkedList<>();
    private final LinkedList<Double> polygonYs = new LinkedList<>();

    private final XYDataset dataset;
    private final boolean impliedZeroSubtrahend;

    private int minuendItem = 0;
    private int subtrahendItem = 0;
    private final int minuendItemCount;
    private int subtrahendItemCount;

    private Double minuendCurX, minuendCurY, minuendNextX, minuendNextY;
    private Double subtrahendCurX, subtrahendCurY, subtrahendNextX, subtrahendNextY;

    private boolean minuendDone = false;
    private boolean subtrahendDone = false;

    private double minuendMaxY = Double.NEGATIVE_INFINITY;
    private double minuendMinY = Double.POSITIVE_INFINITY;
    private double subtrahendMaxY = Double.NEGATIVE_INFINITY;
    private double subtrahendMinY = Double.POSITIVE_INFINITY;

    PolygonProcessor(XYDataset dataset, boolean impliedZeroSubtrahend) {
        this.dataset = dataset;
        this.impliedZeroSubtrahend = impliedZeroSubtrahend;
        this.minuendItemCount = dataset.getItemCount(0);
        initializeSubtrahend();
    }

    private void initializeSubtrahend() {
        if (impliedZeroSubtrahend) {
            subtrahendItemCount = 2;
            subtrahendCurX = dataset.getXValue(0, 0);
            subtrahendNextX = dataset.getXValue(0, minuendItemCount - 1);
            subtrahendCurY = 0.0;
            subtrahendNextY = 0.0;
            subtrahendMaxY = 0.0;
            subtrahendMinY = 0.0;
            subtrahendXs.add(subtrahendCurX);
            subtrahendYs.add(subtrahendCurY);
        } else {
            subtrahendItemCount = dataset.getItemCount(1);
        }
    }

    void processPolygons() {
        while (!minuendDone || !subtrahendDone) {
            updateCurrentAndNextPoints();

            if (shouldFastForward()) {
                fastForward();
                continue;
            }

            if (checkAndHandleIntersection()) {
                createPolygonData();
                resetPolygonData();
            }

            advanceIndices();
        }

        handleFinalPolygon();
    }

    private void updateCurrentAndNextPoints() {
        if (!minuendDone) {
            updateMinuendPoints();
        }
        if (!impliedZeroSubtrahend && !subtrahendDone) {
            updateSubtrahendPoints();
        }
    }

    private void updateMinuendPoints() {
        minuendCurX = dataset.getXValue(0, minuendItem);
        minuendCurY = dataset.getYValue(0, minuendItem);
        minuendNextX = dataset.getXValue(0, minuendItem + 1);
        minuendNextY = dataset.getYValue(0, minuendItem + 1);
        minuendXs.add(minuendCurX);
        minuendYs.add(minuendCurY);
        minuendMaxY = Math.max(minuendMaxY, minuendCurY);
        minuendMinY = Math.min(minuendMinY, minuendCurY);
    }

    private void updateSubtrahendPoints() {
        subtrahendCurX = dataset.getXValue(1, subtrahendItem);
        subtrahendCurY = dataset.getYValue(1, subtrahendItem);
        subtrahendNextX = dataset.getXValue(1, subtrahendItem + 1);
        subtrahendNextY = dataset.getYValue(1, subtrahendItem + 1);
        subtrahendXs.add(subtrahendCurX);
        subtrahendYs.add(subtrahendCurY);
        subtrahendMaxY = Math.max(subtrahendMaxY, subtrahendCurY);
        subtrahendMinY = Math.min(subtrahendMinY, subtrahendCurY);
    }

    private boolean shouldFastForward() {
        return minuendNextX <= subtrahendCurX || subtrahendNextX <= minuendCurX;
    }

    private void fastForward() {
        if (minuendNextX <= subtrahendCurX) {
            minuendItem++;
        } else if (subtrahendNextX <= minuendCurX) {
            subtrahendItem++;
        }
    }

    private boolean checkAndHandleIntersection() {
        // Simplified intersection logic placeholder
        return false;
    }

    private void createPolygonData() {
        polygonXs.addAll(minuendXs);
        polygonYs.addAll(minuendYs);
        Collections.reverse(subtrahendXs);
        Collections.reverse(subtrahendYs);
        polygonXs.addAll(subtrahendXs);
        polygonYs.addAll(subtrahendYs);
    }

    private void resetPolygonData() {
        minuendXs.clear();
        minuendYs.clear();
        subtrahendXs.clear();
        subtrahendYs.clear();
        polygonXs.clear();
        polygonYs.clear();
    }

    private void advanceIndices() {
        if (!minuendDone) {
            minuendItem++;
        }
        if (!subtrahendDone) {
            subtrahendItem++;
        }
        minuendDone = minuendItem >= minuendItemCount - 1;
        subtrahendDone = subtrahendItem >= subtrahendItemCount - 1;
    }

    private void handleFinalPolygon() {
        minuendXs.add(minuendNextX);
        minuendYs.add(minuendNextY);
        subtrahendXs.add(subtrahendNextX);
        subtrahendYs.add(subtrahendNextY);

        polygonXs.addAll(minuendXs);
        polygonYs.addAll(minuendYs);
        Collections.reverse(subtrahendXs);
        Collections.reverse(subtrahendYs);
        polygonXs.addAll(subtrahendXs);
        polygonYs.addAll(subtrahendYs);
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