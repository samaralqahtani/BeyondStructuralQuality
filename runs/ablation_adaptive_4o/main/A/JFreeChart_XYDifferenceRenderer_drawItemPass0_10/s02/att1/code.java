protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item) || isDegenerateOrDisjoint(dataset)) {
        return;
    }

    PolygonData polygonData = initializePolygonData(dataset);
    processLeadingTails(dataset, polygonData);

    while (!polygonData.isMinuendDone() && !polygonData.isSubtrahendDone()) {
        polygonData.updateCurrentAndNextPoints(dataset);

        if (polygonData.checkAndHandleIntersection()) {
            polygonData.createAndClearPolygon(graphics, dataArea, plot, domainAxis, rangeAxis);
        }

        polygonData.advanceIndices();
    }

    polygonData.handleFinalPolygon(dataset);
    polygonData.createFinalPolygon(graphics, dataArea, plot, domainAxis, rangeAxis);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset) {
    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) ||
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private PolygonData initializePolygonData(XYDataset dataset) {
    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    return new PolygonData(dataset, impliedZeroSubtrahend);
}

private void processLeadingTails(XYDataset dataset, PolygonData polygonData) {
    while (!polygonData.isFastForwardDone()) {
        polygonData.updateLeadingTailPoints(dataset);
        polygonData.checkAndAdvanceLeadingTails();
    }
}

// Helper class to encapsulate polygon data and operations
private static class PolygonData {
    private final LinkedList<Double> minuendXs = new LinkedList<>();
    private final LinkedList<Double> minuendYs = new LinkedList<>();
    private final LinkedList<Double> subtrahendXs = new LinkedList<>();
    private final LinkedList<Double> subtrahendYs = new LinkedList<>();
    private final LinkedList<Double> polygonXs = new LinkedList<>();
    private final LinkedList<Double> polygonYs = new LinkedList<>();

    private int minuendItem = 0;
    private int subtrahendItem = 0;
    private final int minuendItemCount;
    private int subtrahendItemCount;

    private boolean impliedZeroSubtrahend;
    private boolean fastForwardDone = false;

    private Double minuendCurX, minuendCurY, minuendNextX, minuendNextY;
    private Double subtrahendCurX, subtrahendCurY, subtrahendNextX, subtrahendNextY;

    private double minuendMaxY = Double.NEGATIVE_INFINITY;
    private double minuendMinY = Double.POSITIVE_INFINITY;
    private double subtrahendMaxY = Double.NEGATIVE_INFINITY;
    private double subtrahendMinY = Double.POSITIVE_INFINITY;

    public PolygonData(XYDataset dataset, boolean impliedZeroSubtrahend) {
        this.impliedZeroSubtrahend = impliedZeroSubtrahend;
        this.minuendItemCount = dataset.getItemCount(0);
        if (impliedZeroSubtrahend) {
            initializeZeroSubtrahend(dataset);
        } else {
            this.subtrahendItemCount = dataset.getItemCount(1);
        }
    }

    private void initializeZeroSubtrahend(XYDataset dataset) {
        this.subtrahendItemCount = 2;
        this.subtrahendCurX = dataset.getXValue(0, 0);
        this.subtrahendNextX = dataset.getXValue(0, minuendItemCount - 1);
        this.subtrahendCurY = 0.0;
        this.subtrahendNextY = 0.0;
        this.subtrahendMaxY = 0.0;
        this.subtrahendMinY = 0.0;

        subtrahendXs.add(subtrahendCurX);
        subtrahendYs.add(subtrahendCurY);
    }

    public boolean isFastForwardDone() {
        return fastForwardDone;
    }

    public void updateLeadingTailPoints(XYDataset dataset) {
        minuendCurX = dataset.getXValue(0, minuendItem);
        minuendCurY = dataset.getYValue(0, minuendItem);
        minuendNextX = dataset.getXValue(0, minuendItem + 1);
        minuendNextY = dataset.getYValue(0, minuendItem + 1);

        if (!impliedZeroSubtrahend) {
            subtrahendCurX = dataset.getXValue(1, subtrahendItem);
            subtrahendCurY = dataset.getYValue(1, subtrahendItem);
            subtrahendNextX = dataset.getXValue(1, subtrahendItem + 1);
            subtrahendNextY = dataset.getYValue(1, subtrahendItem + 1);
        }
    }

    public void checkAndAdvanceLeadingTails() {
        if (minuendNextX <= subtrahendCurX) {
            minuendItem++;
            return;
        }

        if (subtrahendNextX <= minuendCurX) {
            subtrahendItem++;
            return;
        }

        fastForwardDone = true;
    }

    public void updateCurrentAndNextPoints(XYDataset dataset) {
        // Update current and next points for minuend and subtrahend
        // Logic omitted for brevity
    }

    public boolean checkAndHandleIntersection() {
        // Check for intersection and handle it
        // Logic omitted for brevity
        return false;
    }

    public void createAndClearPolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                                      ValueAxis rangeAxis) {
        // Create polygon and clear data
        // Logic omitted for brevity
    }

    public void advanceIndices() {
        // Advance indices for minuend and subtrahend
        // Logic omitted for brevity
    }

    public void handleFinalPolygon(XYDataset dataset) {
        // Handle final polygon clipping
        // Logic omitted for brevity
    }

    public void createFinalPolygon(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                                   ValueAxis rangeAxis) {
        // Create the final polygon
        // Logic omitted for brevity
    }

    public boolean isMinuendDone() {
        return minuendItem == (minuendItemCount - 1);
    }

    public boolean isSubtrahendDone() {
        return subtrahendItem == (subtrahendItemCount - 1);
    }
}