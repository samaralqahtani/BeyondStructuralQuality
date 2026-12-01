private void drawLineIfIntersects(Graphics2D graphics, int series, int item, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, PlotOrientation orientation, double x1, double y1, XYDataset dataset) {
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, (item - 1)), dataArea, domainAxisLocation);
    double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, (item - 1)), dataArea, rangeAxisLocation);

    Line2D line = createLine(orientation, x1, y1, x2, y2);
    if (line != null && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}