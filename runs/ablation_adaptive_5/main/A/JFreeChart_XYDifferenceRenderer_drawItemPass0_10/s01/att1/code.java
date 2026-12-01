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

    if (series != 0 || item != 0) {
        return;
    }

    boolean impliedZeroSubtrahend = dataset.getSeriesCount() == 1;
    if (isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend)
            || (!impliedZeroSubtrahend && areSeriesDisjoint(dataset))) {
        return;
    }

    new DifferenceDrawingState(
            graphics,
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            dataset,
            impliedZeroSubtrahend
    ).draw();
}

private final class DifferenceDrawingState {

    private final Graphics2D graphics;
    private final Rectangle2D dataArea;
    private final XYPlot plot;
    private final ValueAxis domainAxis;
    private final ValueAxis rangeAxis;
    private final XYDataset dataset;
    private final boolean impliedZeroSubtrahend;

    private final LinkedList<Double> minuendXs = new LinkedList<Double>();
    private final LinkedList<Double> minuendYs = new LinkedList<Double>();
    private final LinkedList<Double> subtrahendXs = new LinkedList<Double>();
    private final LinkedList<Double> subtrahendYs = new LinkedList<Double>();
    private final LinkedList<Double> polygonXs = new LinkedList<Double>();
    private final LinkedList<Double> polygonYs = new LinkedList<Double>();

    private int minuendItem;
    private int subtrahendItem;
    private final int minuendItemCount;
    private final int subtrahendItemCount;

    private Double minuendCurrentX;
    private Double minuendCurrentY;
    private Double minuendNextX;
    private Double minuendNextY;
    private Double subtrahendCurrentX;
    private Double subtrahendCurrentY;
    private Double subtrahendNextX;
    private Double subtrahendNextY;

    private double minuendMaxY = Double.NEGATIVE_INFINITY;
    private double minuendMinY = Double.POSITIVE_INFINITY;
    private double subtrahendMaxY = Double.NEGATIVE_INFINITY;
    private double subtrahendMinY = Double.POSITIVE_INFINITY;

    private double x1;
    private double y1;
    private double x2;
    private double y2;
    private double x3;
    private double y3;
    private double x4;
    private double y4;

    private boolean minuendAdvanced = true;
    private boolean subtrahendAdvanced = true;
    private boolean minuendAtIntersection;
    private boolean subtrahendAtIntersection;
    private boolean minuendFastForward;
    private boolean subtrahendFastForward;
    private boolean collinear;

    private DifferenceDrawingState(Graphics2D graphics,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis domainAxis,
                                   ValueAxis rangeAxis,
                                   XYDataset dataset,
                                   boolean impliedZeroSubtrahend) {
        this.graphics = graphics;
        this.dataArea = dataArea;
        this.plot = plot;
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.dataset = dataset;
        this.impliedZeroSubtrahend = impliedZeroSubtrahend;
        this.minuendItemCount = dataset.getItemCount(0);
        this.subtrahendItemCount = impliedZeroSubtrahend
                ? 2
                : dataset.getItemCount(1);

        if (impliedZeroSubtrahend) {
            initializeZeroSubtrahend();
        }
    }

    private void draw() {
        fastForwardToOverlap();

        boolean minuendDone = false;
        boolean subtrahendDone = false;

        while (!minuendDone && !subtrahendDone) {
            loadAdvancedSegments(minuendDone, subtrahendDone);

            minuendFastForward = false;
            subtrahendFastForward = false;

            Intersection intersection = findIntersection();
            if (intersection.exists) {
                drawIntersectedPolygon(intersection);
            }

            advanceSegments();

            minuendDone = minuendItem == minuendItemCount - 1;
            subtrahendDone = subtrahendItem == subtrahendItemCount - 1;
        }

        clipFinalPolygon(minuendDone, subtrahendDone);
        drawFinalPolygon();
    }

    private void initializeZeroSubtrahend() {
        subtrahendCurrentX = Double.valueOf(dataset.getXValue(0, 0));
        subtrahendNextX = Double.valueOf(
                dataset.getXValue(0, minuendItemCount - 1));
        subtrahendCurrentY = Double.valueOf(0.0);
        subtrahendNextY = Double.valueOf(0.0);
        subtrahendMaxY = 0.0;
        subtrahendMinY = 0.0;

        subtrahendXs.add(subtrahendCurrentX);
        subtrahendYs.add(subtrahendCurrentY);
    }

    private void fastForwardToOverlap() {
        while (true) {
            loadMinuendSegment();
            loadSubtrahendSegment();

            if (x2 <= x3) {
                minuendItem++;
                minuendFastForward = true;
                continue;
            }

            if (x4 <= x1) {
                subtrahendItem++;
                subtrahendFastForward = true;
                continue;
            }

            clipInitialPolygon();
            initializeExtrema();
            return;
        }
    }

    private void loadAdvancedSegments(boolean minuendDone,
                                      boolean subtrahendDone) {
        if (!minuendDone && !minuendFastForward && minuendAdvanced) {
            loadCurrentMinuendPoint();
        }

        if (!impliedZeroSubtrahend
                && !subtrahendDone
                && !subtrahendFastForward
                && subtrahendAdvanced) {
            loadCurrentSubtrahendPoint();
        }
    }

    private void loadMinuendSegment() {
        x1 = dataset.getXValue(0, minuendItem);
        y1 = dataset.getYValue(0, minuendItem);
        x2 = dataset.getXValue(0, minuendItem + 1);
        y2 = dataset.getYValue(0, minuendItem + 1);

        minuendCurrentX = Double.valueOf(x1);
        minuendCurrentY = Double.valueOf(y1);
        minuendNextX = Double.valueOf(x2);
        minuendNextY = Double.valueOf(y2);
    }

    private void loadSubtrahendSegment() {
        if (impliedZeroSubtrahend) {
            x3 = subtrahendCurrentX.doubleValue();
            y3 = subtrahendCurrentY.doubleValue();
            x4 = subtrahendNextX.doubleValue();
            y4 = subtrahendNextY.doubleValue();
            return;
        }

        x3 = dataset.getXValue(1, subtrahendItem);
        y3 = dataset.getYValue(1, subtrahendItem);
        x4 = dataset.getXValue(1, subtrahendItem + 1);
        y4 = dataset.getYValue(1, subtrahendItem + 1);

        subtrahendCurrentX = Double.valueOf(x3);
        subtrahendCurrentY = Double.valueOf(y3);
        subtrahendNextX = Double.valueOf(x4);
        subtrahendNextY = Double.valueOf(y4);
    }

    private void loadCurrentMinuendPoint() {
        x1 = dataset.getXValue(0, minuendItem);
        y1 = dataset.getYValue(0, minuendItem);
        minuendCurrentX = Double.valueOf(x1);
        minuendCurrentY = Double.valueOf(y1);

        if (!minuendAtIntersection) {
            minuendXs.add(minuendCurrentX);
            minuendYs.add(minuendCurrentY);
        }

        minuendMaxY = Math.max(minuendMaxY, y1);
        minuendMinY = Math.min(minuendMinY, y1);

        x2 = dataset.getXValue(0, minuendItem + 1);
        y2 = dataset.getYValue(0, minuendItem + 1);
        minuendNextX = Double.valueOf(x2);
        minuendNextY = Double.valueOf(y2);
    }

    private void loadCurrentSubtrahendPoint() {
        x3 = dataset.getXValue(1, subtrahendItem);
        y3 = dataset.getYValue(1, subtrahendItem);
        subtrahendCurrentX = Double.valueOf(x3);
        subtrahendCurrentY = Double.valueOf(y3);

        if (!subtrahendAtIntersection) {
            subtrahendXs.add(subtrahendCurrentX);
            subtrahendYs.add(subtrahendCurrentY);
        }

        subtrahendMaxY = Math.max(subtrahendMaxY, y3);
        subtrahendMinY = Math.min(subtrahendMinY, y3);

        x4 = dataset.getXValue(1, subtrahendItem + 1);
        y4 = dataset.getYValue(1, subtrahendItem + 1);
        subtrahendNextX = Double.valueOf(x4);
        subtrahendNextY = Double.valueOf(y4);
    }

    private void clipInitialPolygon() {
        if (x3 < x1 && x1 < x4) {
            subtrahendCurrentX = minuendCurrentX;
            subtrahendCurrentY = Double.valueOf(
                    interpolateY(x1, x3, y3, x4, y4));
            subtrahendXs.add(subtrahendCurrentX);
            subtrahendYs.add(subtrahendCurrentY);
        }

        if (x1 < x3 && x3 < x2) {
            minuendCurrentX = subtrahendCurrentX;
            minuendCurrentY = Double.valueOf(
                    interpolateY(x3, x1, y1, x2, y2));
            minuendXs.add(minuendCurrentX);
            minuendYs.add(minuendCurrentY);
        }
    }

    private void initializeExtrema() {
        minuendMaxY = minuendCurrentY.doubleValue();
        minuendMinY = minuendCurrentY.doubleValue();
        subtrahendMaxY = subtrahendCurrentY.doubleValue();
        subtrahendMinY = subtrahendCurrentY.doubleValue();
    }

    private Intersection findIntersection() {
        minuendAtIntersection = false;
        subtrahendAtIntersection = false;

        if (x2 == x4 && y2 == y4) {
            return handleSharedEndpoint();
        }

        double denominator = ((y4 - y3) * (x2 - x1))
                - ((x4 - x3) * (y2 - y1));
        double deltaY = y1 - y3;
        double deltaX = x1 - x3;
        double numeratorA = ((x4 - x3) * deltaY)
                - ((y4 - y3) * deltaX);
        double numeratorB = ((x2 - x1) * deltaY)
                - ((y2 - y1) * deltaX);

        if (numeratorA == 0.0 && numeratorB == 0.0
                && denominator == 0.0) {
            collinear = true;
            return Intersection.NONE;
        }

        resetAfterCollinearSection();

        double slopeA = numeratorA / denominator;
        double slopeB = numeratorB / denominator;
        if (!isWithinSegment(slopeA) || !isWithinSegment(slopeB)) {
            return Intersection.NONE;
        }

        double intersectionX = x1 + slopeA * (x2 - x1);
        double intersectionY = y1 + slopeA * (y2 - y1);

        minuendAtIntersection = intersectionX == x2 && intersectionY == y2;
        subtrahendAtIntersection = intersectionX == x4 && intersectionY == y4;

        minuendCurrentX = Double.valueOf(intersectionX);
        minuendCurrentY = Double.valueOf(intersectionY);
        subtrahendCurrentX = minuendCurrentX;
        subtrahendCurrentY = minuendCurrentY;

        return new Intersection(minuendCurrentX, minuendCurrentY);
    }

    private Intersection handleSharedEndpoint() {
        if (x1 == x3 && y1 == y3) {
            collinear = true;
            return Intersection.NONE;
        }

        minuendAtIntersection = true;
        subtrahendAtIntersection = true;
        return new Intersection(Double.valueOf(x2), Double.valueOf(y2));
    }

    private void resetAfterCollinearSection() {
        if (!collinear) {
            return;
        }

        clearAllPoints();
        collinear = false;

        boolean useMinuend = x3 <= x1 && x1 <= x4;
        polygonXs.add(useMinuend ? minuendCurrentX : subtrahendCurrentX);
        polygonYs.add(useMinuend ? minuendCurrentY : subtrahendCurrentY);
    }

    private boolean isWithinSegment(double slope) {
        return slope > 0.0 && slope <= 1.0;
    }

    private void drawIntersectedPolygon(Intersection intersection) {
        appendCurrentPolygon(intersection.x, intersection.y);
        createCurrentPolygon();

        clearAllPoints();

        double intersectionY = intersection.y.doubleValue();
        minuendMaxY = intersectionY;
        minuendMinY = intersectionY;
        subtrahendMaxY = intersectionY;
        subtrahendMinY = intersectionY;

        polygonXs.add(intersection.x);
        polygonYs.add(intersection.y);
    }

    private void appendCurrentPolygon(Double intersectionX,
                                      Double intersectionY) {
        polygonXs.addAll(minuendXs);
        polygonYs.addAll(minuendYs);
        polygonXs.add(intersectionX);
        polygonYs.add(intersectionY);

        Collections.reverse(subtrahendXs);
        Collections.reverse(subtrahendYs);
        polygonXs.addAll(subtrahendXs);
        polygonYs.addAll(subtrahendYs);
    }

    private void advanceSegments() {
        minuendAdvanced = x2 <= x4;
        subtrahendAdvanced = x4 <= x2;

        if (minuendAdvanced) {
            minuendItem++;
        }
        if (subtrahendAdvanced) {
            subtrahendItem++;
        }
    }

    private void clipFinalPolygon(boolean minuendDone,
                                  boolean subtrahendDone) {
        if (minuendDone && x3 < x2 && x2 < x4) {
            subtrahendNextX = minuendNextX;
            subtrahendNextY = Double.valueOf(
                    interpolateY(x2, x3, y3, x4, y4));
        }

        if (subtrahendDone && x1 < x4 && x4 < x2) {
            minuendNextX = subtrahendNextX;
            minuendNextY = Double.valueOf(
                    interpolateY(x4, x1, y1, x2, y2));
        }
    }

    private void drawFinalPolygon() {
        updateExtremaWithFinalPoints();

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

        createCurrentPolygon();
    }

    private void updateExtremaWithFinalPoints() {
        double finalMinuendY = minuendNextY.doubleValue();
        double finalSubtrahendY = subtrahendNextY.doubleValue();

        minuendMaxY = Math.max(minuendMaxY, finalMinuendY);
        minuendMinY = Math.min(minuendMinY, finalMinuendY);
        subtrahendMaxY = Math.max(subtrahendMaxY, finalSubtrahendY);
        subtrahendMinY = Math.min(subtrahendMinY, finalSubtrahendY);
    }

    private void createCurrentPolygon() {
        boolean positive = subtrahendMaxY <= minuendMaxY
                && subtrahendMinY <= minuendMinY;

        createPolygon(
                graphics,
                dataArea,
                plot,
                domainAxis,
                rangeAxis,
                positive,
                polygonXs,
                polygonYs
        );
    }

    private void clearAllPoints() {
        minuendXs.clear();
        minuendYs.clear();
        subtrahendXs.clear();
        subtrahendYs.clear();
        polygonXs.clear();
        polygonYs.clear();
    }

    private double interpolateY(double x,
                                double startX,
                                double startY,
                                double endX,
                                double endY) {
        double slope = (endY - startY) / (endX - startX);
        return slope * x + startY - slope * startX;
    }
}

private static final class Intersection {

    private static final Intersection NONE = new Intersection(null, null);

    private final Double x;
    private final Double y;
    private final boolean exists;

    private Intersection(Double x, Double y) {
        this.x = x;
        this.y = y;
        this.exists = x != null && y != null;
    }
}