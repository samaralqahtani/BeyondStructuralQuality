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

    // Extract data values
    double xx = getDomainValue(boxAndWhiskerData, domainAxis, dataArea, plot, series, item);
    RectangleEdge location = plot.getRangeAxisEdge();
    double[] rangeValues = getRangeValues(boxAndWhiskerData, rangeAxis, dataArea, location, series, item);

    // Calculate box width
    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series);

    // Draw box and whisker elements
    drawWhiskers(g2, xx, width, rangeValues);
    drawBox(g2, xx, width, rangeValues, series, item);
    drawMedian(g2, xx, width, rangeValues);
    drawAverage(g2, xx, width, rangeValues, dataArea);

    // Process and draw outliers
    OutlierListCollection outlierListCollection = processOutliers(boxAndWhiskerData, rangeAxis, dataArea, location, series, item, xx, width);
    drawOutliers(g2, outlierListCollection, rangeAxis, dataArea, location, xx, width);

    // Add entity for the item
    addEntityIfRequired(entities, boxAndWhiskerData, series, item, xx, rangeValues[4], dataArea);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double getDomainValue(BoxAndWhiskerXYDataset dataset, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, int series, int item) {
    Number x = dataset.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double[] getRangeValues(BoxAndWhiskerXYDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, int series, int item) {
    return new double[]{
        rangeAxis.valueToJava2D(dataset.getMaxRegularValue(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getMinRegularValue(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getMedianValue(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getQ1Value(series, item).doubleValue(), dataArea, location),
        rangeAxis.valueToJava2D(dataset.getQ3Value(series, item).doubleValue(), dataArea, location),
        dataset.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(dataset.getMeanValue(series, item).doubleValue(), dataArea, location) : 0.0
    };
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset dataset, int series) {
    double exactBoxWidth = getBoxWidth();
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaX * 0.1;

    if (exactBoxWidth <= 0.0) {
        int itemCount = dataset.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        return Math.max(3, Math.min(exactBoxWidth, maxBoxWidth));
    }
    return exactBoxWidth;
}

private void drawWhiskers(Graphics2D g2, double xx, double width, double[] rangeValues) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
    g2.draw(new Line2D.Double(xx, rangeValues[0], xx, rangeValues[4]));
    g2.draw(new Line2D.Double(xx - width / 2, rangeValues[0], xx + width / 2, rangeValues[0]));
    g2.draw(new Line2D.Double(xx, rangeValues[1], xx, rangeValues[3]));
    g2.draw(new Line2D.Double(xx - width / 2, rangeValues[1], xx + width / 2, rangeValues[1]));
}

private void drawBox(Graphics2D g2, double xx, double width, double[] rangeValues, int series, int item) {
    Shape box = new Rectangle2D.Double(xx - width / 2, Math.min(rangeValues[3], rangeValues[4]), width, Math.abs(rangeValues[4] - rangeValues[3]));
    if (getFillBox()) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedian(Graphics2D g2, double xx, double width, double[] rangeValues) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, rangeValues[2], xx + width / 2, rangeValues[2]));
}

private void drawAverage(Graphics2D g2, double xx, double width, double[] rangeValues, Rectangle2D dataArea) {
    if (rangeValues[5] > 0) {
        double aRadius = width / 4;
        if (rangeValues[5] > (dataArea.getMinY() - aRadius) && rangeValues[5] < (dataArea.getMaxY() + aRadius)) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, rangeValues[5] - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private OutlierListCollection processOutliers(BoxAndWhiskerXYDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, int series, int item, double xx, double width) {
    List yOutliers = dataset.getOutliers(series, item);
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    double oRadius = width / 3;

    for (Object obj : yOutliers) {
        double outlier = ((Number) obj).doubleValue();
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
    double aRadius = width / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();
        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, width / 3, g2);
        } else {
            drawEllipse(point, width / 3, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void addEntityIfRequired(EntityCollection entities, BoxAndWhiskerXYDataset dataset, int series, int item, double xx, double yyAverage, Rectangle2D dataArea) {
    if (entities != null) {
        Shape box = new Rectangle2D.Double(xx - getBoxWidth() / 2, yyAverage, getBoxWidth(), 0);
        if (box.intersects(dataArea)) {
            addEntity(entities, box, dataset, series, item, xx, yyAverage);
        }
    }
}