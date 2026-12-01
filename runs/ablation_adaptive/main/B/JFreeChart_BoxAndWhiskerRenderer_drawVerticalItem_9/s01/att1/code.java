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

    double xx = calculateXX(dataArea, plot, domainAxis, column, state);
    double aRadius = 0;

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));

    RectangleEdge location = plot.getRangeAxisEdge();

    Shape box = drawBox(g2, location, bawDataset, row, column, xx, state);
    g2.setPaint(this.artifactPaint);

    if (this.meanVisible) {
        drawMean(g2, location, bawDataset, row, column, xx, state, aRadius, dataArea);
    }

    if (this.medianVisible) {
        drawMedian(g2, location, bawDataset, row, column, xx, state);
    }

    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    g2.setPaint(getItemPaint(row, column));

    OutlierListCollection outlierListCollection = createOutlierListCollection();

    addOutliers(state, xx, outlierListCollection, bawDataset, row, column, maxAxisValue, dataArea, location);

    drawOutliers(g2, state, xx, outlierListCollection, maxAxisValue, minAxisValue, aRadius);

    // collect entity and tool tip information...
    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}