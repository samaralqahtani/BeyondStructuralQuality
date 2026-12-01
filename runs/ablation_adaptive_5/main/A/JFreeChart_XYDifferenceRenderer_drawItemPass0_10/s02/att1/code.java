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
    if (isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend)) {
        return;
    }
    if (!impliedZeroSubtrahend && areSeriesDisjoint(dataset)) {
        return;
    }

    new DifferencePass(
            graphics,
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            dataset,
            impliedZeroSubtrahend
    ).draw();
}

private final class DifferencePass {

    private final Graphics2D graphics;
    private final Rectangle2D dataArea;
    private final XYPlot plot;
    private final ValueAxis domainAxis;
    private final ValueAxis rangeAxis;
    private final XYDataset dataset;
    private final boolean impliedZeroSubtrahend;

    private final CurveState minuend;
    private final CurveState subtrahend;

    private final LinkedList<Double> polygonXs = new LinkedList<Double>();
    private final LinkedList<Double> polygonYs = new LinkedList<Double>();

    private double x1;
    private double y1;
    private double x2;
    private double y2;
    private double x3;
    private double y3;
    private double x4;
    private double y4;

    private boolean collinear;

    private DifferencePass(Graphics2D graphics,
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

        this.minuend = new CurveState(dataset.getItemCount(0));
        this.subtrahend = impliedZeroSubtrahend
                ? createZeroSubtrahend()
                : new CurveState(dataset.getItemCount(1));
    }

    private CurveState createZeroSubtrahend() {
        CurveState zero = new CurveState(2);
        zero.currentX = dataset.getXValue(0, 0);
        zero.nextX = dataset.getXValue(0, dataset.getItemCount(0) - 1);
        zero.currentY = 0.0;
        zero.nextY = 0.0;
        zero.maxY = 0.0;
        zero.minY = 0.0;
        zero.xs.add(zero.currentX);
        zero.ys.add(zero.currentY);
        return zero;
    }

    private void draw() {
        fastForwardToOverlap();

        while (!minuend.done && !subtrahend.done) {
            loadCurrentSegments();
            resetIterationFlags();

            Intersection intersection = findIntersection();
            if (intersection.exists) {
                drawIntersectedPolygon(intersection);
            }

            advanceCurves();
        }

        clipFinalPolygon();
        addFinalPoints();
        drawCurrentPolygon();
    }

    private void fastForwardToOverlap() {
        while (true) {
            loadMinuendSegment();

            if (impliedZeroSubtrahend) {
                loadZeroSubtrahendSegment();
            } else {
                loadSubtrahendSegment();
            }

            if (x2 <= x3) {
                minuend.item++;
                minuend.fastForwarded = true;
                continue;
            }

            if (x4 <= x1) {
                subtrahend.item++;
                subtrahend.fastForwarded = true;
                continue;
            }

            clipInitialPolygon();
            initializeExtrema();
            return;
        }
    }

    private void loadMinuendSegment() {
        x1 = dataset.getXValue(0, minuend.item);
        y1 = dataset.getYValue(0, minuend.item);
        x2 = dataset.getXValue(0, minuend.item + 1);
        y2 = dataset.getYValue(0, minuend.item + 1);

        minuend.currentX = x1;
        minuend.currentY = y1;
        minuend.nextX = x2;
        minuend.nextY = y2;
    }

    private void loadSubtrahendSegment() {
        x3 = dataset.getXValue(1, subtrahend.item);
        y3 = dataset.getYValue(1, subtrahend.item);
        x4 = dataset.getXValue(1, subtrahend.item + 1);
        y4 = dataset.getYValue(1, subtrahend.item + 1);

        subtrahend.currentX = x3;
        subtrahend.currentY = y3;
        subtrahend.nextX = x4;
        subtrahend.nextY = y4;
    }

    private void loadZeroSubtrahendSegment() {
        x3 = subtrahend.currentX;
        y3 = subtrahend.currentY;
        x4 = subtrahend.nextX;
        y4 = subtrahend.nextY;
    }

    private void clipInitialPolygon() {
        if (x3 < x1 && x1 < x4) {
            subtrahend.currentX = minuend.currentX;
            subtrahend.currentY = interpolate(x1, x3, y3, x4, y4);
            subtrahend.addCurrentPoint();
        }

        if (x1 < x3 && x3 < x2) {
            minuend.currentX = subtrahend.currentX;
            minuend.currentY = interpolate(x3, x1, y1, x2, y2);
            minuend.addCurrentPoint();
        }
    }

    private void initializeExtrema() {
        minuend.maxY = minuend.currentY;
        minuend.minY = minuend.currentY;
        subtrahend.maxY = subtrahend.currentY;
        subtrahend.minY = subtrahend.currentY;
    }

    private void loadCurrentSegments() {
        if (!minuend.done && !minuend.fastForwarded && minuend.advanced) {
            loadMinuendSegment();
            addCurrentPointUnlessIntersecting(minuend);
            minuend.include(y1);
        }

        if (!impliedZeroSubtrahend
                && !subtrahend.done
                && !subtrahend.fastForwarded
                && subtrahend.advanced) {
            loadSubtrahendSegment();
            addCurrentPointUnlessIntersecting(subtrahend);
            subtrahend.include(y3);
        }
    }

    private void addCurrentPointUnlessIntersecting(CurveState curve) {
        if (!curve.atIntersection) {
            curve.addCurrentPoint();
        }
    }

    private void resetIterationFlags() {
        minuend.fastForwarded = false;
        subtrahend.fastForwarded = false;
        minuend.atIntersection = false;
        subtrahend.atIntersection = false;
    }

    private Intersection findIntersection() {
        if (x2 == x4 && y2 == y4) {
            if (x1 == x3 && y1 == y3) {
                collinear = true;
                return Intersection.none();
            }

            minuend.atIntersection = true;
            subtrahend.atIntersection = true;
            return Intersection.at(x2, y2);
        }

        double denominator = ((y4 - y3) * (x2 - x1))
                - ((x4 - x3) * (y2 - y1));
        double deltaY = y1 - y3;
        double deltaX = x1 - x3;
        double numeratorA = ((x4 - x3) * deltaY)
                - ((y4 - y3) * deltaX);
        double numeratorB = ((x2 - x1) * deltaY)
                - ((y2 - y1) * deltaX);

        if (numeratorA == 0.0 && numeratorB == 0.0 && denominator == 0.0) {
            collinear = true;
            return Intersection.none();
        }

        resetAfterCollinearSection();

        double slopeA = numeratorA / denominator;
        double slopeB = numeratorB / denominator;
        if (!isSegmentIntersection(slopeA, slopeB)) {
            return Intersection.none();
        }

        double intersectionX = x1 + slopeA * (x2 - x1);
        double intersectionY = y1 + slopeA * (y2 - y1);

        minuend.atIntersection = intersectionX == x2 && intersectionY == y2;
        subtrahend.atIntersection = intersectionX == x4 && intersectionY == y4;

        minuend.currentX = intersectionX;
        minuend.currentY = intersectionY;
        subtrahend.currentX = intersectionX;
        subtrahend.currentY = intersectionY;

        return Intersection.at(intersectionX, intersectionY);
    }

    private boolean isSegmentIntersection(double slopeA, double slopeB) {
        return slopeA > 0.0
                && slopeA <= 1.0
                && slopeB > 0.0
                && slopeB <= 1.0;
    }

    private void resetAfterCollinearSection() {
        if (!collinear) {
            return;
        }

        clearAllPoints();
        collinear = false;

        boolean useMinuend = x3 <= x1 && x1 <= x4;
        polygonXs.add(useMinuend ? minuend.currentX : subtrahend.currentX);
        polygonYs.add(useMinuend ? minuend.currentY : subtrahend.currentY);
    }

    private void drawIntersectedPolygon(Intersection intersection) {
        appendCurve(minuend);
        polygonXs.add(intersection.x);
        polygonYs.add(intersection.y);
        appendCurveReversed(subtrahend);

        drawPolygon();
        clearAllPoints();

        minuend.resetExtrema(intersection.y);
        subtrahend.resetExtrema(intersection.y);

        polygonXs.add(intersection.x);
        polygonYs.add(intersection.y);
    }

    private void advanceCurves() {
        minuend.advanced = x2 <= x4;
        if (minuend.advanced) {
            minuend.item++;
        }

        subtrahend.advanced = x4 <= x2;
        if (subtrahend.advanced) {
            subtrahend.item++;
        }

        minuend.done = minuend.item == minuend.itemCount - 1;
        subtrahend.done = subtrahend.item == subtrahend.itemCount - 1;
    }

    private void clipFinalPolygon() {
        if (minuend.done && x3 < x2 && x2 < x4) {
            subtrahend.nextX = minuend.nextX;
            subtrahend.nextY = interpolate(x2, x3, y3, x4, y4);
        }

        if (subtrahend.done && x1 < x4 && x4 < x2) {
            minuend.nextX = subtrahend.nextX;
            minuend.nextY = interpolate(x4, x1, y1, x2, y2);
        }
    }

    private void addFinalPoints() {
        minuend.include(minuend.nextY);
        subtrahend.include(subtrahend.nextY);

        minuend.addNextPoint();
        subtrahend.addNextPoint();
    }

    private void drawCurrentPolygon() {
        appendCurve(minuend);
        appendCurveReversed(subtrahend);
        drawPolygon();
    }

    private void appendCurve(CurveState curve) {
        polygonXs.addAll(curve.xs);
        polygonYs.addAll(curve.ys);
    }

    private void appendCurveReversed(CurveState curve) {
        Collections.reverse(curve.xs);
        Collections.reverse(curve.ys);
        appendCurve(curve);
    }

    private void drawPolygon() {
        boolean positive = subtrahend.maxY <= minuend.maxY
                && subtrahend.minY <= minuend.minY;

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
        minuend.clearPoints();
        subtrahend.clearPoints();
        polygonXs.clear();
        polygonYs.clear();
    }

    private double interpolate(double x,
                               double startX,
                               double startY,
                               double endX,
                               double endY) {
        double slope = (endY - startY) / (endX - startX);
        return slope * x + startY - slope * startX;
    }
}

private static final class CurveState {

    private final int itemCount;
    private final LinkedList<Double> xs = new LinkedList<Double>();
    private final LinkedList<Double> ys = new LinkedList<Double>();

    private int item;
    private Double currentX;
    private Double currentY;
    private Double nextX;
    private Double nextY;

    private double maxY = Double.NEGATIVE_INFINITY;
    private double minY = Double.POSITIVE_INFINITY;

    private boolean done;
    private boolean advanced = true;
    private boolean atIntersection;
    private boolean fastForwarded;

    private CurveState(int itemCount) {
        this.itemCount = itemCount;
    }

    private void addCurrentPoint() {
        xs.add(currentX);
        ys.add(currentY);
    }

    private void addNextPoint() {
        xs.add(nextX);
        ys.add(nextY);
    }

    private void include(double y) {
        maxY = Math.max(maxY, y);
        minY = Math.min(minY, y);
    }

    private void resetExtrema(double y) {
        maxY = y;
        minY = y;
    }

    private void clearPoints() {
        xs.clear();
        ys.clear();
    }
}

private static final class Intersection {

    private static final Intersection NONE =
            new Intersection(false, null, null);

    private final boolean exists;
    private final Double x;
    private final Double y;

    private Intersection(boolean exists, Double x, Double y) {
        this.exists = exists;
        this.x = x;
        this.y = y;
    }

    private static Intersection none() {
        return NONE;
    }

    private static Intersection at(double x, double y) {
        return new Intersection(true, x, y);
    }
}