public void drawVerticalItem(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             CategoryDataset dataset,
                             int row,
                             int column) {

    BoxAndWhiskerCategoryDataset bawDataset
            = (BoxAndWhiskerCategoryDataset) dataset;
    double barWidth = state.getBarWidth();
    double xx = calculateBoxX(state, dataArea, plot, domainAxis, row, column);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    Shape box = drawBoxAndWhiskers(g2, bawDataset, rangeAxis, dataArea,
            rangeAxisEdge, row, column, xx, barWidth);

    g2.setPaint(this.artifactPaint);
    double averageRadius = drawMean(g2, bawDataset, rangeAxis, dataArea,
            rangeAxisEdge, row, column, xx, barWidth);
    drawMedian(g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth);

    g2.setPaint(itemPaint);
    drawOutliers(g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth, averageRadius);

    addBoxEntity(state, dataset, row, column, box);
}

private double calculateBoxX(CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             int row,
                             int column) {

    double categoryStart = domainAxis.getCategoryStart(column,
            getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryEnd = domainAxis.getCategoryEnd(column,
            getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryWidth = categoryEnd - categoryStart;
    double barWidth = state.getBarWidth();
    int seriesCount = getRowCount();

    if (seriesCount <= 1) {
        return categoryStart + (categoryWidth - barWidth) / 2.0;
    }

    double seriesGap = dataArea.getWidth() * getItemMargin()
            / (getColumnCount() * (seriesCount - 1));
    double usedWidth = barWidth * seriesCount
            + seriesGap * (seriesCount - 1);
    double offset = (categoryWidth - usedWidth) / 2.0;

    return categoryStart + offset + row * (barWidth + seriesGap);
}

private Shape drawBoxAndWhiskers(Graphics2D g2,
                                 BoxAndWhiskerCategoryDataset dataset,
                                 ValueAxis rangeAxis,
                                 Rectangle2D dataArea,
                                 RectangleEdge rangeAxisEdge,
                                 int row,
                                 int column,
                                 double xx,
                                 double barWidth) {

    Number q1 = dataset.getQ1Value(row, column);
    Number q3 = dataset.getQ3Value(row, column);
    Number max = dataset.getMaxRegularValue(row, column);
    Number min = dataset.getMinRegularValue(row, column);

    if (q1 == null || q3 == null || max == null || min == null) {
        return null;
    }

    double yyQ1 = toJava2D(q1, rangeAxis, dataArea, rangeAxisEdge);
    double yyQ3 = toJava2D(q3, rangeAxis, dataArea, rangeAxisEdge);
    double yyMax = toJava2D(max, rangeAxis, dataArea, rangeAxisEdge);
    double yyMin = toJava2D(min, rangeAxis, dataArea, rangeAxisEdge);
    double xxMid = xx + barWidth / 2.0;

    drawWhisker(g2, xx, xxMid, xx + barWidth, yyMax, yyQ3);
    drawWhisker(g2, xx, xxMid, xx + barWidth, yyMin, yyQ1);

    Rectangle2D box = new Rectangle2D.Double(
            xx, Math.min(yyQ1, yyQ3), barWidth, Math.abs(yyQ1 - yyQ3));

    if (this.fillBox) {
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(box);

    return box;
}

private double toJava2D(Number value,
                        ValueAxis rangeAxis,
                        Rectangle2D dataArea,
                        RectangleEdge rangeAxisEdge) {
    return rangeAxis.valueToJava2D(
            value.doubleValue(), dataArea, rangeAxisEdge);
}

private void drawWhisker(Graphics2D g2,
                         double startX,
                         double middleX,
                         double endX,
                         double whiskerY,
                         double boxY) {
    g2.draw(new Line2D.Double(middleX, whiskerY, middleX, boxY));
    g2.draw(new Line2D.Double(startX, whiskerY, endX, whiskerY));
}

private double drawMean(Graphics2D g2,
                        BoxAndWhiskerCategoryDataset dataset,
                        ValueAxis rangeAxis,
                        Rectangle2D dataArea,
                        RectangleEdge rangeAxisEdge,
                        int row,
                        int column,
                        double xx,
                        double barWidth) {

    if (!this.meanVisible) {
        return 0.0;
    }

    Number mean = dataset.getMeanValue(row, column);
    if (mean == null) {
        return 0.0;
    }

    double radius = barWidth / 4.0;
    double yyMean = toJava2D(mean, rangeAxis, dataArea, rangeAxisEdge);

    if (yyMean > dataArea.getMinY() - radius
            && yyMean < dataArea.getMaxY() + radius) {
        Ellipse2D meanMarker = new Ellipse2D.Double(
                xx + radius, yyMean - radius, radius * 2.0, radius * 2.0);
        g2.fill(meanMarker);
        g2.draw(meanMarker);
    }

    return radius;
}

private void drawMedian(Graphics2D g2,
                        BoxAndWhiskerCategoryDataset dataset,
                        ValueAxis rangeAxis,
                        Rectangle2D dataArea,
                        RectangleEdge rangeAxisEdge,
                        int row,
                        int column,
                        double xx,
                        double barWidth) {

    if (!this.medianVisible) {
        return;
    }

    Number median = dataset.getMedianValue(row, column);
    if (median == null) {
        return;
    }

    double yyMedian = toJava2D(
            median, rangeAxis, dataArea, rangeAxisEdge);
    g2.draw(new Line2D.Double(
            xx, yyMedian, xx + barWidth, yyMedian));
}

private void drawOutliers(Graphics2D g2,
                          BoxAndWhiskerCategoryDataset dataset,
                          ValueAxis rangeAxis,
                          Rectangle2D dataArea,
                          RectangleEdge rangeAxisEdge,
                          int row,
                          int column,
                          double xx,
                          double barWidth,
                          double averageRadius) {

    List values = dataset.getOutliers(row, column);
    if (values == null) {
        return;
    }

    double outlierRadius = barWidth / 3.0;
    double centerX = xx + barWidth / 2.0;
    OutlierListCollection collection = createOutlierCollection(
            values, dataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, centerX, outlierRadius);

    drawOutlierCollection(g2, collection, barWidth, outlierRadius);
    drawFarOutIndicators(g2, collection, rangeAxis, dataArea,
            rangeAxisEdge, centerX, averageRadius);
}

private OutlierListCollection createOutlierCollection(
        List values,
        BoxAndWhiskerCategoryDataset dataset,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge rangeAxisEdge,
        int row,
        int column,
        double centerX,
        double outlierRadius) {

    Number minOutlier = dataset.getMinOutlier(row, column);
    Number maxOutlier = dataset.getMaxOutlier(row, column);
    Number minRegular = dataset.getMinRegularValue(row, column);
    Number maxRegular = dataset.getMaxRegularValue(row, column);

    List outliers = new ArrayList();
    OutlierListCollection collection = new OutlierListCollection();

    for (Iterator iterator = values.iterator(); iterator.hasNext();) {
        double value = ((Number) iterator.next()).doubleValue();

        if (value > maxOutlier.doubleValue()) {
            collection.setHighFarOut(true);
        }
        else if (value < minOutlier.doubleValue()) {
            collection.setLowFarOut(true);
        }
        else if (value > maxRegular.doubleValue()
                || value < minRegular.doubleValue()) {
            double yy = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(centerX, yy, outlierRadius));
        }
    }

    Collections.sort(outliers);
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        collection.add((Outlier) iterator.next());
    }

    return collection;
}

private void drawOutlierCollection(Graphics2D g2,
                                   OutlierListCollection collection,
                                   double barWidth,
                                   double outlierRadius) {

    for (Iterator iterator = collection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Point2D point = list.getAveragedOutlier().getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, barWidth, outlierRadius, g2);
        }
        else {
            drawEllipse(point, outlierRadius, g2);
        }
    }
}

private void drawFarOutIndicators(Graphics2D g2,
                                  OutlierListCollection collection,
                                  ValueAxis rangeAxis,
                                  Rectangle2D dataArea,
                                  RectangleEdge rangeAxisEdge,
                                  double centerX,
                                  double averageRadius) {

    double maxAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double minAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;
    double indicatorRadius = averageRadius / 2.0;

    if (collection.isHighFarOut()) {
        drawHighFarOut(
                indicatorRadius, g2, centerX, maxAxisValue);
    }
    if (collection.isLowFarOut()) {
        drawLowFarOut(
                indicatorRadius, g2, centerX, minAxisValue);
    }
}

private void addBoxEntity(CategoryItemRendererState state,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          Shape box) {

    if (state.getInfo() == null || box == null) {
        return;
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, box);
    }
}