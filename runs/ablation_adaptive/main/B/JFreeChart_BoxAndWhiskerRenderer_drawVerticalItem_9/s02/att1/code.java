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

    double xx = calculateXX(domainAxis, dataArea, plot, column, getColumnCount());
    double yyAverage = 0.0;

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);

    double aRadius = 0;                 // average radius

    RectangleEdge location = plot.getRangeAxisEdge();

    Shape box = drawBoxAndWhisker(bawDataset, row, column, g2, rangeAxis, dataArea, location, xx, state);

    g2.setPaint(this.artifactPaint);

    // draw mean - SPECIAL AIMS REQUIREMENT...
    if (this.meanVisible) {
        drawMean(bawDataset, row, column, g2, rangeAxis, dataArea, location, xx, state, aRadius, yyAverage);
    }

    // draw median...
    if (this.medianVisible) {
        drawMedian(bawDataset, row, column, g2, rangeAxis, dataArea, location, xx, state);
    }

    // draw yOutliers...
    double maxAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    g2.setPaint(itemPaint);

    // draw outliers
    double oRadius = state.getBarWidth() / 3;    // outlier radius
    OutlierListCollection outlierListCollection = getOutlierListCollection(bawDataset, row, column, rangeAxis, dataArea, location, xx, state, oRadius);

    drawOutliers(g2, state, oRadius, outlierListCollection);

    // draw farout indicators
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, minAxisValue);
    }

    // collect entity and tool tip information...
    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}