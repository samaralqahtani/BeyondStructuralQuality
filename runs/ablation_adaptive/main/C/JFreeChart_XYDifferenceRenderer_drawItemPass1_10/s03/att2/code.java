private void drawLine(Graphics2D graphics, int series, int item, PlotOrientation orientation, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, double x1, double y1) {
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, (item - 1)), dataArea, domainAxisLocation);
    double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, (item - 1)), dataArea, rangeAxisLocation);

    Line2D line = null;
    if (PlotOrientation.HORIZONTAL == orientation) {
        line = new Line2D.Double(y1, x1, y2, x2);
    } else if (PlotOrientation.VERTICAL == orientation) {
        line = new Line2D.Double(x1, y1, x2, y2);
    }

    if ((line != null) && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}