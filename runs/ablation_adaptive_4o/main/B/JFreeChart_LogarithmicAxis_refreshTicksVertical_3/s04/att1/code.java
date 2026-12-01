protected List refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new java.util.ArrayList();

    double lowerBoundVal = getAdjustedLowerBound();
    double upperBoundVal = getRange().getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    adjustSinglePowerTick(lowerBoundVal, iBegCount, iEndCount);

    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            double tickVal = calculateTickValue(i, j);
            String tickLabel = createTickLabel(i, j, tickVal);

            if (tickVal > upperBoundVal) {
                return ticks;
            }

            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createNumberTick(tickVal, tickLabel, edge));
            }
        }
    }
    return ticks;
}

private double getAdjustedLowerBound() {
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private void adjustSinglePowerTick(double lowerBoundVal, int iBegCount, int iEndCount) {
    if (iBegCount == iEndCount && iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        iBegCount--;
    }
}

private double calculateTickValue(int i, int j) {
    if (this.smallLogFlag) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                        : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private String createTickLabel(int i, int j, double tickVal) {
    if (j == 0) {
        if (this.smallLogFlag) {
            return createSmallLogTickLabel(i, tickVal);
        } else {
            return createStandardTickLabel(i, tickVal);
        }
    }
    return "";
}

private String createSmallLogTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return formatTickValue(i, tickVal);
    }
}

private String createStandardTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "10^" + Math.abs(i);
    } else if (this.expTickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "1e" + Math.abs(i);
    } else {
        return formatTickValue(i, tickVal);
    }
}

private String formatTickValue(int i, double tickVal) {
    if (i >= 0) {
        NumberFormat format = getNumberFormatOverride();
        return (format != null) ? format.format(tickVal) : Long.toString((long) Math.rint(tickVal));
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return this.numberFormatterObj.format(tickVal);
    }
}

private NumberTick createNumberTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;

    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            rotationAnchor = TextAnchor.CENTER_RIGHT;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            rotationAnchor = TextAnchor.CENTER_LEFT;
        }
        angle = 0.0;
    }

    return new NumberTick(new Double(tickVal), tickLabel, anchor, rotationAnchor, angle);
}