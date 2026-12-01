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
    double xx = calculateVerticalItemX(
            state, dataArea, plot, domainAxis, row, column);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    Shape box = drawVerticalBox(g2, bawDataset, rangeAxis, dataArea,
            axisEdge, row, column, xx, barWidth);

    g2.setPaint(this.artifactPaint);
    double averageRadius = drawVerticalMean(g2, bawDataset, rangeAxis,
            dataArea, axisEdge, row, column, xx, barWidth);
    drawVerticalMedian(g2, bawDataset, rangeAxis, dataArea, axisEdge,
            row, column, xx, barWidth);

    g2.setPaint(itemPaint);
    drawVerticalOutliers(g2, bawDataset, rangeAxis, dataArea, axisEdge,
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

private Shape drawVerticalBox(Graphics2D g2,
                              BoxAndWhiskerCategoryDataset dataset,
                              ValueAxis rangeAxis,
                              Rectangle2D dataArea,
                              RectangleEdge axisEdge,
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

    double yyQ1 = toJava2D(q1, rangeAxis, dataArea, axisEdge);
    double yyQ3 = toJava2D(q3, rangeAxis, dataArea, axisEdge);
    double yyMaximum = toJava2D(maximum, rangeAxis, dataArea, axisEdge);
    double yyMinimum = toJava2D(minimum, rangeAxis, dataArea, axisEdge);
    double xxMiddle = xx + barWidth / 2.0;

    drawVerticalWhisker(g2, xx, xxMiddle, barWidth, yyMaximum, yyQ3);
    drawVerticalWhisker(g2, xx, xxMiddle, barWidth, yyMinimum, yyQ1);

    Shape box = new Rectangle2D.Double(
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
                                 double yyEnd,
                                 double yyBox) {

    g2.draw(new Line2D.Double(xxMiddle, yyEnd, xxMiddle, yyBox));
    g2.draw(new Line2D.Double(xx, yyEnd, xx + barWidth, yyEnd));
}

private double drawVerticalMean(Graphics2D g2,
                                BoxAndWhiskerCategoryDataset dataset,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                RectangleEdge axisEdge,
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
    double yyMean = toJava2D(mean, rangeAxis, dataArea, axisEdge);
    if (yyMean > dataArea.getMinY() - radius
            && yyMean < dataArea.getMaxY() + radius) {
        Ellipse2D.Double ellipse = new Ellipse2D.Double(
                xx + radius, yyMean - radius, radius * 2.0, radius * 2.0);
        g2.fill(ellipse);
        g2.draw(ellipse);
    }
    return radius;
}

private void drawVerticalMedian(Graphics2D g2,
                                BoxAndWhiskerCategoryDataset dataset,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                RectangleEdge axisEdge,
                                int row,
                                int column,
                                double xx,
                                double barWidth) {

    if (!this.medianVisible) {
        return;
    }

    Number median = dataset.getMedianValue(row, column);
    if (median != null) {
        double yyMedian = toJava2D(median, rangeAxis, dataArea, axisEdge);
        g2.draw(new Line2D.Double(
                xx, yyMedian, xx + barWidth, yyMedian));
    }
}

private void drawVerticalOutliers(Graphics2D g2,
                                  BoxAndWhiskerCategoryDataset dataset,
                                  ValueAxis rangeAxis,
                                  Rectangle2D dataArea,
                                  RectangleEdge axisEdge,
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
    OutlierListCollection collection = createOutlierCollection(
            dataset, rangeAxis, dataArea, axisEdge, row, column,
            values, xxMiddle, outlierRadius);

    drawOutlierCollection(g2, collection, barWidth, outlierRadius);

    double maximumAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, axisEdge) + averageRadius;
    double minimumAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, axisEdge) - averageRadius;

    if (collection.isHighFarOut()) {
        drawHighFarOut(averageRadius / 2.0, g2,
                xxMiddle, maximumAxisValue);
    }
    if (collection.isLowFarOut()) {
        drawLowFarOut(averageRadius / 2.0, g2,
                xxMiddle, minimumAxisValue);
    }
}

private OutlierListCollection createOutlierCollection(
        BoxAndWhiskerCategoryDataset dataset,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge axisEdge,
        int row,
        int column,
        List values,
        double xxMiddle,
        double outlierRadius) {

    List outliers = new ArrayList();
    OutlierListCollection collection = new OutlierListCollection();

    Number minimumOutlier = dataset.getMinOutlier(row, column);
    Number maximumOutlier = dataset.getMaxOutlier(row, column);
    Number minimumRegular = dataset.getMinRegularValue(row, column);
    Number maximumRegular = dataset.getMaxRegularValue(row, column);

    for (int i = 0; i < values.size(); i++) {
        double value = ((Number) values.get(i)).doubleValue();

        if (value > maximumOutlier.doubleValue()) {
            collection.setHighFarOut(true);
        }
        else if (value < minimumOutlier.doubleValue()) {
            collection.setLowFarOut(true);
        }
        else if (value > maximumRegular.doubleValue()
                || value < minimumRegular.doubleValue()) {
            double yy = rangeAxis.valueToJava2D(
                    value, dataArea, axisEdge);
            outliers.add(new Outlier(
                    xxMiddle, yy, outlierRadius));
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

private double toJava2D(Number value,
                        ValueAxis rangeAxis,
                        Rectangle2D dataArea,
                        RectangleEdge axisEdge) {

    return rangeAxis.valueToJava2D(
            value.doubleValue(), dataArea, axisEdge);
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