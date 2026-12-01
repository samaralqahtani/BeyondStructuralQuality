public void drawVerticalItem(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series,
                             int item, CrosshairState crosshairState, int pass) {

    EntityCollection entities = getEntityCollection(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    double xx = calculateDomainCoordinate(domainAxis, dataArea, plot, boxAndWhiskerData, series, item);
    RectangleEdge location = plot.getRangeAxisEdge();
    BoxPlotValues boxPlotValues = calculateBoxPlotValues(rangeAxis, dataArea, location, boxAndWhiskerData, series, item);

    double boxWidth = calculateBoxWidth(dataArea, boxAndWhiskerData, series);
    setupGraphics(g2, series, item);

    drawShadows(g2, xx, boxWidth, boxPlotValues);
    drawBox(g2, xx, boxWidth, boxPlotValues, series, item);
    drawMedian(g2, xx, boxWidth, boxPlotValues.median);
    drawAverage(g2, xx, boxWidth, boxPlotValues.average, dataArea);

    OutlierListCollection outlierListCollection = processOutliers(boxAndWhiskerData, rangeAxis, dataArea, location, series, item, boxWidth);
    drawOutliers(g2, outlierListCollection, rangeAxis, dataArea, xx, boxWidth);

    if (entities != null && boxPlotValues.box.intersects(dataArea)) {
        addEntity(entities, boxPlotValues.box, dataset, series, item, xx, boxPlotValues.average);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double calculateDomainCoordinate(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot,
                                         BoxAndWhiskerXYDataset dataset, int series, int item) {
    Number x = dataset.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private BoxPlotValues calculateBoxPlotValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location,
                                             BoxAndWhiskerXYDataset dataset, int series, int item) {
    double max = rangeAxis.valueToJava2D(dataset.getMaxRegularValue(series, item).doubleValue(), dataArea, location);
    double min = rangeAxis.valueToJava2D(dataset.getMinRegularValue(series, item).doubleValue(), dataArea, location);
    double median = rangeAxis.valueToJava2D(dataset.getMedianValue(series, item).doubleValue(), dataArea, location);
    double average = (dataset.getMeanValue(series, item) != null)
            ? rangeAxis.valueToJava2D(dataset.getMeanValue(series, item).doubleValue(), dataArea, location)
            : 0.0;
    double q1 = rangeAxis.valueToJava2D(dataset.getQ1Value(series, item).doubleValue(), dataArea, location);
    double q3 = rangeAxis.valueToJava2D(dataset.getQ3Value(series, item).doubleValue(), dataArea, location);
    return new BoxPlotValues(max, min, median, average, q1, q3);
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset dataset, int series) {
    double exactBoxWidth = getBoxWidth();
    double dataAreaWidth = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaWidth * 0.1;

    if (exactBoxWidth <= 0.0) {
        int itemCount = dataset.getItemCount(series);
        exactBoxWidth = dataAreaWidth / itemCount * 4.5 / 7;
        return Math.max(3, Math.min(exactBoxWidth, maxBoxWidth));
    }
    return exactBoxWidth;
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawShadows(Graphics2D g2, double xx, double boxWidth, BoxPlotValues values) {
    g2.draw(new Line2D.Double(xx, values.max, xx, values.q3));
    g2.draw(new Line2D.Double(xx - boxWidth / 2, values.max, xx + boxWidth / 2, values.max));
    g2.draw(new Line2D.Double(xx, values.min, xx, values.q1));
    g2.draw(new Line2D.Double(xx - boxWidth / 2, values.min, xx + boxWidth / 2, values.min));
}

private void drawBox(Graphics2D g2, double xx, double boxWidth, BoxPlotValues values, int series, int item) {
    double boxHeight = Math.abs(values.q3 - values.q1);
    Rectangle2D box = new Rectangle2D.Double(xx - boxWidth / 2, Math.min(values.q1, values.q3), boxWidth, boxHeight);
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
    values.box = box;
}

private void drawMedian(Graphics2D g2, double xx, double boxWidth, double median) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - boxWidth / 2, median, xx + boxWidth / 2, median));
}

private void drawAverage(Graphics2D g2, double xx, double boxWidth, double average, Rectangle2D dataArea) {
    if (average > 0) {
        double radius = boxWidth / 4;
        if (average > dataArea.getMinY() - radius && average < dataArea.getMaxY() + radius) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - radius, average - radius, radius * 2, radius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private OutlierListCollection processOutliers(BoxAndWhiskerXYDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge location, int series, int item, double boxWidth) {
    List outliers = dataset.getOutliers(series, item);
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    double oRadius = boxWidth / 3;

    for (Object obj : outliers) {
        double outlierValue = ((Number) obj).doubleValue();
        if (outlierValue > dataset.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlierValue < dataset.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else {
            double yyOutlier = rangeAxis.valueToJava2D(outlierValue, dataArea, location);
            outlierListCollection.add(new Outlier(xx, yyOutlier, oRadius));
        }
    }
    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, ValueAxis rangeAxis,
                          Rectangle2D dataArea, double xx, double boxWidth) {
    double aRadius = boxWidth / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, RectangleEdge.TOP) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, RectangleEdge.BOTTOM) - aRadius;

    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();
        if (list.isMultiple()) {
            drawMultipleEllipse(point, boxWidth, boxWidth / 3, g2);
        } else {
            drawEllipse(point, boxWidth / 3, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private static class BoxPlotValues {
    double max, min, median, average, q1, q3;
    Rectangle2D box;

    BoxPlotValues(double max, double min, double median, double average, double q1, double q3) {
        this.max = max;
        this.min = min;
        this.median = median;
        this.average = average;
        this.q1 = q1;
        this.q3 = q3;
    }
}