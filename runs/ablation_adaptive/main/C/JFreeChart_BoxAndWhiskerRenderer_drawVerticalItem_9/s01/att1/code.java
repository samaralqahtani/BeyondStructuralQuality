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

    double categoryStart = calculateCategoryStart(domainAxis, dataArea, plot, column);
    double xx = adjustBoxPosition(categoryStart, state, dataArea, row);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);

    double aRadius = 0;                 // average radius
    RectangleEdge location = plot.getRangeAxisEdge();

    Shape box = drawBoxAndWhisker(bawDataset, g2, dataArea, location, xx, state, row, column);

    g2.setPaint(this.artifactPaint);

    // draw mean - SPECIAL AIMS REQUIREMENT...
    if (this.meanVisible) {
        drawMeanMarker(bawDataset, g2, dataArea, location, xx, state, row, column);
    }

    // draw median...
    if (this.medianVisible) {
        drawMedianMarker(bawDataset, g2, dataArea, location, xx, state, row, column);
    }

    // draw yOutliers...
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    g2.setPaint(itemPaint);

    // draw outliers
    double oRadius = state.getBarWidth() / 3;    // outlier radius
    OutlierListCollection outlierListCollection = createOutlierListCollection(bawDataset, dataArea, location, xx, state, row, column, oRadius);
    drawOutliers(g2, outlierListCollection, state.getBarWidth(), oRadius);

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