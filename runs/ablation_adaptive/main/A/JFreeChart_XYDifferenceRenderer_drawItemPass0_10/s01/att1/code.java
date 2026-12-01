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

    if (x_series != 0 || x_item != 0) {
        return;
    }

    boolean b_impliedZeroSubtrahend = (x_dataset.getSeriesCount() == 1);

    if (isEitherSeriesDegenerate(x_dataset, b_impliedZeroSubtrahend) || 
        (!b_impliedZeroSubtrahend && areSeriesDisjoint(x_dataset))) {
        return;
    }

    LinkedList<Double> l_minuendXs = new LinkedList<>();
    LinkedList<Double> l_minuendYs = new LinkedList<>();
    LinkedList<Double> l_subtrahendXs = new LinkedList<>();
    LinkedList<Double> l_subtrahendYs = new LinkedList<>();
    LinkedList<Double> l_polygonXs = new LinkedList<>();
    LinkedList<Double> l_polygonYs = new LinkedList<>();

    int l_minuendItem = 0;
    int l_minuendItemCount = x_dataset.getItemCount(0);
    int l_subtrahendItem = 0;
    int l_subtrahendItemCount = b_impliedZeroSubtrahend ? 2 : x_dataset.getItemCount(1);

    double l_minuendMaxY = Double.NEGATIVE_INFINITY;
    double l_minuendMinY = Double.POSITIVE_INFINITY;
    double l_subtrahendMaxY = Double.NEGATIVE_INFINITY;
    double l_subtrahendMinY = Double.POSITIVE_INFINITY;

    if (b_impliedZeroSubtrahend) {
        double l_subtrahendCurX = x_dataset.getXValue(0, 0);
        double l_subtrahendCurY = 0.0;
        l_subtrahendXs.add(l_subtrahendCurX);
        l_subtrahendYs.add(l_subtrahendCurY);
    }

    boolean b_minuendDone = false;
    boolean b_minuendAdvanced = true;
    boolean b_minuendAtIntersect = false;
    boolean b_minuendFastForward = false;
    boolean b_subtrahendDone = false;
    boolean b_subtrahendAdvanced = true;
    boolean b_subtrahendAtIntersect = false;
    boolean b_subtrahendFastForward = false;
    boolean b_colinear = false;

    boolean b_positive;

    double l_x1 = 0.0, l_y1 = 0.0;
    double l_x2 = 0.0, l_y2 = 0.0;
    double l_x3 = 0.0, l_y3 = 0.0;
    double l_x4 = 0.0, l_y4 = 0.0;

    boolean b_fastForwardDone = false;
    while (!b_fastForwardDone) {
        b_fastForwardDone = fastForward(x_dataset, b_impliedZeroSubtrahend, l_minuendItem, l_subtrahendItem, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs);
    }

    while (!b_minuendDone && !b_subtrahendDone) {
        if (!b_minuendDone && !b_minuendFastForward && b_minuendAdvanced) {
            updateMinuend(x_dataset, l_minuendItem, l_minuendXs, l_minuendYs);
        }

        if (!b_impliedZeroSubtrahend && !b_subtrahendDone && !b_subtrahendFastForward && b_subtrahendAdvanced) {
            updateSubtrahend(x_dataset, l_subtrahendItem, l_subtrahendXs, l_subtrahendYs);
        }

        b_minuendFastForward = false;
        b_subtrahendFastForward = false;

        Double l_intersectX = null;
        Double l_intersectY = null;
        boolean b_intersect = false;

        b_minuendAtIntersect = false;
        b_subtrahendAtIntersect = false;

        b_intersect = checkForIntersect(x_dataset, l_minuendItem, l_subtrahendItem, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs, l_polygonXs, l_polygonYs);

        if (b_intersect) {
            createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, l_minuendMaxY, l_minuendMinY, l_subtrahendMaxY, l_subtrahendMinY, l_polygonXs, l_polygonYs);
        }

        b_minuendDone = (l_minuendItem == (l_minuendItemCount - 1));
        b_subtrahendDone = (l_subtrahendItem == (l_subtrahendItemCount - 1));
    }

    checkFinalPolygon(x_dataset, l_minuendItem, l_subtrahendItem, l_minuendXs, l_minuendYs, l_subtrahendXs, l_subtrahendYs);

    createPolygon(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis, l_minuendMaxY, l_minuendMinY, l_subtrahendMaxY, l_subtrahendMinY, l_polygonXs, l_polygonYs);
}