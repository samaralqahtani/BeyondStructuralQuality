protected List refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new ArrayList();

    double lowerBoundVal = getAdjustedLowerBound();
    double upperBoundVal = getRange().getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    adjustBeginCount(iBegCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            String tickLabel;
            double tickVal = calculateTickValue(i, j, zeroTickFlag);

            if (this.smallLogFlag) {
                tickLabel = getTickLabelForSmallLog(i, j, tickVal);
            } else {
                tickLabel = getTickLabelForNotSmallLog(i, j, tickVal, zeroTickFlag);
            }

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

private void adjustBeginCount(int iBegCount, double lowerBoundVal) {
    if (iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
}

private double calculateTickValue(int i, int j, boolean zeroTickFlag) {
    double tickVal;
    if (this.smallLogFlag) {
        tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        if (zeroTickFlag) {
            --j;
        }
        tickVal = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
    return tickVal;
}

private String getTickLabelForSmallLog(int i, int j, double tickVal) {
    String tickLabel;
    if (j == 0) {
        tickLabel = createTickLabel(i, tickVal);
    } else {
        tickLabel = "";
    }
    return tickLabel;
}

private String getTickLabelForNotSmallLog(int i, int j, double tickVal, boolean zeroTickFlag) {
    String tickLabel;
    if (j == 0) {
        if (!zeroTickFlag) {
            tickLabel = createTickLabel(i, tickVal);
        } else {
            tickLabel = "";
            zeroTickFlag = false;
        }
    } else {
        tickLabel = "";
        zeroTickFlag = false;
    }
    return tickLabel;
}

private String createTickLabel(int i, double tickVal) {
    String tickLabel;
    if (this.log10TickLabelsFlag) {
        tickLabel = "10^" + i;
    } else if (this.expTickLabelsFlag) {
        tickLabel = "1e" + i;
    } else {
        tickLabel = formatTickLabel(i, tickVal);
    }
    return tickLabel;
}

private String formatTickLabel(int i, double tickVal) {
    String tickLabel;
    NumberFormat format = getNumberFormatOverride();
    if (i >= 0) {
        tickLabel = (format != null) ? format.format(tickVal) : Long.toString((long) Math.rint(tickVal));
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        tickLabel = this.numberFormatterObj.format(tickVal);
    }
    return tickLabel;
}

private NumberTick createNumberTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.LEFT) ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
        rotationAnchor = anchor;
    }
    return new NumberTick(new Double(tickVal), tickLabel, anchor, rotationAnchor, angle);
}