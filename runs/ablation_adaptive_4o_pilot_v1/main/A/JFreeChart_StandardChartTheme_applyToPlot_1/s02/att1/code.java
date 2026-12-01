protected void applyToPlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }

    applyGeneralPlotSettings(plot);
    applySpecificPlotSettings(plot);
}

private void applyGeneralPlotSettings(Plot plot) {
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
    Map<Class<? extends Plot>, Consumer<Plot>> plotHandlers = new HashMap<>();
    plotHandlers.put(PiePlot.class, p -> applyToPiePlot((PiePlot) p));
    plotHandlers.put(MultiplePiePlot.class, p -> applyToMultiplePiePlot((MultiplePiePlot) p));
    plotHandlers.put(CategoryPlot.class, p -> applyToCategoryPlot((CategoryPlot) p));
    plotHandlers.put(XYPlot.class, p -> applyToXYPlot((XYPlot) p));
    plotHandlers.put(FastScatterPlot.class, p -> applyToFastScatterPlot((FastScatterPlot) p));
    plotHandlers.put(MeterPlot.class, p -> applyToMeterPlot((MeterPlot) p));
    plotHandlers.put(ThermometerPlot.class, p -> applyToThermometerPlot((ThermometerPlot) p));
    plotHandlers.put(SpiderWebPlot.class, p -> applyToSpiderWebPlot((SpiderWebPlot) p));
    plotHandlers.put(PolarPlot.class, p -> applyToPolarPlot((PolarPlot) p));
    return plotHandlers;
}