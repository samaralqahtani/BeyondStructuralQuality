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

    // nothing is drawn for null values...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    double total = 0.0;  // only needed if calculating percentages
    if (this.renderAsPercentages) {
        total = DataUtilities.calculateColumnTotal(dataset, column,
                state.getVisibleSeriesArray());
        value = value / total;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, domainAxis, column, dataArea, state);

    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                d = d / total;
            }
            if (d > 0) {
                positiveBase = positiveBase + d;
            }
            else {
                negativeBase = negativeBase + d;
            }
        }
    }

    double translatedBase;
    double translatedValue;
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase = determineBarBase(orientation, positive, inverted);
    
    RectangleEdge location = plot.getRangeAxisEdge();
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea,
                location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value,
                dataArea, location);
    }
    else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea,
                location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value,
                dataArea, location);
    }
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase),
            getMinimumBarLength());

    Rectangle2D bar = createBarRectangle(orientation, barL0, barW0, barLength, state);
    
    if (pass == 0) {
        handlePass0(g2, state, row, column, bar, barBase, positiveBase, negativeBase, positive);
    }
    else if (pass == 1) {
        handlePass1(g2, state, dataset, row, column, bar);
    }
    else if (pass == 2) {
        handlePass2(g2, state, dataset, row, column, plot, bar, value);
    }
}

private double calculateBarW0(CategoryPlot plot, CategoryAxis domainAxis, int column,
                              Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge())
            - state.getBarWidth() / 2.0;
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean positive, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        }
        else {
            return RectangleEdge.LEFT;
        }
    }
    else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        }
        else {
            return RectangleEdge.TOP;
        }
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barL0, double barW0,
                                       double barLength, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength,
                state.getBarWidth());
    }
    else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(),
                barLength);
    }
}

private void handlePass0(Graphics2D g2, CategoryItemRendererState state, int row, int column,
                         Rectangle2D bar, RectangleEdge barBase, double positiveBase, 
                         double negativeBase, boolean positive) {
    if (getShadowsVisible()) {
        boolean pegToBase = (positive && (positiveBase == getBase()))
                || (!positive && (negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, pegToBase);
    }
}

private void handlePass1(Graphics2D g2, CategoryItemRendererState state, 
                         CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    getBarPainter().paintBar(g2, this, row, column, bar, RectangleEdge.BOTTOM);

    // add an item entity, if this information is being collected
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void handlePass2(Graphics2D g2, CategoryItemRendererState state, 
                         CategoryDataset dataset, int row, int column, 
                         CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row,
            column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }
}