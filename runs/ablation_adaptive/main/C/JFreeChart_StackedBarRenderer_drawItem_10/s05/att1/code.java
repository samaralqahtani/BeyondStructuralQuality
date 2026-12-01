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

        double value = calculateValue(dataset, row, column, state);
        double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);

        double positiveBase = getBase();
        double negativeBase = positiveBase;

        positiveBase = calculatePositiveBase(dataset, row, column, positiveBase, state);
        negativeBase = calculateNegativeBase(dataset, row, column, negativeBase, state);

        RectangleEdge barBase = calculateBarBase(positive, rangeAxis, orientation);

        double translatedBase;
        double translatedValue;
        RectangleEdge location = plot.getRangeAxisEdge();

        translatedBase = calculateTranslatedBase(positive, rangeAxis, dataArea, location, positiveBase, negativeBase);
        translatedValue = calculateTranslatedValue(positive, rangeAxis, dataArea, location, positiveBase, negativeBase, value);

        double barL0 = Math.min(translatedBase, translatedValue);
        double barLength = Math.max(Math.abs(translatedValue - translatedBase),
                getMinimumBarLength());

        Rectangle2D bar = calculateBar(orientation, barL0, barW0, barLength, state);

        if (pass == 0) {
            drawBarShadow(g2, positive, positiveBase, negativeBase, bar, barBase);
        }
        else if (pass == 1) {
            drawBar(g2, row, column, bar, barBase, state, dataset);
        }
        else if (pass == 2) {
            drawItemLabel(g2, dataset, row, column, plot, bar, value);
        }
    }