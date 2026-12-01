public void drawVerticalItem(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             CategoryDataset dataset,
                             int row,
                             int column) {

    BoxAndWhiskerCategoryDataset bawDataset = (BoxAndWhiskerCategoryDataset) dataset;

    double categoryWidth = calculateCategoryWidth(domainAxis, dataArea, plot, column);
    double xx = calculateXPosition(state, dataArea, categoryWidth, row, column);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    RectangleEdge location = plot.getRangeAxisEdge();
    drawBoxAndWhisker(g2, bawDataset, state, rangeAxis, dataArea, location, xx, row, column);
    drawMean(g2, bawDataset, state, rangeAxis, dataArea, location, xx, row, column);
    drawMedian(g2, bawDataset, state, rangeAxis, dataArea, location, xx, row, column);
    drawOutliers(g2, bawDataset, state, rangeAxis, dataArea, location, xx, row, column);

    collectEntityInfo(state, dataset, row, column, xx, state.getBarWidth());
}

private double calculateCategoryWidth(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column) {
    double categoryEnd = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryStart = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    return categoryEnd - categoryStart;
}

private double calculateXPosition(CategoryItemRendererState state, Rectangle2D dataArea, double categoryWidth, int row, int column) {
    double xx = categoryWidth * column;
    int seriesCount = getRowCount();
    int categoryCount = getColumnCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        double usedWidth = (state.getBarWidth() * seriesCount) + (seriesGap * (seriesCount - 1));
        double offset = (categoryWidth - usedWidth) / 2;
        xx += offset + (row * (state.getBarWidth() + seriesGap));
    } else {
        double offset = (categoryWidth - state.getBarWidth()) / 2;
        xx += offset;
    }
    return xx;
}

private void drawBoxAndWhisker(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, CategoryItemRendererState state,
                               ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, int row, int column) {
    Number yQ1 = dataset.getQ1Value(row, column);
    Number yQ3 = dataset.getQ3Value(row, column);
    Number yMax = dataset.getMaxRegularValue(row, column);
    Number yMin = dataset.getMinRegularValue(row, column);

    if (yQ1 != null && yQ3 != null && yMax != null && yMin != null) {
        double yyQ1 = rangeAxis.valueToJava2D(yQ1.doubleValue(), dataArea, location);
        double yyQ3 = rangeAxis.valueToJava2D(yQ3.doubleValue(), dataArea, location);
        double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
        double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
        double xxMid = xx + state.getBarWidth() / 2.0;

        g2.draw(new Line2D.Double(xxMid, yyMax, xxMid, yyQ3));
        g2.draw(new Line2D.Double(xx, yyMax, xx + state.getBarWidth(), yyMax));
        g2.draw(new Line2D.Double(xxMid, yyMin, xxMid, yyQ1));
        g2.draw(new Line2D.Double(xx, yyMin, xx + state.getBarWidth(), yyMin));

        Shape box = new Rectangle2D.Double(xx, Math.min(yyQ1, yyQ3), state.getBarWidth(), Math.abs(yyQ1 - yyQ3));
        if (this.fillBox) {
            g2.fill(box);
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(box);
    }
}

private void drawMean(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, CategoryItemRendererState state,
                      ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, int row, int column) {
    if (this.meanVisible) {
        Number yMean = dataset.getMeanValue(row, column);
        if (yMean != null) {
            double yyMean = rangeAxis.valueToJava2D(yMean.doubleValue(), dataArea, location);
            double radius = state.getBarWidth() / 4;
            if (yyMean > (dataArea.getMinY() - radius) && yyMean < (dataArea.getMaxY() + radius)) {
                Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx + radius, yyMean - radius, radius * 2, radius * 2);
                g2.fill(avgEllipse);
                g2.draw(avgEllipse);
            }
        }
    }
}

private void drawMedian(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, CategoryItemRendererState state,
                        ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, int row, int column) {
    if (this.medianVisible) {
        Number yMedian = dataset.getMedianValue(row, column);
        if (yMedian != null) {
            double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
            g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
        }
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, CategoryItemRendererState state,
                          ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, int row, int column) {
    double oRadius = state.getBarWidth() / 3;
    List<Outlier> outliers = new ArrayList<>();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    List<?> yOutliers = dataset.getOutliers(row, column);
    if (yOutliers != null) {
        for (Object obj : yOutliers) {
            double outlier = ((Number) obj).doubleValue();
            processOutlier(outlier, dataset, rangeAxis, dataArea, location, xx, oRadius, outliers, row, column);
        }

        for (Outlier outlier : outliers) {
            outlierListCollection.add(outlier);
        }

        drawOutlierIndicators(g2, outlierListCollection, state, xx, rangeAxis, dataArea, location, oRadius);
    }
}

private void processOutlier(double outlier, BoxAndWhiskerCategoryDataset dataset, ValueAxis rangeAxis,
                            Rectangle2D dataArea, RectangleEdge location, double xx, double oRadius,
                            List<Outlier> outliers, int row, int column) {
    Number minOutlier = dataset.getMinOutlier(row, column);
    Number maxOutlier = dataset.getMaxOutlier(row, column);
    Number minRegular = dataset.getMinRegularValue(row, column);
    Number maxRegular = dataset.getMaxRegularValue(row, column);

    if (outlier > maxOutlier.doubleValue() || outlier < minOutlier.doubleValue()) {
        return; // Far outliers are handled separately
    }

    if (outlier > maxRegular.doubleValue() || outlier < minRegular.doubleValue()) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx + oRadius, yyOutlier, oRadius));
    }
}

private void drawOutlierIndicators(Graphics2D g2, OutlierListCollection outlierListCollection,
                                   CategoryItemRendererState state, double xx, ValueAxis rangeAxis,
                                   Rectangle2D dataArea, RectangleEdge location, double oRadius) {
    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, state.getBarWidth(), oRadius, g2);
        } else {
            drawEllipse(point, oRadius, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(oRadius / 2.0, g2, xx + state.getBarWidth() / 2.0,
                rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location));
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(oRadius / 2.0, g2, xx + state.getBarWidth() / 2.0,
                rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location));
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double xx, double barWidth) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            Shape box = new Rectangle2D.Double(xx, 0, barWidth, 0); // Placeholder for actual box
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}