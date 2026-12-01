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

    double categoryStart = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryWidth = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - categoryStart;
    double xx = calculateBoxStart(categoryStart, categoryWidth, state, row, getRowCount(), getColumnCount(), dataArea);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    RectangleEdge location = plot.getRangeAxisEdge();
    drawBoxAndWhiskers(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);

    g2.setPaint(this.artifactPaint);
    drawMean(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);
    drawMedian(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);

    drawOutliers(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);

    collectEntityInfo(state, dataset, row, column, xx, state.getBarWidth());
}

private double calculateBoxStart(double categoryStart, double categoryWidth, CategoryItemRendererState state, int row, int seriesCount, int categoryCount, Rectangle2D dataArea) {
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        double usedWidth = (state.getBarWidth() * seriesCount) + (seriesGap * (seriesCount - 1));
        return categoryStart + (categoryWidth - usedWidth) / 2 + (row * (state.getBarWidth() + seriesGap));
    } else {
        return categoryStart + (categoryWidth - state.getBarWidth()) / 2;
    }
}

private void drawBoxAndWhiskers(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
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

private void drawMean(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    if (!this.meanVisible) return;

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

private void drawMedian(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    if (!this.medianVisible) return;

    Number yMedian = dataset.getMedianValue(row, column);
    if (yMedian != null) {
        double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
        g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    double oRadius = state.getBarWidth() / 3;
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    List yOutliers = dataset.getOutliers(row, column);
    if (yOutliers != null) {
        for (Object obj : yOutliers) {
            double outlier = ((Number) obj).doubleValue();
            processOutlier(dataset, rangeAxis, dataArea, location, xx, oRadius, row, column, outlier, outliers, outlierListCollection);
        }

        for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
            OutlierList list = (OutlierList) iterator.next();
            Outlier outlier = list.getAveragedOutlier();
            Point2D point = outlier.getPoint();

            if (list.isMultiple()) {
                drawMultipleEllipse(point, state.getBarWidth(), oRadius, g2);
            } else {
                drawEllipse(point, oRadius, g2);
            }
        }

        if (outlierListCollection.isHighFarOut()) {
            drawHighFarOut(oRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + oRadius);
        }

        if (outlierListCollection.isLowFarOut()) {
            drawLowFarOut(oRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - oRadius);
        }
    }
}

private void processOutlier(BoxAndWhiskerCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double oRadius, int row, int column, double outlier, List outliers, OutlierListCollection outlierListCollection) {
    Number minOutlier = dataset.getMinOutlier(row, column);
    Number maxOutlier = dataset.getMaxOutlier(row, column);
    Number minRegular = dataset.getMinRegularValue(row, column);
    Number maxRegular = dataset.getMaxRegularValue(row, column);

    if (outlier > maxOutlier.doubleValue()) {
        outlierListCollection.setHighFarOut(true);
    } else if (outlier < minOutlier.doubleValue()) {
        outlierListCollection.setLowFarOut(true);
    } else if (outlier > maxRegular.doubleValue() || outlier < minRegular.doubleValue()) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx + oRadius, yyOutlier, oRadius));
    }
    Collections.sort(outliers);
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double xx, double barWidth) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            Shape box = new Rectangle2D.Double(xx, 0, barWidth, 0); // Placeholder for actual box dimensions
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}