protected void applyToPlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }

    applyCommonPlotProperties(plot);
    applyPlotSpecificProperties(plot);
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

private void applyPlotSpecificProperties(Plot plot) {
    for (PlotHandler<? extends Plot> handler : createPlotHandlers()) {
        if (handler.supports(plot)) {
            handler.apply(plot);
            return;
        }
    }
}

private java.util.List<PlotHandler<? extends Plot>> createPlotHandlers() {
    return java.util.Arrays.asList(
            new PlotHandler<PiePlot>(PiePlot.class, this::applyToPiePlot),
            new PlotHandler<MultiplePiePlot>(
                    MultiplePiePlot.class, this::applyToMultiplePiePlot),
            new PlotHandler<CategoryPlot>(
                    CategoryPlot.class, this::applyToCategoryPlot),
            new PlotHandler<XYPlot>(XYPlot.class, this::applyToXYPlot),
            new PlotHandler<FastScatterPlot>(
                    FastScatterPlot.class, this::applyToFastScatterPlot),
            new PlotHandler<MeterPlot>(MeterPlot.class, this::applyToMeterPlot),
            new PlotHandler<ThermometerPlot>(
                    ThermometerPlot.class, this::applyToThermometerPlot),
            new PlotHandler<SpiderWebPlot>(
                    SpiderWebPlot.class, this::applyToSpiderWebPlot),
            new PlotHandler<PolarPlot>(PolarPlot.class, this::applyToPolarPlot)
    );
}

private static final class PlotHandler<T extends Plot> {

    private final Class<T> plotType;
    private final java.util.function.Consumer<T> applicator;

    private PlotHandler(
            Class<T> plotType,
            java.util.function.Consumer<T> applicator) {
        this.plotType = plotType;
        this.applicator = applicator;
    }

    private boolean supports(Plot plot) {
        return this.plotType.isInstance(plot);
    }

    private void apply(Plot plot) {
        this.applicator.accept(this.plotType.cast(plot));
    }
}