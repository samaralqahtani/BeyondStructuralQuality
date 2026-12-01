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
    BoxAndWhiskerXYDataset boxData
            = (BoxAndWhiskerXYDataset) dataset;
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    Number x = boxData.getX(series, item);
    Number yMax = boxData.getMaxRegularValue(series, item);
    Number yMin = boxData.getMinRegularValue(series, item);
    Number yMedian = boxData.getMedianValue(series, item);
    Number yAverage = boxData.getMeanValue(series, item);
    Number yQ1 = boxData.getQ1Value(series, item);
    Number yQ3 = boxData.getQ3Value(series, item);

    double xx = domainAxis.valueToJava2D(
            x.doubleValue(), dataArea, plot.getDomainAxisEdge());
    double yyMax = toJava2D(yMax, rangeAxis, dataArea, rangeAxisEdge);
    double yyMin = toJava2D(yMin, rangeAxis, dataArea, rangeAxisEdge);
    double yyMedian = toJava2D(
            yMedian, rangeAxis, dataArea, rangeAxisEdge);
    double yyQ1 = toJava2D(yQ1, rangeAxis, dataArea, rangeAxisEdge);
    double yyQ3 = toJava2D(yQ3, rangeAxis, dataArea, rangeAxisEdge);
    double yyAverage = 0.0;

    if (yAverage != null) {
        yyAverage = toJava2D(
                yAverage, rangeAxis, dataArea, rangeAxisEdge);
    }

    double width = calculateBoxWidth(dataArea, boxData, series);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
    drawWhiskers(g2, xx, width, yyMin, yyMax, yyQ1, yyQ3);

    Shape box = createBox(xx, width, yyQ1, yyQ3);
    drawBox(g2, box, series, item);
    drawMedian(g2, xx, width, yyMedian);

    double averageRadius = drawAverage(
            g2, dataArea, xx, yyAverage, yAverage != null, width);
    double outlierRadius = width / 3.0;

    OutlierListCollection outliers = createOutlierCollection(
            boxData, series, item, xx, outlierRadius, rangeAxis,
            dataArea, rangeAxisEdge);

    drawOutliers(g2, outliers, width, outlierRadius);
    drawFarOuts(g2, outliers, rangeAxis, dataArea, rangeAxisEdge,
            xx, averageRadius);

    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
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
    double width = getBoxWidth();
    if (width > 0.0) {
        return width;
    }

    double dataAreaWidth = dataArea.getWidth();
    double calculatedWidth = dataAreaWidth
            / dataset.getItemCount(series) * 4.5 / 7.0;
    double maximumWidth = dataAreaWidth * 0.1;

    if (calculatedWidth < 3.0) {
        return 3.0;
    }
    if (calculatedWidth > maximumWidth) {
        return maximumWidth;
    }
    return calculatedWidth;
}

private void drawWhiskers(Graphics2D g2,
                          double xx,
                          double width,
                          double yyMin,
                          double yyMax,
                          double yyQ1,
                          double yyQ3) {
    double halfWidth = width / 2.0;

    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3));
    g2.draw(new Line2D.Double(
            xx - halfWidth, yyMax, xx + halfWidth, yyMax));

    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1));
    g2.draw(new Line2D.Double(
            xx - halfWidth, yyMin, xx + halfWidth, yyMin));
}

private Shape createBox(double xx,
                        double width,
                        double yyQ1,
                        double yyQ3) {
    double upper = Math.min(yyQ1, yyQ3);
    double height = Math.abs(yyQ1 - yyQ3);
    return new Rectangle2D.Double(
            xx - width / 2.0, upper, width, height);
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
                        double xx,
                        double width,
                        double yyMedian) {
    double halfWidth = width / 2.0;
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(
            xx - halfWidth, yyMedian, xx + halfWidth, yyMedian));
}

private double drawAverage(Graphics2D g2,
                           Rectangle2D dataArea,
                           double xx,
                           double yyAverage,
                           boolean hasAverage,
                           double width) {
    if (!hasAverage) {
        return 0.0;
    }

    double radius = width / 4.0;
    if (yyAverage > dataArea.getMinY() - radius
            && yyAverage < dataArea.getMaxY() + radius) {
        Ellipse2D average = new Ellipse2D.Double(
                xx - radius, yyAverage - radius,
                radius * 2.0, radius * 2.0);
        g2.fill(average);
        g2.draw(average);
    }
    return radius;
}

private OutlierListCollection createOutlierCollection(
        BoxAndWhiskerXYDataset dataset,
        int series,
        int item,
        double xx,
        double radius,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge rangeAxisEdge) {

    OutlierListCollection result = new OutlierListCollection();
    List outlierValues = dataset.getOutliers(series, item);
    List outliers = new ArrayList();

    double maxOutlier = dataset.getMaxOutlier(
            series, item).doubleValue();
    double minOutlier = dataset.getMinOutlier(
            series, item).doubleValue();
    double maxRegular = dataset.getMaxRegularValue(
            series, item).doubleValue();
    double minRegular = dataset.getMinRegularValue(
            series, item).doubleValue();

    for (Iterator iterator = outlierValues.iterator();
            iterator.hasNext();) {
        double value = ((Number) iterator.next()).doubleValue();

        if (value > maxOutlier) {
            result.setHighFarOut(true);
        }
        else if (value < minOutlier) {
            result.setLowFarOut(true);
        }
        else if (value > maxRegular || value < minRegular) {
            double yy = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(xx, yy, radius));
        }
    }

    Collections.sort(outliers);
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        result.add((Outlier) iterator.next());
    }
    return result;
}

private void drawOutliers(Graphics2D g2,
                          OutlierListCollection outliers,
                          double width,
                          double radius) {
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, width, radius, g2);
        }
        else {
            drawEllipse(point, radius, g2);
        }
    }
}

private void drawFarOuts(Graphics2D g2,
                         OutlierListCollection outliers,
                         ValueAxis rangeAxis,
                         Rectangle2D dataArea,
                         RectangleEdge rangeAxisEdge,
                         double xx,
                         double averageRadius) {
    double highPosition = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double lowPosition = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;

    if (outliers.isHighFarOut()) {
        drawHighFarOut(averageRadius, g2, xx, highPosition);
    }
    if (outliers.isLowFarOut()) {
        drawLowFarOut(averageRadius, g2, xx, lowPosition);
    }
}