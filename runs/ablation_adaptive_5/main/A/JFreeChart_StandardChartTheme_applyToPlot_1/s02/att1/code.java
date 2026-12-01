protected void applyToPlot(Plot plot) {
    validatePlot(plot);
    applyCommonPlotProperties(plot);
    applyToSpecificPlotType(plot);
}

private void validatePlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }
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

private void applyToSpecificPlotType(Plot plot) {
    for (PlotHandler<?> handler : createPlotHandlers()) {
        if (handler.applyIfSupported(plot)) {
            return;
        }
    }
}

private java.util.List<PlotHandler<?>> createPlotHandlers() {
    return java.util.Arrays.<PlotHandler<?>>asList(
            new PlotHandler<>(PiePlot.class, this::applyToPiePlot),
            new PlotHandler<>(MultiplePiePlot.class, this::applyToMultiplePiePlot),
            new PlotHandler<>(CategoryPlot.class, this::applyToCategoryPlot),
            new PlotHandler<>(XYPlot.class, this::applyToXYPlot),
            new PlotHandler<>(FastScatterPlot.class, this::applyToFastScatterPlot),
            new PlotHandler<>(MeterPlot.class, this::applyToMeterPlot),
            new PlotHandler<>(ThermometerPlot.class, this::applyToThermometerPlot),
            new PlotHandler<>(SpiderWebPlot.class, this::applyToSpiderWebPlot),
            new PlotHandler<>(PolarPlot.class, this::applyToPolarPlot)
    );
}

private static final class PlotHandler<T extends Plot> {

    private final Class<T> plotType;
    private final java.util.function.Consumer<T> action;

    private PlotHandler(Class<T> plotType,
                        java.util.function.Consumer<T> action) {
        this.plotType = plotType;
        this.action = action;
    }

    private boolean applyIfSupported(Plot plot) {
        if (!this.plotType.isInstance(plot)) {
            return false;
        }
        this.action.accept(this.plotType.cast(plot));
        return true;
    }
}