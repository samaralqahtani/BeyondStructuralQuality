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
    double x = calculateItemX(state, dataArea, plot, domainAxis, row, column);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    Shape box = drawBoxAndWhiskers(
            g2, boxDataset, rangeAxis, rangeAxisEdge, dataArea,
            row, column, x, barWidth);

    g2.setPaint(this.artifactPaint);

    double averageRadius = drawMean(
            g2, boxDataset, rangeAxis, rangeAxisEdge, dataArea,
            row, column, x, barWidth);

    drawMedian(
            g2, boxDataset, rangeAxis, rangeAxisEdge, dataArea,
            row, column, x, barWidth);

    g2.setPaint(itemPaint);
    drawOutliers(
            g2, boxDataset, rangeAxis, rangeAxisEdge, dataArea,
            row, column, x, barWidth, averageRadius);

    addEntityIfRequired(state, dataset, row, column, box);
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
                                 BoxAndWhiskerCategoryDataset dataset,
                                 ValueAxis rangeAxis,
                                 RectangleEdge rangeAxisEdge,
                                 Rectangle2D dataArea,
                                 int row,
                                 int column,
                                 double x,
                                 double barWidth) {

    Number q1 = dataset.getQ1Value(row, column);
    Number q3 = dataset.getQ3Value(row, column);
    Number maxRegular = dataset.getMaxRegularValue(row, column);
    Number minRegular = dataset.getMinRegularValue(row, column);

    if (q1 == null || q3 == null || maxRegular == null || minRegular == null) {
        return null;
    }

    double yQ1 = toJava2D(q1, rangeAxis, dataArea, rangeAxisEdge);
    double yQ3 = toJava2D(q3, rangeAxis, dataArea, rangeAxisEdge);
    double yMax = toJava2D(maxRegular, rangeAxis, dataArea, rangeAxisEdge);
    double yMin = toJava2D(minRegular, rangeAxis, dataArea, rangeAxisEdge);
    double midpoint = x + barWidth / 2.0;

    drawWhisker(g2, midpoint, yMax, yQ3, x, barWidth);
    drawWhisker(g2, midpoint, yMin, yQ1, x, barWidth);

    Rectangle2D box = new Rectangle2D.Double(
            x, Math.min(yQ1, yQ3), barWidth, Math.abs(yQ1 - yQ3));

    if (this.fillBox) {
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(box);

    return box;
}

private void drawWhisker(Graphics2D g2,
                         double midpoint,
                         double outerY,
                         double innerY,
                         double x,
                         double barWidth) {
    g2.draw(new Line2D.Double(midpoint, outerY, midpoint, innerY));
    g2.draw(new Line2D.Double(x, outerY, x + barWidth, outerY));
}

private double drawMean(Graphics2D g2,
                        BoxAndWhiskerCategoryDataset dataset,
                        ValueAxis rangeAxis,
                        RectangleEdge rangeAxisEdge,
                        Rectangle2D dataArea,
                        int row,
                        int column,
                        double x,
                        double barWidth) {

    if (!this.meanVisible) {
        return 0.0;
    }

    Number mean = dataset.getMeanValue(row, column);
    if (mean == null) {
        return 0.0;
    }

    double radius = barWidth / 4.0;
    double y = toJava2D(mean, rangeAxis, dataArea, rangeAxisEdge);

    if (y > dataArea.getMinY() - radius
            && y < dataArea.getMaxY() + radius) {
        Ellipse2D marker = new Ellipse2D.Double(
                x + radius, y - radius, radius * 2.0, radius * 2.0);
        g2.fill(marker);
        g2.draw(marker);
    }

    return radius;
}

private void drawMedian(Graphics2D g2,
                        BoxAndWhiskerCategoryDataset dataset,
                        ValueAxis rangeAxis,
                        RectangleEdge rangeAxisEdge,
                        Rectangle2D dataArea,
                        int row,
                        int column,
                        double x,
                        double barWidth) {

    if (!this.medianVisible) {
        return;
    }

    Number median = dataset.getMedianValue(row, column);
    if (median == null) {
        return;
    }

    double y = toJava2D(median, rangeAxis, dataArea, rangeAxisEdge);
    g2.draw(new Line2D.Double(x, y, x + barWidth, y));
}

private void drawOutliers(Graphics2D g2,
                          BoxAndWhiskerCategoryDataset dataset,
                          ValueAxis rangeAxis,
                          RectangleEdge rangeAxisEdge,
                          Rectangle2D dataArea,
                          int row,
                          int column,
                          double x,
                          double barWidth,
                          double averageRadius) {

    List yOutliers = dataset.getOutliers(row, column);
    if (yOutliers == null || yOutliers.isEmpty()) {
        return;
    }

    Number minOutlier = dataset.getMinOutlier(row, column);
    Number maxOutlier = dataset.getMaxOutlier(row, column);
    Number minRegular = dataset.getMinRegularValue(row, column);
    Number maxRegular = dataset.getMaxRegularValue(row, column);

    double outlierRadius = barWidth / 3.0;
    double midpoint = x + barWidth / 2.0;
    List outliers = new ArrayList();
    OutlierListCollection collection = new OutlierListCollection();

    for (Iterator iterator = yOutliers.iterator(); iterator.hasNext();) {
        double value = ((Number) iterator.next()).doubleValue();

        if (value > maxOutlier.doubleValue()) {
            collection.setHighFarOut(true);
        } else if (value < minOutlier.doubleValue()) {
            collection.setLowFarOut(true);
        } else if (value > maxRegular.doubleValue()
                || value < minRegular.doubleValue()) {
            double y = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(midpoint, y, outlierRadius));
        }
    }

    Collections.sort(outliers);

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        collection.add((Outlier) iterator.next());
    }

    drawOutlierMarkers(g2, collection, barWidth, outlierRadius);
    drawFarOutMarkers(
            g2, collection, rangeAxis, rangeAxisEdge, dataArea,
            midpoint, averageRadius);
}

private void drawOutlierMarkers(Graphics2D g2,
                                OutlierListCollection collection,
                                double barWidth,
                                double outlierRadius) {

    for (Iterator iterator = collection.iterator(); iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, barWidth, outlierRadius, g2);
        } else {
            drawEllipse(point, outlierRadius, g2);
        }
    }
}

private void drawFarOutMarkers(Graphics2D g2,
                               OutlierListCollection collection,
                               ValueAxis rangeAxis,
                               RectangleEdge rangeAxisEdge,
                               Rectangle2D dataArea,
                               double midpoint,
                               double averageRadius) {

    double maxAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double minAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;
    double markerRadius = averageRadius / 2.0;

    if (collection.isHighFarOut()) {
        drawHighFarOut(markerRadius, g2, midpoint, maxAxisValue);
    }

    if (collection.isLowFarOut()) {
        drawLowFarOut(markerRadius, g2, midpoint, minAxisValue);
    }
}

private double toJava2D(Number value,
                        ValueAxis rangeAxis,
                        Rectangle2D dataArea,
                        RectangleEdge rangeAxisEdge) {
    return rangeAxis.valueToJava2D(
            value.doubleValue(), dataArea, rangeAxisEdge);
}

private void addEntityIfRequired(CategoryItemRendererState state,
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