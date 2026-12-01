public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_OFF);

    try {
        Number[] xNumbers = data.getXValues();
        Number[] yNumbers = data.getYValues();
        Number[] zNumbers = data.getZValues();
        int itemCount = xNumbers.length;

        double[] xValues = new double[itemCount];
        double[] yValues = new double[itemCount];
        int item;

        for (item = 0; item < itemCount; item++) {
            xValues[item] = xNumbers[item].doubleValue();
            yValues[item] = yNumbers[item].doubleValue();
        }

        int[] columnByItem = data.indexX();
        int[] columnStarts = data.getXIndices();
        int lastColumn = columnByItem[itemCount - 1];

        boolean horizontalInverted = horizontalAxis instanceof NumberAxis
                && ((NumberAxis) horizontalAxis).isInverted();
        boolean verticalInverted =
                ((NumberAxis) verticalAxis).isInverted();

        Rectangle2D.Double cell = new Rectangle2D.Double();
        ContourToolTipGenerator generator = getToolTipGenerator();

        for (item = 0; item < itemCount; item++) {
            int column = columnByItem[item];
            double centerX = horizontalAxis.valueToJava2D(
                    xValues[item], dataArea, RectangleEdge.BOTTOM);
            double previousHalfWidth = 0.0;
            double nextHalfWidth = 0.0;

            if (column > 0) {
                double previousX = horizontalAxis.valueToJava2D(
                        xValues[columnStarts[column - 1]], dataArea,
                        RectangleEdge.BOTTOM);
                previousHalfWidth = Math.abs(0.5 * (centerX - previousX));
            }
            if (column < lastColumn) {
                double nextX = horizontalAxis.valueToJava2D(
                        xValues[columnStarts[column + 1]], dataArea,
                        RectangleEdge.BOTTOM);
                nextHalfWidth = Math.abs(0.5 * (centerX - nextX));
            }

            double cellX = centerX - (horizontalInverted
                    ? nextHalfWidth : previousHalfWidth);
            double cellWidth = previousHalfWidth + nextHalfWidth;

            boolean firstInColumn = columnStarts[column] == item;
            boolean lastInColumn =
                    (column < columnStarts.length - 1
                    && columnStarts[column + 1] - 1 == item)
                    || item == itemCount - 1;

            double centerY = verticalAxis.valueToJava2D(
                    yValues[item], dataArea, RectangleEdge.LEFT);
            double previousHalfHeight = 0.0;
            double nextHalfHeight = 0.0;

            if (firstInColumn) {
                if (item + 1 == itemCount) {
                    continue;
                }
                double nextY = verticalAxis.valueToJava2D(
                        yValues[item + 1], dataArea, RectangleEdge.LEFT);
                nextHalfHeight = Math.abs(0.5 * (centerY - nextY));
            }
            else if (lastInColumn) {
                double previousY = verticalAxis.valueToJava2D(
                        yValues[item - 1], dataArea, RectangleEdge.LEFT);
                previousHalfHeight = Math.abs(
                        0.5 * (centerY - previousY));
            }
            else {
                double previousY = verticalAxis.valueToJava2D(
                        yValues[item - 1], dataArea, RectangleEdge.LEFT);
                double nextY = verticalAxis.valueToJava2D(
                        yValues[item + 1], dataArea, RectangleEdge.LEFT);
                previousHalfHeight = Math.abs(
                        0.5 * (centerY - previousY));
                nextHalfHeight = Math.abs(0.5 * (centerY - nextY));
            }

            double cellY = centerY - (verticalInverted
                    ? previousHalfHeight : nextHalfHeight);
            double cellHeight = previousHalfHeight + nextHalfHeight;
            cell.setRect(cellX, cellY, cellWidth, cellHeight);

            Paint cellPaint = this.missingPaint;
            if (zNumbers[item] != null) {
                cellPaint = colorBar.getPaint(
                        zNumbers[item].doubleValue());
            }
            if (cellPaint != null) {
                g2.setPaint(cellPaint);
                g2.fill(cell);
            }

            if (entities != null) {
                String toolTip = "";
                if (generator != null) {
                    toolTip = generator.generateToolTip(data, item);
                }

                ContourEntity entity = new ContourEntity(
                        (Rectangle2D.Double) cell.clone(), toolTip, null);
                entity.setIndex(item);
                entities.add(entity);
            }

            if (plot.isDomainCrosshairLockedOnData()) {
                if (plot.isRangeCrosshairLockedOnData()) {
                    crosshairState.updateCrosshairPoint(
                            xValues[item], yValues[item], cellX, cellY,
                            PlotOrientation.VERTICAL);
                }
                else {
                    crosshairState.updateCrosshairX(cellX);
                }
            }
            else if (plot.isRangeCrosshairLockedOnData()) {
                crosshairState.updateCrosshairY(cellY);
            }
        }
    }
    finally {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
    }
}