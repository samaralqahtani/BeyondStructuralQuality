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

    double xx = domainAxis.valueToJava2D(
            boxData.getX(series, item).doubleValue(),
            dataArea,
            plot.getDomainAxisEdge());

    double yyMax = toJava2D(
            boxData.getMaxRegularValue(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyMin = toJava2D(
            boxData.getMinRegularValue(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyMedian = toJava2D(
            boxData.getMedianValue(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyQ1 = toJava2D(
            boxData.getQ1Value(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyQ3 = toJava2D(
            boxData.getQ3Value(series, item),
            rangeAxis, dataArea, rangeAxisEdge);

    Number mean = boxData.getMeanValue(series, item);
    double yyAverage = mean == null
            ? 0.0
            : toJava2D(mean, rangeAxis, dataArea, rangeAxisEdge);

    double width = calculateBoxWidth(dataArea, boxData, series);
    double halfWidth = width / 2.0;

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawWhisker(g2, xx, yyMax, yyQ3, halfWidth);
    drawWhisker(g2, xx, yyMin, yyQ1, halfWidth);

    Shape box = createBox(xx, yyQ1, yyQ3, width);
    drawBox(g2, box, series, item);

    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(
            xx - halfWidth, yyMedian, xx + halfWidth, yyMedian));

    double averageRadius = drawAverage(
            g2, dataArea, xx, yyAverage, mean != null, width);

    OutlierListCollection outlierCollection = collectOutliers(
            boxData, series, item, xx, width / 3.0,
            rangeAxis, dataArea, rangeAxisEdge);

    drawOutliers(g2, outlierCollection, width, width / 3.0);
    drawFarOuts(g2, outlierCollection, rangeAxis, dataArea,
            rangeAxisEdge, xx, averageRadius);

    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private double toJava2D(Number value,
                        ValueAxis axis,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {
    return axis.valueToJava2D(value.doubleValue(), dataArea, edge);
}

private double calculateBoxWidth(Rectangle2D dataArea,
                                 BoxAndWhiskerXYDataset dataset,
                                 int series) {
    double configuredWidth = getBoxWidth();
    if (configuredWidth > 0.0) {
        return configuredWidth;
    }

    double availableWidth = dataArea.getWidth();
    double calculatedWidth =
            availableWidth / dataset.getItemCount(series) * 4.5 / 7.0;
    double maximumWidth = availableWidth * 0.1;

    return Math.max(3.0, Math.min(calculatedWidth, maximumWidth));
}

private void drawWhisker(Graphics2D g2,
                         double x,
                         double end,
                         double boxEdge,
                         double halfWidth) {
    g2.draw(new Line2D.Double(x, end, x, boxEdge));
    g2.draw(new Line2D.Double(
            x - halfWidth, end, x + halfWidth, end));
}

private Shape createBox(double x,
                        double firstQuartile,
                        double thirdQuartile,
                        double width) {
    double top = Math.min(firstQuartile, thirdQuartile);
    double height = Math.abs(firstQuartile - thirdQuartile);
    return new Rectangle2D.Double(x - width / 2.0, top, width, height);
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

private double drawAverage(Graphics2D g2,
                           Rectangle2D dataArea,
                           double x,
                           double y,
                           boolean hasAverage,
                           double boxWidth) {
    if (!hasAverage) {
        return 0.0;
    }

    double radius = boxWidth / 4.0;
    if (y > dataArea.getMinY() - radius
            && y < dataArea.getMaxY() + radius) {
        Ellipse2D average = new Ellipse2D.Double(
                x - radius, y - radius, radius * 2.0, radius * 2.0);
        g2.fill(average);
        g2.draw(average);
    }
    return radius;
}

private OutlierListCollection collectOutliers(
        BoxAndWhiskerXYDataset dataset,
        int series,
        int item,
        double x,
        double radius,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge rangeAxisEdge) {

    double maximumOutlier =
            dataset.getMaxOutlier(series, item).doubleValue();
    double minimumOutlier =
            dataset.getMinOutlier(series, item).doubleValue();
    double maximumRegular =
            dataset.getMaxRegularValue(series, item).doubleValue();
    double minimumRegular =
            dataset.getMinRegularValue(series, item).doubleValue();

    List<Outlier> outliers = new ArrayList<Outlier>();
    OutlierListCollection collection = new OutlierListCollection();

    List values = dataset.getOutliers(series, item);
    for (Object value : values) {
        double outlierValue = ((Number) value).doubleValue();

        if (outlierValue > maximumOutlier) {
            collection.setHighFarOut(true);
        } else if (outlierValue < minimumOutlier) {
            collection.setLowFarOut(true);
        } else if (outlierValue > maximumRegular
                || outlierValue < minimumRegular) {
            double y = rangeAxis.valueToJava2D(
                    outlierValue, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(x, y, radius));
        }
    }

    Collections.sort(outliers);
    for (Outlier outlier : outliers) {
        collection.add(outlier);
    }
    return collection;
}

private void drawOutliers(Graphics2D g2,
                          OutlierListCollection collection,
                          double boxWidth,
                          double outlierRadius) {
    for (Iterator iterator = collection.iterator(); iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, boxWidth, outlierRadius, g2);
        } else {
            drawEllipse(point, outlierRadius, g2);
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
        double upperBound = rangeAxis.valueToJava2D(
                rangeAxis.getUpperBound(), dataArea, rangeAxisEdge);
        drawHighFarOut(averageRadius, g2, x, upperBound + averageRadius);
    }

    if (collection.isLowFarOut()) {
        double lowerBound = rangeAxis.valueToJava2D(
                rangeAxis.getLowerBound(), dataArea, rangeAxisEdge);
        drawLowFarOut(averageRadius, g2, x, lowerBound - averageRadius);
    }
}