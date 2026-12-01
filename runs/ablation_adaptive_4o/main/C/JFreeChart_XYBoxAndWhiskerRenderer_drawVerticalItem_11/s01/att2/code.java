public void drawVerticalItem(Graphics2D g2,
                             Rectangle2D dataArea,
                             PlotRenderingInfo info,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             CrosshairState crosshairState,
                             int pass) {

    EntityCollection entities = getEntityCollection(info);

    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;
    double xx = getDomainCoordinate(domainAxis, dataArea, plot, boxAndWhiskerData, series, item);
    RectangleEdge location = plot.getRangeAxisEdge();

    BoxPlotValues values = calculateBoxPlotValues(boxAndWhiskerData, rangeAxis, dataArea, location, series, item);
    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series);

    drawShadows(g2, xx, width, values, series, item);
    drawBox(g2, xx, width, values, series, item);
    drawMedian(g2, xx, width, values);
    drawAverage(g2, xx, width, values, dataArea);

    OutlierListCollection outlierListCollection = processOutliers(boxAndWhiskerData, rangeAxis, dataArea, location, series, item, xx, width);
    drawOutliers(g2, outlierListCollection, rangeAxis, dataArea, location, xx, width);
    drawFarOutIndicators(g2, outlierListCollection, rangeAxis, dataArea, xx, width);

    addEntityIfRequired(entities, dataArea, dataset, series, item, xx, values.yyAverage);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double getDomainCoordinate(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, BoxAndWhiskerXYDataset dataset, int series, int item) {
    Number x = dataset.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private BoxPlotValues calculateBoxPlotValues(BoxAndWhiskerXYDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, int series, int item) {
    return new BoxPlotValues(
        rangeAxis.valueToJava2D(dataset.getMaxRegularValue(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getMinRegularValue(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getMedianValue(series, item).doubleValue(), dataArea, location),
        dataset.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(dataset.getMeanValue(series, item).doubleValue(), dataArea, location) : 0.0,
        rangeAxis.valueToJava2D(dataset.getQ1Value(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getQ3Value(series, item).doubleValue(), dataArea, location)
    );
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset dataset, int series) {
    double exactBoxWidth = getBoxWidth();
    if (exactBoxWidth > 0.0) return exactBoxWidth;

    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaX * 0.1;
    int itemCount = dataset.getItemCount(series);
    exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;

    return Math.max(3, Math.min(exactBoxWidth, maxBoxWidth));
}

private void drawShadows(Graphics2D g2, double xx, double width, BoxPlotValues values, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    g2.draw(new Line2D.Double(xx, values.yyMax, xx, values.yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, values.yyMax, xx + width / 2, values.yyMax));
    g2.draw(new Line2D.Double(xx, values.yyMin, xx, values.yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, values.yyMin, xx + width / 2, values.yyMin));
}

private void drawBox(Graphics2D g2, double xx, double width, BoxPlotValues values, int series, int item) {
    Shape box = new Rectangle2D.Double(xx - width / 2, Math.min(values.yyQ1Median, values.yyQ3Median), width, Math.abs(values.yyQ1Median - values.yyQ3Median));
    if (getFillBox()) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedian(Graphics2D g2, double xx, double width, BoxPlotValues values) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, values.yyMedian, xx + width / 2, values.yyMedian));
}

private void drawAverage(Graphics2D g2, double xx, double width, BoxPlotValues values, Rectangle2D dataArea) {
    if (values.yyAverage > 0.0) {
        double aRadius = width / 4;
        if (values.yyAverage > dataArea.getMinY() - aRadius && values.yyAverage < dataArea.getMaxY() + aRadius) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, values.yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private OutlierListCollection processOutliers(BoxAndWhiskerXYDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, int series, int item, double xx, double width) {
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    List outliers = dataset.getOutliers(series, item);
    double oRadius = width / 3;

    for (Object outlierObj : outliers) {
        double outlier = ((Number) outlierObj).doubleValue();
        if (outlier > dataset.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < dataset.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outlierListCollection.add(new Outlier(xx, yyOutlier, oRadius));
        }
    }
    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    double oRadius = width / 3;
    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, oRadius, g2);
        } else {
            drawEllipse(point, oRadius, g2);
        }
    }
}

private void drawFarOutIndicators(Graphics2D g2, OutlierListCollection outlierListCollection, ValueAxis rangeAxis, Rectangle2D dataArea, double xx, double width) {
    double aRadius = width / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, RectangleEdge.RIGHT) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, RectangleEdge.RIGHT) - aRadius;

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void addEntityIfRequired(EntityCollection entities, Rectangle2D dataArea, XYDataset dataset, int series, int item, double xx, double yyAverage) {
    if (entities != null) {
        addEntity(entities, new Rectangle2D.Double(xx, yyAverage, 0, 0), dataset, series, item, xx, yyAverage);
    }
}

private static class BoxPlotValues {
    final double yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median;

    BoxPlotValues(double yyMax, double yyMin, double yyMedian, double yyAverage, double yyQ1Median, double yyQ3Median) {
        this.yyMax = yyMax;
        this.yyMin = yyMin;
        this.yyMedian = yyMedian;
        this.yyAverage = yyAverage;
        this.yyQ1Median = yyQ1Median;
        this.yyQ3Median = yyQ3Median;
    }
}