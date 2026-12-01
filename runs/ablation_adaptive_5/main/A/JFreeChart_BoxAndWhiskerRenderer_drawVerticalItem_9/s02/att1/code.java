public void drawVerticalItem(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             CategoryDataset dataset,
                             int row,
                             int column) {

    BoxAndWhiskerCategoryDataset boxDataset
            = (BoxAndWhiskerCategoryDataset) dataset;
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double barWidth = state.getBarWidth();
    double x = calculateItemX(
            state, dataArea, plot, domainAxis, row, column);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    Shape box = drawBoxAndWhiskers(
            g2, state, dataArea, rangeAxis, rangeAxisEdge,
            boxDataset, row, column, x);

    g2.setPaint(this.artifactPaint);

    double averageRadius = drawMean(
            g2, state, dataArea, rangeAxis, rangeAxisEdge,
            boxDataset, row, column, x);

    drawMedian(
            g2, state, dataArea, rangeAxis, rangeAxisEdge,
            boxDataset, row, column, x);

    g2.setPaint(itemPaint);
    drawOutliers(
            g2, state, dataArea, rangeAxis, rangeAxisEdge,
            boxDataset, row, column, x, averageRadius);

    addEntity(state, dataset, row, column, box);
}

private double calculateItemX(CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              CategoryPlot plot,
                              CategoryAxis domainAxis,
                              int row,
                              int column) {

    int categoryCount = getColumnCount();
    int seriesCount = getRowCount();
    double categoryStart = domainAxis.getCategoryStart(
            column, categoryCount, dataArea, plot.getDomainAxisEdge());
    double categoryEnd = domainAxis.getCategoryEnd(
            column, categoryCount, dataArea, plot.getDomainAxisEdge());
    double categoryWidth = categoryEnd - categoryStart;
    double barWidth = state.getBarWidth();

    if (seriesCount <= 1) {
        return categoryStart + (categoryWidth - barWidth) / 2.0;
    }

    double seriesGap = dataArea.getWidth() * getItemMargin()
            / (categoryCount * (seriesCount - 1));
    double usedWidth = barWidth * seriesCount
            + seriesGap * (seriesCount - 1);
    double offset = (categoryWidth - usedWidth) / 2.0;

    return categoryStart + offset + row * (barWidth + seriesGap);
}

private Shape drawBoxAndWhiskers(Graphics2D g2,
                                 CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 ValueAxis rangeAxis,
                                 RectangleEdge rangeAxisEdge,
                                 BoxAndWhiskerCategoryDataset dataset,
                                 int row,
                                 int column,
                                 double x) {

    Number q1 = dataset.getQ1Value(row, column);
    Number q3 = dataset.getQ3Value(row, column);
    Number maximum = dataset.getMaxRegularValue(row, column);
    Number minimum = dataset.getMinRegularValue(row, column);

    if (q1 == null || q3 == null || maximum == null || minimum == null) {
        return null;
    }

    double yQ1 = toJava2D(q1, rangeAxis, dataArea, rangeAxisEdge);
    double yQ3 = toJava2D(q3, rangeAxis, dataArea, rangeAxisEdge);
    double yMaximum = toJava2D(maximum, rangeAxis, dataArea, rangeAxisEdge);
    double yMinimum = toJava2D(minimum, rangeAxis, dataArea, rangeAxisEdge);
    double barWidth = state.getBarWidth();
    double centerX = x + barWidth / 2.0;

    drawWhisker(g2, x, centerX, x + barWidth, yMaximum, yQ3);
    drawWhisker(g2, x, centerX, x + barWidth, yMinimum, yQ1);

    Rectangle2D box = new Rectangle2D.Double(
            x,
            Math.min(yQ1, yQ3),
            barWidth,
            Math.abs(yQ1 - yQ3));

    if (this.fillBox) {
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(box);

    return box;
}

private void drawWhisker(Graphics2D g2,
                         double startX,
                         double centerX,
                         double endX,
                         double whiskerY,
                         double boxY) {

    g2.draw(new Line2D.Double(centerX, whiskerY, centerX, boxY));
    g2.draw(new Line2D.Double(startX, whiskerY, endX, whiskerY));
}

private double drawMean(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        ValueAxis rangeAxis,
                        RectangleEdge rangeAxisEdge,
                        BoxAndWhiskerCategoryDataset dataset,
                        int row,
                        int column,
                        double x) {

    if (!this.meanVisible) {
        return 0.0;
    }

    Number mean = dataset.getMeanValue(row, column);
    if (mean == null) {
        return 0.0;
    }

    double radius = state.getBarWidth() / 4.0;
    double y = toJava2D(mean, rangeAxis, dataArea, rangeAxisEdge);

    if (y > dataArea.getMinY() - radius
            && y < dataArea.getMaxY() + radius) {
        Ellipse2D marker = new Ellipse2D.Double(
                x + radius,
                y - radius,
                radius * 2.0,
                radius * 2.0);
        g2.fill(marker);
        g2.draw(marker);
    }

    return radius;
}

private void drawMedian(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        ValueAxis rangeAxis,
                        RectangleEdge rangeAxisEdge,
                        BoxAndWhiskerCategoryDataset dataset,
                        int row,
                        int column,
                        double x) {

    if (!this.medianVisible) {
        return;
    }

    Number median = dataset.getMedianValue(row, column);
    if (median == null) {
        return;
    }

    double y = toJava2D(median, rangeAxis, dataArea, rangeAxisEdge);
    g2.draw(new Line2D.Double(
            x, y, x + state.getBarWidth(), y));
}

private void drawOutliers(Graphics2D g2,
                          CategoryItemRendererState state,
                          Rectangle2D dataArea,
                          ValueAxis rangeAxis,
                          RectangleEdge rangeAxisEdge,
                          BoxAndWhiskerCategoryDataset dataset,
                          int row,
                          int column,
                          double x,
                          double averageRadius) {

    List yOutliers = dataset.getOutliers(row, column);
    if (yOutliers == null) {
        return;
    }

    double barWidth = state.getBarWidth();
    double centerX = x + barWidth / 2.0;
    double outlierRadius = barWidth / 3.0;
    OutlierListCollection collection = new OutlierListCollection();
    List outliers = new ArrayList();

    if (!yOutliers.isEmpty()) {
        classifyOutliers(
                yOutliers, outliers, collection, dataset, row, column,
                rangeAxis, dataArea, rangeAxisEdge, centerX, outlierRadius);
    }

    Collections.sort(outliers);
    addOutliersToCollection(outliers, collection);
    drawOutlierCollection(g2, collection, barWidth, outlierRadius);
    drawFarOutIndicators(
            g2, collection, rangeAxis, dataArea, rangeAxisEdge,
            centerX, averageRadius);
}

private void classifyOutliers(List values,
                              List outliers,
                              OutlierListCollection collection,
                              BoxAndWhiskerCategoryDataset dataset,
                              int row,
                              int column,
                              ValueAxis rangeAxis,
                              Rectangle2D dataArea,
                              RectangleEdge rangeAxisEdge,
                              double centerX,
                              double radius) {

    double minimumOutlier = dataset.getMinOutlier(row, column).doubleValue();
    double maximumOutlier = dataset.getMaxOutlier(row, column).doubleValue();
    double minimumRegular
            = dataset.getMinRegularValue(row, column).doubleValue();
    double maximumRegular
            = dataset.getMaxRegularValue(row, column).doubleValue();

    for (Iterator iterator = values.iterator(); iterator.hasNext();) {
        double value = ((Number) iterator.next()).doubleValue();

        if (value > maximumOutlier) {
            collection.setHighFarOut(true);
        } else if (value < minimumOutlier) {
            collection.setLowFarOut(true);
        } else if (value > maximumRegular || value < minimumRegular) {
            double y = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(centerX, y, radius));
        }
    }
}

private void addOutliersToCollection(List outliers,
                                     OutlierListCollection collection) {

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        collection.add((Outlier) iterator.next());
    }
}

private void drawOutlierCollection(Graphics2D g2,
                                   OutlierListCollection collection,
                                   double barWidth,
                                   double radius) {

    for (Iterator iterator = collection.iterator(); iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, barWidth, radius, g2);
        } else {
            drawEllipse(point, radius, g2);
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

    double highY = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double lowY = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;
    double markerRadius = averageRadius / 2.0;

    if (collection.isHighFarOut()) {
        drawHighFarOut(markerRadius, g2, centerX, highY);
    }

    if (collection.isLowFarOut()) {
        drawLowFarOut(markerRadius, g2, centerX, lowY);
    }
}

private double toJava2D(Number value,
                        ValueAxis rangeAxis,
                        Rectangle2D dataArea,
                        RectangleEdge rangeAxisEdge) {

    return rangeAxis.valueToJava2D(
            value.doubleValue(), dataArea, rangeAxisEdge);
}

private void addEntity(CategoryItemRendererState state,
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