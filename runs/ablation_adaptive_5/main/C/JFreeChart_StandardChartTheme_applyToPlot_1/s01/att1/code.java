protected void applyToPlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }

    applyToPlotProperties(plot);
    applyToSpecificPlot(plot);
}

private void applyToPlotProperties(Plot plot) {
    if (plot.getDrawingSupplier() != null) {
        plot.setDrawingSupplier(getDrawingSupplier());
    }
    if (plot.getBackgroundPaint() != null) {
        plot.setBackgroundPaint(this.plotBackgroundPaint);
    }
    plot.setOutlinePaint(this.plotOutlinePaint);
}

private void applyToSpecificPlot(Plot plot) {
    if (applyToPiePlotType(plot)) {
        return;
    }
    if (applyToCartesianPlotType(plot)) {
        return;
    }
    if (applyToMeterPlotType(plot)) {
        return;
    }
    applyToSpecialPlotType(plot);
}

private boolean applyToPiePlotType(Plot plot) {
    if (plot instanceof PiePlot) {
        applyToPiePlot((PiePlot) plot);
        return true;
    }
    if (plot instanceof MultiplePiePlot) {
        applyToMultiplePiePlot((MultiplePiePlot) plot);
        return true;
    }
    return false;
}

private boolean applyToCartesianPlotType(Plot plot) {
    if (plot instanceof CategoryPlot) {
        applyToCategoryPlot((CategoryPlot) plot);
        return true;
    }
    if (plot instanceof XYPlot) {
        applyToXYPlot((XYPlot) plot);
        return true;
    }
    if (plot instanceof FastScatterPlot) {
        applyToFastScatterPlot((FastScatterPlot) plot);
        return true;
    }
    return false;
}

private boolean applyToMeterPlotType(Plot plot) {
    if (plot instanceof MeterPlot) {
        applyToMeterPlot((MeterPlot) plot);
        return true;
    }
    if (plot instanceof ThermometerPlot) {
        applyToThermometerPlot((ThermometerPlot) plot);
        return true;
    }
    return false;
}

private boolean applyToSpecialPlotType(Plot plot) {
    if (plot instanceof SpiderWebPlot) {
        applyToSpiderWebPlot((SpiderWebPlot) plot);
        return true;
    }
    if (plot instanceof PolarPlot) {
        applyToPolarPlot((PolarPlot) plot);
        return true;
    }
    return false;
}