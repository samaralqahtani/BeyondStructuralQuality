protected void applyToPlot(Plot plot) {
    validatePlot(plot);
    applyDrawingSupplier(plot);
    applyBackgroundPaint(plot);
    plot.setOutlinePaint(this.plotOutlinePaint);
    applyToSpecificPlotType(plot);
}

private void validatePlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }
}

private void applyDrawingSupplier(Plot plot) {
    if (plot.getDrawingSupplier() != null) {
        plot.setDrawingSupplier(getDrawingSupplier());
    }
}

private void applyBackgroundPaint(Plot plot) {
    if (plot.getBackgroundPaint() != null) {
        plot.setBackgroundPaint(this.plotBackgroundPaint);
    }
}

private void applyToSpecificPlotType(Plot plot) {
    if (plot instanceof PiePlot) {
        applyToPiePlot((PiePlot) plot);
    } else if (plot instanceof MultiplePiePlot) {
        applyToMultiplePiePlot((MultiplePiePlot) plot);
    } else if (plot instanceof CategoryPlot) {
        applyToCategoryPlot((CategoryPlot) plot);
    } else if (plot instanceof XYPlot) {
        applyToXYPlot((XYPlot) plot);
    } else if (plot instanceof FastScatterPlot) {
        applyToFastScatterPlot((FastScatterPlot) plot);
    } else if (plot instanceof MeterPlot) {
        applyToMeterPlot((MeterPlot) plot);
    } else if (plot instanceof ThermometerPlot) {
        applyToThermometerPlot((ThermometerPlot) plot);
    } else if (plot instanceof SpiderWebPlot) {
        applyToSpiderWebPlot((SpiderWebPlot) plot);
    } else if (plot instanceof PolarPlot) {
        applyToPolarPlot((PolarPlot) plot);
    }
}