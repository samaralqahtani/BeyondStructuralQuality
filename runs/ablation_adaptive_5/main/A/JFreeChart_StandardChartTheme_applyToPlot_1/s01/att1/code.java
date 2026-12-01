protected void applyToPlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }

    applyCommonPlotProperties(plot);

    if (applyToPrimaryPlotType(plot)) {
        return;
    }
    if (applyToSecondaryPlotType(plot)) {
        return;
    }
    applyToRemainingPlotType(plot);
}

private void applyCommonPlotProperties(Plot plot) {
    if (plot.getDrawingSupplier() != null) {
        plot.setDrawingSupplier(getDrawingSupplier());
    }
    if (plot.getBackgroundPaint() != null) {
        plot.setBackgroundPaint(this.plotBackgroundPaint);
    }
    plot.setOutlinePaint(this.plotOutlinePaint);
}

private boolean applyToPrimaryPlotType(Plot plot) {
    if (plot instanceof PiePlot) {
        applyToPiePlot((PiePlot) plot);
        return true;
    }
    if (plot instanceof MultiplePiePlot) {
        applyToMultiplePiePlot((MultiplePiePlot) plot);
        return true;
    }
    if (plot instanceof CategoryPlot) {
        applyToCategoryPlot((CategoryPlot) plot);
        return true;
    }
    return false;
}

private boolean applyToSecondaryPlotType(Plot plot) {
    if (plot instanceof XYPlot) {
        applyToXYPlot((XYPlot) plot);
        return true;
    }
    if (plot instanceof FastScatterPlot) {
        applyToFastScatterPlot((FastScatterPlot) plot);
        return true;
    }
    if (plot instanceof MeterPlot) {
        applyToMeterPlot((MeterPlot) plot);
        return true;
    }
    return false;
}

private void applyToRemainingPlotType(Plot plot) {
    if (plot instanceof ThermometerPlot) {
        applyToThermometerPlot((ThermometerPlot) plot);
    } else if (plot instanceof SpiderWebPlot) {
        applyToSpiderWebPlot((SpiderWebPlot) plot);
    } else if (plot instanceof PolarPlot) {
        applyToPolarPlot((PolarPlot) plot);
    }
}