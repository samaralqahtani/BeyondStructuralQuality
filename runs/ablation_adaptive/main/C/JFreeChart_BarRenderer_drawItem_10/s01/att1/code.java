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

    if (!isDrawable(state, row, dataset)) {
        return;
    }

    final double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;  // the bar is not visible
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    double barL0Adj = 0.0;
    RectangleEdge barBase = calculateBarBase(orientation, value, rangeAxis.isInverted());

    double barL0Adj = calculateBarL0Adj(barLengthAdj, orientation, value, rangeAxis.isInverted());
    Rectangle2D bar = createBarRectangle(orientation, barL0, barL0Adj, barW0, barLength, barLengthAdj, state);

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase,
                true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row,
            column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }

    // submit the current data point as a crosshair candidate
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, barL0, orientation);

    // add an item entity, if this information is being collected
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }

}

private boolean isDrawable(CategoryItemRendererState state, int row, CategoryDataset dataset) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return false;
    }
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return false;
    }
    return true;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value, boolean inverted) {
    RectangleEdge barBase;
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (value >= this.base && inverted || value < this.base && !inverted) {
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if (value >= this.base && !inverted || value < this.base && inverted) {
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }
    return barBase;
}

private double calculateBarL0Adj(double barLengthAdj, PlotOrientation orientation, double value, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (value >= this.base && inverted || value < this.base && !inverted) {
            return barLengthAdj;
        }
    } else {
        if (value >= this.base && !inverted || value < this.base && inverted) {
            return barLengthAdj;
        }
    }
    return 0.0;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barL0, double barL0Adj, double barW0, double barLength, double barLengthAdj, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0, barLength + barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj, state.getBarWidth(), barLength + barLengthAdj);
    }
}