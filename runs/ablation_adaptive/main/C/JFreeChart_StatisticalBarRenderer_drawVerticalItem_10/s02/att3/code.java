private void drawStandardDeviationLines(Graphics2D g2, int row, int column, StatisticalCategoryDataset dataset, RectangleEdge yAxisLocation, Rectangle2D dataArea, double rectX, double rectWidth, ValueAxis rangeAxis) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        Number meanValue = dataset.getMeanValue(row, column);
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);

        if (this.errorIndicatorPaint != null) {
            g2.setPaint(this.errorIndicatorPaint);
        } else {
            g2.setPaint(getItemOutlinePaint(row, column));
        }
        if (this.errorIndicatorStroke != null) {
            g2.setStroke(this.errorIndicatorStroke);
        } else {
            g2.setStroke(getItemOutlineStroke(row, column));
        }

        drawLine(g2, rectX + rectWidth / 2.0d, lowVal, rectX + rectWidth / 2.0d, highVal);
        drawLine(g2, rectX + rectWidth / 2.0d - 5.0d, highVal, rectX + rectWidth / 2.0d + 5.0d, highVal);
        drawLine(g2, rectX + rectWidth / 2.0d - 5.0d, lowVal, rectX + rectWidth / 2.0d + 5.0d, lowVal);
    }
}