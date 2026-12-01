public void drawVerticalItem(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState, int pass) {

    EntityCollection entities = getEntityCollection(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    // Extract data values
    DataValues dataValues = extractDataValues(boxAndWhiskerData, series, item);

    // Calculate positions
    PositionValues positions = calculatePositions(dataValues, domainAxis, rangeAxis, dataArea, plot);

    // Determine box width
    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series);

    // Draw box and whiskers
    drawBoxAndWhiskers(g2, positions, width, series, item);

    // Draw median and average
    drawMedian(g2, positions, width);
    drawAverage(g2, positions, width, dataArea);

    // Handle outliers
    OutlierListCollection outlierListCollection = processOutliers(boxAndWhiskerData, dataValues, positions, dataArea, rangeAxis, width);

    // Draw outliers and farouts
    drawOutliersAndFarouts(g2, outlierListCollection, positions, rangeAxis, dataArea, width);

    // Add entity for the item
    addEntityIfRequired(entities, dataArea, positions, dataset, series, item);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private DataValues extractDataValues(BoxAndWhiskerXYDataset dataset, int series, int item) {
    return new DataValues(
            dataset.getX(series, item),
            dataset.getMaxRegularValue(series, item),
            dataset.getMinRegularValue(series, item),
            dataset.getMedianValue(series, item),
            dataset.getMeanValue(series, item),
            dataset.getQ1Value(series, item),
            dataset.getQ3Value(series, item),
            dataset.getOutliers(series, item)
    );
}

private PositionValues calculatePositions(DataValues dataValues, ValueAxis domainAxis, ValueAxis rangeAxis,
                                          Rectangle2D dataArea, XYPlot plot) {
    double xx = domainAxis.valueToJava2D(dataValues.x.doubleValue(), dataArea, plot.getDomainAxisEdge());
    RectangleEdge location = plot.getRangeAxisEdge();
    return new PositionValues(
            xx,
            rangeAxis.valueToJava2D(dataValues.yMax.doubleValue(), dataArea, location),
            rangeAxis.valueToJava2D(dataValues.yMin.doubleValue(), dataArea, location),
            rangeAxis.valueToJava2D(dataValues.yMedian.doubleValue(), dataArea, location),
            dataValues.yAverage != null ? rangeAxis.valueToJava2D(dataValues.yAverage.doubleValue(), dataArea, location) : 0.0,
            rangeAxis.valueToJava2D(dataValues.yQ1Median.doubleValue(), dataArea, location),
            rangeAxis.valueToJava2D(dataValues.yQ3Median.doubleValue(), dataArea, location)
    );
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

private void drawBoxAndWhiskers(Graphics2D g2, PositionValues positions, double width, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    // Draw whiskers
    g2.draw(new Line2D.Double(positions.xx, positions.yyMax, positions.xx, positions.yyQ3Median));
    g2.draw(new Line2D.Double(positions.xx, positions.yyMin, positions.xx, positions.yyQ1Median));

    // Draw box
    Shape box = new Rectangle2D.Double(positions.xx - width / 2, Math.min(positions.yyQ1Median, positions.yyQ3Median),
            width, Math.abs(positions.yyQ1Median - positions.yyQ3Median));
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedian(Graphics2D g2, PositionValues positions, double width) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(positions.xx - width / 2, positions.yyMedian, positions.xx + width / 2, positions.yyMedian));
}

private void drawAverage(Graphics2D g2, PositionValues positions, double width, Rectangle2D dataArea) {
    if (positions.yyAverage > 0) {
        double aRadius = width / 4;
        if (positions.yyAverage > (dataArea.getMinY() - aRadius) && positions.yyAverage < (dataArea.getMaxY() + aRadius)) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(positions.xx - aRadius, positions.yyAverage - aRadius,
                    aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private OutlierListCollection processOutliers(BoxAndWhiskerXYDataset dataset, DataValues dataValues,
                                              PositionValues positions, Rectangle2D dataArea, ValueAxis rangeAxis, double width) {
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    double oRadius = width / 3;

    for (Object outlierObj : dataValues.yOutliers) {
        double outlier = ((Number) outlierObj).doubleValue();
        if (outlier > dataset.getMaxOutlier(dataValues.series, dataValues.item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < dataset.getMinOutlier(dataValues.series, dataValues.item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > dataset.getMaxRegularValue(dataValues.series, dataValues.item).doubleValue() ||
                outlier < dataset.getMinRegularValue(dataValues.series, dataValues.item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, plot.getRangeAxisEdge());
            outlierListCollection.add(new Outlier(positions.xx, yyOutlier, oRadius));
        }
    }
    return outlierListCollection;
}

private void drawOutliersAndFarouts(Graphics2D g2, OutlierListCollection outlierListCollection, PositionValues positions,
                                    ValueAxis rangeAxis, Rectangle2D dataArea, double width) {
    double aRadius = width / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, plot.getRangeAxisEdge()) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, plot.getRangeAxisEdge()) - aRadius;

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
        drawHighFarOut(aRadius, g2, positions.xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, positions.xx, minAxisValue);
    }
}

private void addEntityIfRequired(EntityCollection entities, Rectangle2D dataArea, PositionValues positions,
                                 XYDataset dataset, int series, int item) {
    if (entities != null && dataArea.contains(positions.xx, positions.yyMedian)) {
        addEntity(entities, new Rectangle2D.Double(positions.xx, positions.yyMedian, 0, 0), dataset, series, item,
                positions.xx, positions.yyAverage);
    }
}

// Helper classes for better organization
private static class DataValues {
    final Number x, yMax, yMin, yMedian, yAverage, yQ1Median, yQ3Median;
    final List<?> yOutliers;

    DataValues(Number x, Number yMax, Number yMin, Number yMedian, Number yAverage, Number yQ1Median, Number yQ3Median, List<?> yOutliers) {
        this.x = x;
        this.yMax = yMax;
        this.yMin = yMin;
        this.yMedian = yMedian;
        this.yAverage = yAverage;
        this.yQ1Median = yQ1Median;
        this.yQ3Median = yQ3Median;
        this.yOutliers = yOutliers;
    }
}

private static class PositionValues {
    final double xx, yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median;

    PositionValues(double xx, double yyMax, double yyMin, double yyMedian, double yyAverage, double yyQ1Median, double yyQ3Median) {
        this.xx = xx;
        this.yyMax = yyMax;
        this.yyMin = yyMin;
        this.yyMedian = yyMedian;
        this.yyAverage = yyAverage;
        this.yyQ1Median = yyQ1Median;
        this.yyQ3Median = yyQ3Median;
    }
}