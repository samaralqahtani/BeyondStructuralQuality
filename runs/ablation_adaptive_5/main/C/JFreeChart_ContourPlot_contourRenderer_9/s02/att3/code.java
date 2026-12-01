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
        Number[] xValues = data.getXValues();
        Number[] yValues = data.getYValues();
        Number[] zValues = data.getZValues();
        int[] itemColumns = data.indexX();
        int[] columnStarts = data.getXIndices();

        boolean horizontalInverted = horizontalAxis instanceof NumberAxis
                && ((NumberAxis) horizontalAxis).isInverted();
        boolean verticalInverted
                = ((NumberAxis) verticalAxis).isInverted();
        int lastColumn = itemColumns[itemColumns.length - 1];

        for (int item = 0; item < xValues.length; item++) {
            int column = itemColumns[item];
            int columnStart = columnStarts[column];
            int columnEnd = yValues.length - 1;
            if (column < columnStarts.length - 1) {
                columnEnd = columnStarts[column + 1] - 1;
            }

            double x = xValues[item].doubleValue();
            double translatedX = horizontalAxis.valueToJava2D(
                    x, dataArea, RectangleEdge.BOTTOM);
            double previousX = translatedX;
            double nextX = translatedX;

            if (column > 0) {
                previousX = horizontalAxis.valueToJava2D(
                        xValues[columnStarts[column - 1]].doubleValue(),
                        dataArea, RectangleEdge.BOTTOM);
            }
            if (column < lastColumn) {
                nextX = horizontalAxis.valueToJava2D(
                        xValues[columnStarts[column + 1]].doubleValue(),
                        dataArea, RectangleEdge.BOTTOM);
            }

            double previousHalfWidth
                    = Math.abs(0.5 * (translatedX - previousX));
            double nextHalfWidth
                    = Math.abs(0.5 * (translatedX - nextX));
            double cellX = translatedX
                    - (horizontalInverted
                            ? nextHalfWidth : previousHalfWidth);
            double cellWidth = previousHalfWidth + nextHalfWidth;

            double y = yValues[item].doubleValue();
            double translatedY = verticalAxis.valueToJava2D(
                    y, dataArea, RectangleEdge.LEFT);
            double previousY = translatedY;
            double nextY = translatedY;

            if (item > columnStart) {
                previousY = verticalAxis.valueToJava2D(
                        yValues[item - 1].doubleValue(),
                        dataArea, RectangleEdge.LEFT);
            }
            if (item < columnEnd) {
                nextY = verticalAxis.valueToJava2D(
                        yValues[item + 1].doubleValue(),
                        dataArea, RectangleEdge.LEFT);
            }

            double previousHalfHeight
                    = Math.abs(0.5 * (translatedY - previousY));
            double nextHalfHeight
                    = Math.abs(0.5 * (translatedY - nextY));
            double cellY = translatedY
                    - (verticalInverted
                            ? previousHalfHeight : nextHalfHeight);
            double cellHeight = previousHalfHeight + nextHalfHeight;

            Rectangle2D.Double cell = new Rectangle2D.Double(
                    cellX, cellY, cellWidth, cellHeight);

            Paint paint = this.missingPaint;
            if (zValues[item] != null) {
                paint = colorBar.getPaint(zValues[item].doubleValue());
            }
            if (paint != null) {
                g2.setPaint(paint);
                g2.fill(cell);
            }

            if (entities != null) {
                String toolTip = "";
                if (this.toolTipGenerator != null) {
                    toolTip = this.toolTipGenerator.generateToolTip(
                            data, item);
                }

                ContourEntity entity = new ContourEntity(
                        (Rectangle2D.Double) cell.clone(), toolTip, null);
                entity.setIndex(item);
                entities.add(entity);
            }

            if (plot.isDomainCrosshairLockedOnData()) {
                if (plot.isRangeCrosshairLockedOnData()) {
                    crosshairState.updateCrosshairPoint(
                            x, y, cellX, cellY, PlotOrientation.VERTICAL);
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