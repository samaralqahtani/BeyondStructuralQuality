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
    double xx = calculateVerticalItemX(state, dataArea, plot, domainAxis,
            row, column);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    Shape box = drawVerticalBoxAndWhiskers(g2, bawDataset, rangeAxis,
            dataArea, rangeAxisEdge, row, column, xx, barWidth);

    g2.setPaint(this.artifactPaint);
    double averageRadius = drawVerticalMean(g2, bawDataset, rangeAxis,
            dataArea, rangeAxisEdge, row, column, xx, barWidth);
    drawVerticalMedian(g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth);

    g2.setPaint(itemPaint);
    drawVerticalOutliers(g2, bawDataset, rangeAxis, dataArea, rangeAxisEdge,
            row, column, xx, barWidth, averageRadius);

    addVerticalItemEntity(state, dataset, row, column, box);
}

private double calculateVerticalItemX(CategoryItemRendererState state,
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

private Shape drawVerticalBoxAndWhiskers(Graphics2D g2,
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

    double yyQ1 = rangeAxis.valueToJava2D(q1.doubleValue(), dataArea,
            rangeAxisEdge);
    double yyQ3 = rangeAxis.valueToJava2D(q3.doubleValue(), dataArea,
            rangeAxisEdge);
    double yyMaximum = rangeAxis.valueToJava2D(maximum.doubleValue(),
            dataArea, rangeAxisEdge);
    double yyMinimum = rangeAxis.valueToJava2D(minimum.doubleValue(),
            dataArea, rangeAxisEdge);
    double middleX = xx + barWidth / 2.0;

    drawVerticalWhisker(g2, xx, middleX, xx + barWidth, yyMaximum, yyQ3);
    drawVerticalWhisker(g2, xx, middleX, xx + barWidth, yyMinimum, yyQ1);

    Shape box = new Rectangle2D.Double(xx, Math.min(yyQ1, yyQ3),
            barWidth, Math.abs(yyQ1 - yyQ3));
    if (this.fillBox) {
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(box);
    return box;
}

private void drawVerticalWhisker(Graphics2D g2,
                                 double startX,
                                 double middleX,
                                 double endX,
                                 double whiskerY,
                                 double boxY) {
    g2.draw(new Line2D.Double(middleX, whiskerY, middleX, boxY));
    g2.draw(new Line2D.Double(startX, whiskerY, endX, whiskerY));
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
    double yyMean = rangeAxis.valueToJava2D(mean.doubleValue(), dataArea,
            rangeAxisEdge);

    if (yyMean > dataArea.getMinY() - radius
            && yyMean < dataArea.getMaxY() + radius) {
        Ellipse2D.Double marker = new Ellipse2D.Double(
                xx + radius, yyMean - radius, radius * 2.0, radius * 2.0);
        g2.fill(marker);
        g2.draw(marker);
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

    double yyMedian = rangeAxis.valueToJava2D(median.doubleValue(),
            dataArea, rangeAxisEdge);
    g2.draw(new Line2D.Double(xx, yyMedian, xx + barWidth, yyMedian));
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
    double centerX = xx + barWidth / 2.0;
    OutlierListCollection collection = new OutlierListCollection();
    List outliers = createVerticalOutliers(dataset, rangeAxis, dataArea,
            rangeAxisEdge, row, column, centerX, outlierRadius, values,
            collection);

    addOutliersToCollection(outliers, collection);
    drawOutlierCollection(g2, collection, barWidth, outlierRadius);

    double highFarOutY = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double lowFarOutY = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;

    if (collection.isHighFarOut()) {
        drawHighFarOut(averageRadius / 2.0, g2, centerX, highFarOutY);
    }
    if (collection.isLowFarOut()) {
        drawLowFarOut(averageRadius / 2.0, g2, centerX, lowFarOutY);
    }
}

private List createVerticalOutliers(BoxAndWhiskerCategoryDataset dataset,
                                    ValueAxis rangeAxis,
                                    Rectangle2D dataArea,
                                    RectangleEdge rangeAxisEdge,
                                    int row,
                                    int column,
                                    double centerX,
                                    double outlierRadius,
                                    List values,
                                    OutlierListCollection collection) {

    List outliers = new ArrayList();
    if (values.isEmpty()) {
        return outliers;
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
            double yy = rangeAxis.valueToJava2D(value, dataArea,
                    rangeAxisEdge);
            outliers.add(new Outlier(centerX, yy, outlierRadius));
        }
    }

    Collections.sort(outliers);
    return outliers;
}

private void addOutliersToCollection(List outliers,
                                     OutlierListCollection collection) {
    Iterator iterator = outliers.iterator();
    while (iterator.hasNext()) {
        collection.add((Outlier) iterator.next());
    }
}

private void drawOutlierCollection(Graphics2D g2,
                                   OutlierListCollection collection,
                                   double barWidth,
                                   double outlierRadius) {

    Iterator iterator = collection.iterator();
    while (iterator.hasNext()) {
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