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
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double barWidth = state.getBarWidth();
    double xx = calculateVerticalItemX(
            state, dataArea, plot, domainAxis, row, column);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    Shape box = drawVerticalBoxAndWhiskers(
            g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth);

    g2.setPaint(this.artifactPaint);

    double averageRadius = drawVerticalMean(
            g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth);

    drawVerticalMedian(
            g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth);

    g2.setPaint(itemPaint);
    drawVerticalOutliers(
            g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth, averageRadius);

    addVerticalItemEntity(state, dataset, row, column, box);
}

private double calculateVerticalItemX(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      int column) {

    double categoryStart = domainAxis.getCategoryStart(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryEnd = domainAxis.getCategoryEnd(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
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

private Shape drawVerticalBoxAndWhiskers(
        Graphics2D g2,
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
    Number maximum = dataset.getMaxRegularValue(row, column);
    Number minimum = dataset.getMinRegularValue(row, column);

    if (q1 == null || q3 == null || maximum == null || minimum == null) {
        return null;
    }

    double yyQ1 = rangeAxis.valueToJava2D(
            q1.doubleValue(), dataArea, rangeAxisEdge);
    double yyQ3 = rangeAxis.valueToJava2D(
            q3.doubleValue(), dataArea, rangeAxisEdge);
    double yyMax = rangeAxis.valueToJava2D(
            maximum.doubleValue(), dataArea, rangeAxisEdge);
    double yyMin = rangeAxis.valueToJava2D(
            minimum.doubleValue(), dataArea, rangeAxisEdge);
    double xxMiddle = xx + barWidth / 2.0;

    drawVerticalWhisker(g2, xx, xxMiddle, barWidth, yyMax, yyQ3);
    drawVerticalWhisker(g2, xx, xxMiddle, barWidth, yyMin, yyQ1);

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

private void drawVerticalWhisker(Graphics2D g2,
                                 double xx,
                                 double xxMiddle,
                                 double barWidth,
                                 double whiskerY,
                                 double boxY) {

    g2.draw(new Line2D.Double(xxMiddle, whiskerY, xxMiddle, boxY));
    g2.draw(new Line2D.Double(xx, whiskerY, xx + barWidth, whiskerY));
}

private double drawVerticalMean(Graphics2D g2,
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
    double yyMean = rangeAxis.valueToJava2D(
            mean.doubleValue(), dataArea, rangeAxisEdge);

    if (yyMean > dataArea.getMinY() - radius
            && yyMean < dataArea.getMaxY() + radius) {
        Ellipse2D meanMarker = new Ellipse2D.Double(
                xx + radius, yyMean - radius, radius * 2.0, radius * 2.0);
        g2.fill(meanMarker);
        g2.draw(meanMarker);
    }

    return radius;
}

private void drawVerticalMedian(Graphics2D g2,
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

    double yyMedian = rangeAxis.valueToJava2D(
            median.doubleValue(), dataArea, rangeAxisEdge);
    g2.draw(new Line2D.Double(
            xx, yyMedian, xx + barWidth, yyMedian));
}

private void drawVerticalOutliers(Graphics2D g2,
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
    double xxMiddle = xx + barWidth / 2.0;
    OutlierListCollection collection = createVerticalOutlierCollection(
            dataset, rangeAxis, dataArea, rangeAxisEdge, row, column,
            values, xxMiddle, outlierRadius);

    drawVerticalOutlierMarkers(g2, collection, barWidth, outlierRadius);

    double maximumAxisY = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double minimumAxisY = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;

    if (collection.isHighFarOut()) {
        drawHighFarOut(
                averageRadius / 2.0, g2, xxMiddle, maximumAxisY);
    }
    if (collection.isLowFarOut()) {
        drawLowFarOut(
                averageRadius / 2.0, g2, xxMiddle, minimumAxisY);
    }
}

private OutlierListCollection createVerticalOutlierCollection(
        BoxAndWhiskerCategoryDataset dataset,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge rangeAxisEdge,
        int row,
        int column,
        List values,
        double xxMiddle,
        double outlierRadius) {

    OutlierListCollection collection = new OutlierListCollection();
    List outliers = new ArrayList();

    if (values.isEmpty()) {
        return collection;
    }

    double minimumOutlier = dataset.getMinOutlier(row, column).doubleValue();
    double maximumOutlier = dataset.getMaxOutlier(row, column).doubleValue();
    double minimumRegular
            = dataset.getMinRegularValue(row, column).doubleValue();
    double maximumRegular
            = dataset.getMaxRegularValue(row, column).doubleValue();

    for (int i = 0; i < values.size(); i++) {
        double value = ((Number) values.get(i)).doubleValue();

        if (value > maximumOutlier) {
            collection.setHighFarOut(true);
        }
        else if (value < minimumOutlier) {
            collection.setLowFarOut(true);
        }
        else if (value > maximumRegular || value < minimumRegular) {
            double yy = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(xxMiddle, yy, outlierRadius));
        }
    }

    Collections.sort(outliers);
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        collection.add((Outlier) iterator.next());
    }

    return collection;
}

private void drawVerticalOutlierMarkers(Graphics2D g2,
                                        OutlierListCollection collection,
                                        double barWidth,
                                        double outlierRadius) {

    for (Iterator iterator = collection.iterator(); iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, barWidth, outlierRadius, g2);
        }
        else {
            drawEllipse(point, outlierRadius, g2);
        }
    }
}

private void addVerticalItemEntity(CategoryItemRendererState state,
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