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

    // nothing is drawn for null values...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Comparable group = this.seriesToGroupMap.getGroup(dataset.getRowKey(row));
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);

    double[] bases = calculateStackBases(dataset, row, column, group);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

    RectangleEdge barBase = determineBarBase(orientation, value, rangeAxis.isInverted());
    double[] barCoords = calculateBarCoordinates(rangeAxis, dataArea, plot, value, positiveBase, negativeBase);
    double barL0 = barCoords[0];
    double barLength = barCoords[1];

    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, barLength, state.getBarWidth());
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    handleItemLabels(g2, dataset, row, column, plot, value, bar);
    handleEntityCollection(state, dataset, row, column, bar);
}

private double[] calculateStackBases(CategoryDataset dataset, int row, int column, Comparable group) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < row; i++) {
        if (group.equals(this.seriesToGroupMap.getGroup(dataset.getRowKey(i)))) {
            Number v = dataset.getValue(i, column);
            if (v != null) {
                double d = v.doubleValue();
                if (d > 0) {
                    positiveBase += d;
                } else {
                    negativeBase += d;
                }
            }
        }
    }
    
    return new double[] { positiveBase, negativeBase };
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, boolean inverted) {
    boolean positive = (value > 0.0);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private double[] calculateBarCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                        CategoryPlot plot, double value, 
                                        double positiveBase, double negativeBase) {
    RectangleEdge location = rangeAxis.getRangeType() != null ? 
        plot.getRangeAxis().getAxisEdge() : RectangleEdge.BOTTOM;
    double translatedBase;
    double translatedValue;
    
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    
    return new double[] { barL0, barLength };
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, 
                                     double barL0, double barLength, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void handleItemLabels(Graphics2D g2, CategoryDataset dataset, int row, int column,
                            CategoryPlot plot, double value, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void handleEntityCollection(CategoryItemRendererState state, CategoryDataset dataset,
                                  int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}