protected void applyToPlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }

    applyCommonPlotSettings(plot);
    applySpecificPlotSettings(plot);
}

private void applyCommonPlotSettings(Plot plot) {
    if (plot.getDrawingSupplier() != null) {
        plot.setDrawingSupplier(getDrawingSupplier());
    }
    if (plot.getBackgroundPaint() != null) {
        plot.setBackgroundPaint(this.plotBackgroundPaint);
    }
    plot.setOutlinePaint(this.plotOutlinePaint);
}

private void applySpecificPlotSettings(Plot plot) {
    Map<Class<? extends Plot>, Consumer<Plot>> plotHandlers = getPlotHandlers();

    Consumer<Plot> handler = plotHandlers.get(plot.getClass());
    if (handler != null) {
        handler.accept(plot);
    }
}

private Map<Class<? extends Plot>, Consumer<Plot>> getPlotHandlers() {
    Map<Class<? extends Plot>, Consumer<Plot>> handlers = new HashMap<>();
    handlers.put(PiePlot.class, p -> applyToPiePlot((PiePlot) p));
    handlers.put(MultiplePiePlot.class, p -> applyToMultiplePiePlot((MultiplePiePlot) p));
    handlers.put(CategoryPlot.class, p -> applyToCategoryPlot((CategoryPlot) p));
    handlers.put(XYPlot.class, p -> applyToXYPlot((XYPlot) p));
    handlers.put(FastScatterPlot.class, p -> applyToFastScatterPlot((FastScatterPlot) p));
    handlers.put(MeterPlot.class, p -> applyToMeterPlot((MeterPlot) p));
    handlers.put(ThermometerPlot.class, p -> applyToThermometerPlot((ThermometerPlot) p));
    handlers.put(SpiderWebPlot.class, p -> applyToSpiderWebPlot((SpiderWebPlot) p));
    handlers.put(PolarPlot.class, p -> applyToPolarPlot((PolarPlot) p));
    return handlers;
}