public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    if (!isSeriesVisible(row) || isDataValueNull(dataset, row, column)) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double value = calculateValue(dataset, row, column, state);
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);
    double[] baseValues = calculateBaseValues(dataset, row, column, state);
    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value);
    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, plot, value, baseValues);
    Rectangle2D bar = calculateBar(orientation, barW0, translatedValues, state);

    if (pass == 0) {
        drawBarShadow(g2, row, column, bar, barBase, baseValues, value);
    } else if (pass == 1) {
        drawBarAndAddEntity(g2, row, column, bar, barBase, state, dataset);
    } else if (pass == 2) {
        drawItemLabel(g2, dataset, row, column, plot, bar, value);
    }
}
// rest of the code remains the same