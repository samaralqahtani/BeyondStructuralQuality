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

    if (!isSeriesVisible(row)) {
        return;
    }

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = calculateValue(dataset, row, column, state);
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);

    double base = getBase();
    double positiveBase = calculateBase(dataset, row, column, base, state, true);
    double negativeBase = calculateBase(dataset, row, column, base, state, false);

    RectangleEdge barBase = calculateBarBase(value, rangeAxis, plot.getOrientation());

    double translatedBase = calculateTranslatedBase(value, rangeAxis, dataArea, plot.getRangeAxisEdge(), positiveBase, negativeBase);
    double translatedValue = calculateTranslatedValue(value, rangeAxis, dataArea, plot.getRangeAxisEdge(), positiveBase, negativeBase);

    Rectangle2D bar = calculateBar(plot.getOrientation(), Math.min(translatedBase, translatedValue), barW0, Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength()), state);

    BarPainter painter = getBarPainter();
    if (pass == 0) {
        if (getShadowsVisible()) {
            boolean pegToBase = isBaseIncluded(value, positiveBase, negativeBase);
            painter.paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
        }
    } else if (pass == 1) {
        painter.paintBar(g2, this, row, column, bar, barBase);
        addEntity(state, dataset, row, column, bar);
    } else if (pass == 2) {
        drawItemLabel(g2, dataset, row, column, plot, bar, value < 0.0);
    }
}