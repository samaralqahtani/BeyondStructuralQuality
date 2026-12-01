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
    BoxAndWhiskerXYDataset boxData = (BoxAndWhiskerXYDataset) dataset;
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    Number xValue = boxData.getX(series, item);
    Number meanValue = boxData.getMeanValue(series, item);

    double xx = domainAxis.valueToJava2D(
            xValue.doubleValue(), dataArea, plot.getDomainAxisEdge());
    double yyMax = toJava2D(
            boxData.getMaxRegularValue(series, item), rangeAxis,
            dataArea, rangeAxisEdge);
    double yyMin = toJava2D(
            boxData.getMinRegularValue(series, item), rangeAxis,
            dataArea, rangeAxisEdge);
    double yyMedian = toJava2D(
            boxData.getMedianValue(series, item), rangeAxis,
            dataArea, rangeAxisEdge);
    double yyQ1 = toJava2D(
            boxData.getQ1Value(series, item), rangeAxis,
            dataArea, rangeAxisEdge);
    double yyQ3 = toJava2D(
            boxData.getQ3Value(series, item), rangeAxis,
            dataArea, rangeAxisEdge);
    double yyMean = meanValue == null
            ? 0.0
            : toJava2D(meanValue, rangeAxis, dataArea, rangeAxisEdge);

    double width = calculateBoxWidth(
            dataArea, boxData.getItemCount(series));

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawWhisker(g2, xx, yyMax, yyQ3, width);
    drawWhisker(g2, xx, yyMin, yyQ1, width);

    Shape box = createBox(xx, yyQ1, yyQ3, width);
    drawBox(g2, box, series, item);
    drawMedian(g2, xx, yyMedian, width);

    double averageRadius = drawAverage(
            g2, dataArea, xx, yyMean, meanValue != null, width);
    double outlierRadius = width / 3.0;

    OutlierListCollection outliers = createOutlierCollection(
            boxData, series, item, xx, outlierRadius,
            rangeAxis, dataArea, rangeAxisEdge);

    drawOutlierCollection(g2, outliers, width, outlierRadius);
    drawFarOuts(g2, outliers, rangeAxis, dataArea, rangeAxisEdge,
            xx, averageRadius);

    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyMean);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private double toJava2D(Number value,
                        ValueAxis axis,
                        Rectangle2D dataArea,
                        RectangleEdge axisEdge) {
    return axis.valueToJava2D(value.doubleValue(), dataArea, axisEdge);
}

private double calculateBoxWidth(Rectangle2D dataArea, int itemCount) {
    double configuredWidth = getBoxWidth();
    if (configuredWidth > 0.0) {
        return configuredWidth;
    }

    double dataAreaWidth = dataArea.getWidth();
    double calculatedWidth = dataAreaWidth / itemCount * 4.5 / 7.0;
    double maximumWidth = dataAreaWidth * 0.1;

    return Math.max(3.0, Math.min(calculatedWidth, maximumWidth));
}

private void drawWhisker(Graphics2D g2,
                         double x,
                         double extremeY,
                         double quartileY,
                         double width) {
    double halfWidth = width / 2.0;
    g2.draw(new Line2D.Double(x, extremeY, x, quartileY));
    g2.draw(new Line2D.Double(
            x - halfWidth, extremeY, x + halfWidth, extremeY));
}

private Shape createBox(double x,
                        double q1Y,
                        double q3Y,
                        double width) {
    return new Rectangle2D.Double(
            x - width / 2.0,
            Math.min(q1Y, q3Y),
            width,
            Math.abs(q1Y - q3Y));
}

private void drawBox(Graphics2D g2,
                     Shape box,
                     int series,
                     int item) {
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedian(Graphics2D g2,
                        double x,
                        double medianY,
                        double width) {
    double halfWidth = width / 2.0;
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(
            x - halfWidth, medianY, x + halfWidth, medianY));
}

private double drawAverage(Graphics2D g2,
                           Rectangle2D dataArea,
                           double x,
                           double meanY,
                           boolean hasMean,
                           double width) {
    if (!hasMean) {
        return 0.0;
    }

    double radius = width / 4.0;
    if (meanY > dataArea.getMinY() - radius
            && meanY < dataArea.getMaxY() + radius) {
        Ellipse2D average = new Ellipse2D.Double(
                x - radius, meanY - radius, radius * 2.0, radius * 2.0);
        g2.fill(average);
        g2.draw(average);
    }
    return radius;
}

private OutlierListCollection createOutlierCollection(
        BoxAndWhiskerXYDataset dataset,
        int series,
        int item,
        double x,
        double radius,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge rangeAxisEdge) {

    List<?> values = dataset.getOutliers(series, item);
    List<Outlier> regularOutliers = new ArrayList<Outlier>();
    OutlierListCollection collection = new OutlierListCollection();

    double maxOutlier = dataset.getMaxOutlier(series, item).doubleValue();
    double minOutlier = dataset.getMinOutlier(series, item).doubleValue();
    double maxRegular = dataset.getMaxRegularValue(series, item).doubleValue();
    double minRegular = dataset.getMinRegularValue(series, item).doubleValue();

    for (Object value : values) {
        double outlierValue = ((Number) value).doubleValue();

        if (outlierValue > maxOutlier) {
            collection.setHighFarOut(true);
        } else if (outlierValue < minOutlier) {
            collection.setLowFarOut(true);
        } else if (outlierValue > maxRegular
                || outlierValue < minRegular) {
            double outlierY = rangeAxis.valueToJava2D(
                    outlierValue, dataArea, rangeAxisEdge);
            regularOutliers.add(new Outlier(x, outlierY, radius));
        }
    }

    Collections.sort(regularOutliers);
    for (Outlier outlier : regularOutliers) {
        collection.add(outlier);
    }

    return collection;
}

private void drawOutlierCollection(Graphics2D g2,
                                   OutlierListCollection collection,
                                   double width,
                                   double radius) {
    for (Iterator iterator = collection.iterator(); iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, width, radius, g2);
        } else {
            drawEllipse(point, radius, g2);
        }
    }
}

private void drawFarOuts(Graphics2D g2,
                         OutlierListCollection collection,
                         ValueAxis rangeAxis,
                         Rectangle2D dataArea,
                         RectangleEdge rangeAxisEdge,
                         double x,
                         double averageRadius) {
    if (collection.isHighFarOut()) {
        double upperAxisY = rangeAxis.valueToJava2D(
                rangeAxis.getUpperBound(), dataArea, rangeAxisEdge);
        drawHighFarOut(averageRadius, g2, x, upperAxisY + averageRadius);
    }

    if (collection.isLowFarOut()) {
        double lowerAxisY = rangeAxis.valueToJava2D(
                rangeAxis.getLowerBound(), dataArea, rangeAxisEdge);
        drawLowFarOut(averageRadius, g2, x, lowerAxisY - averageRadius);
    }
}