protected void drawItemPass0(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    if (!isFirstSeriesAndItem(series, item)) {
        return;
    }

    boolean impliedZeroSubtrahend = isImpliedZeroSubtrahend(dataset);

    if (isDegenerateOrDisjoint(dataset, impliedZeroSubtrahend)) {
        return;
    }

    LinkedList minuendXs = new LinkedList();
    LinkedList minuendYs = new LinkedList();
    LinkedList subtrahendXs = new LinkedList();
    LinkedList subtrahendYs = new LinkedList();
    LinkedList polygonXs = new LinkedList();
    LinkedList polygonYs = new LinkedList();

    initializeSubtrahend(dataset, impliedZeroSubtrahend, subtrahendXs, subtrahendYs);

    processLeadingTails(dataset, minuendXs, minuendYs, subtrahendXs, subtrahendYs, impliedZeroSubtrahend);

    processPolygons(graphics, dataArea, plot, domainAxis, rangeAxis, dataset, minuendXs, minuendYs,
                    subtrahendXs, subtrahendYs, polygonXs, polygonYs, impliedZeroSubtrahend);
}

private boolean isFirstSeriesAndItem(int series, int item) {
    return series == 0 && item == 0;
}

private boolean isImpliedZeroSubtrahend(XYDataset dataset) {
    return dataset.getSeriesCount() == 1;
}

private boolean isDegenerateOrDisjoint(XYDataset dataset, boolean impliedZeroSubtrahend) {
    return isEitherSeriesDegenerate(dataset, impliedZeroSubtrahend) || 
           (!impliedZeroSubtrahend && areSeriesDisjoint(dataset));
}

private void initializeSubtrahend(XYDataset dataset, boolean impliedZeroSubtrahend,
                                  LinkedList subtrahendXs, LinkedList subtrahendYs) {
    if (impliedZeroSubtrahend) {
        double xStart = dataset.getXValue(0, 0);
        double xEnd = dataset.getXValue(0, dataset.getItemCount(0) - 1);
        subtrahendXs.add(new Double(xStart));
        subtrahendYs.add(new Double(0.0));
        subtrahendXs.add(new Double(xEnd));
        subtrahendYs.add(new Double(0.0));
    }
}

private void processLeadingTails(XYDataset dataset, LinkedList minuendXs, LinkedList minuendYs,
                                 LinkedList subtrahendXs, LinkedList subtrahendYs, boolean impliedZeroSubtrahend) {
    int minuendItem = 0;
    int subtrahendItem = 0;

    while (true) {
        double x1 = dataset.getXValue(0, minuendItem);
        double x2 = dataset.getXValue(0, minuendItem + 1);

        if (impliedZeroSubtrahend) {
            double x3 = ((Double) subtrahendXs.get(0)).doubleValue();
            double x4 = ((Double) subtrahendXs.get(1)).doubleValue();

            if (x2 <= x3) {
                minuendItem++;
                continue;
            }

            if (x4 <= x1) {
                subtrahendItem++;
                continue;
            }

            break;
        } else {
            double x3 = dataset.getXValue(1, subtrahendItem);
            double x4 = dataset.getXValue(1, subtrahendItem + 1);

            if (x2 <= x3) {
                minuendItem++;
                continue;
            }

            if (x4 <= x1) {
                subtrahendItem++;
                continue;
            }

            break;
        }
    }
}

private void processPolygons(Graphics2D graphics, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, XYDataset dataset, LinkedList minuendXs, LinkedList minuendYs,
                             LinkedList subtrahendXs, LinkedList subtrahendYs, LinkedList polygonXs,
                             LinkedList polygonYs, boolean impliedZeroSubtrahend) {

    int minuendItem = 0;
    int subtrahendItem = 0;
    int minuendItemCount = dataset.getItemCount(0);
    int subtrahendItemCount = impliedZeroSubtrahend ? 2 : dataset.getItemCount(1);

    while (minuendItem < minuendItemCount - 1 && subtrahendItem < subtrahendItemCount - 1) {
        double x1 = dataset.getXValue(0, minuendItem);
        double y1 = dataset.getYValue(0, minuendItem);
        double x2 = dataset.getXValue(0, minuendItem + 1);
        double y2 = dataset.getYValue(0, minuendItem + 1);

        double x3, y3, x4, y4;

        if (impliedZeroSubtrahend) {
            x3 = ((Double) subtrahendXs.get(0)).doubleValue();
            y3 = ((Double) subtrahendYs.get(0)).doubleValue();
            x4 = ((Double) subtrahendXs.get(1)).doubleValue();
            y4 = ((Double) subtrahendYs.get(1)).doubleValue();
        } else {
            x3 = dataset.getXValue(1, subtrahendItem);
            y3 = dataset.getYValue(1, subtrahendItem);
            x4 = dataset.getXValue(1, subtrahendItem + 1);
            y4 = dataset.getYValue(1, subtrahendItem + 1);
        }

        boolean intersect = checkForIntersection(x1, y1, x2, y2, x3, y3, x4, y4, polygonXs, polygonYs);

        if (intersect) {
            createPolygon(graphics, dataArea, plot, domainAxis, rangeAxis, isPositive(minuendYs, subtrahendYs),
                          polygonXs, polygonYs);
            polygonXs.clear();
            polygonYs.clear();
        }

        if (x2 <= x4) {
            minuendItem++;
        }

        if (x4 <= x2) {
            subtrahendItem++;
        }
    }
}

private boolean checkForIntersection(double x1, double y1, double x2, double y2,
                                      double x3, double y3, double x4, double y4,
                                      LinkedList polygonXs, LinkedList polygonYs) {
    double denominator = ((y4 - y3) * (x2 - x1)) - ((x4 - x3) * (y2 - y1));
    if (denominator == 0) {
        return false;
    }

    double numeratorA = ((x4 - x3) * (y1 - y3)) - ((y4 - y3) * (x1 - x3));
    double numeratorB = ((x2 - x1) * (y1 - y3)) - ((y2 - y1) * (x1 - x3));

    double ua = numeratorA / denominator;
    double ub = numeratorB / denominator;

    if (ua >= 0 && ua <= 1 && ub >= 0 && ub <= 1) {
        double intersectX = x1 + ua * (x2 - x1);
        double intersectY = y1 + ua * (y2 - y1);
        polygonXs.add(new Double(intersectX));
        polygonYs.add(new Double(intersectY));
        return true;
    }

    return false;
}

private boolean isPositive(LinkedList minuendYs, LinkedList subtrahendYs) {
    double minuendMaxY = getMaxValue(minuendYs);
    double subtrahendMaxY = getMaxValue(subtrahendYs);
    return subtrahendMaxY <= minuendMaxY;
}

private double getMaxValue(LinkedList values) {
    double max = Double.NEGATIVE_INFINITY;
    for (int i = 0; i < values.size(); i++) {
        max = Math.max(max, ((Double) values.get(i)).doubleValue());
    }
    return max;
}