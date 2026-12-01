protected void applyToPlot(Plot plot) {
    if (plot == null) {
        throw new IllegalArgumentException("Null 'plot' argument.");
    }
    if (plot.getDrawingSupplier() != null) {
        plot.setDrawingSupplier(getDrawingSupplier());
    }
    if (plot.getBackgroundPaint() != null) {
        plot.setBackgroundPaint(this.plotBackgroundPaint);
    }
    plot.setOutlinePaint(this.plotOutlinePaint);

    // Use a map of plot types and corresponding method references to reduce complexity
    Map<Class<? extends Plot>, Consumer<Plot>> plotTypeHandlers = new HashMap<>();
    plotTypeHandlers.put(PiePlot.class, p -> applyToPiePlot((PiePlot) p));
    plotTypeHandlers.put(MultiplePiePlot.class, p -> applyToMultiplePiePlot((MultiplePiePlot) p));
    plotTypeHandlers.put(CategoryPlot.class, p -> applyToCategoryPlot((CategoryPlot) p));
    plotTypeHandlers.put(XYPlot.class, p -> applyToXYPlot((XYPlot) p));
    plotTypeHandlers.put(FastScatterPlot.class, p -> applyToFastScatterPlot((FastScatterPlot) p));
    plotTypeHandlers.put(MeterPlot.class, p -> applyToMeterPlot((MeterPlot) p));
    plotTypeHandlers.put(ThermometerPlot.class, p -> applyToThermometerPlot((ThermometerPlot) p));
    plotTypeHandlers.put(SpiderWebPlot.class, p -> applyToSpiderWebPlot((SpiderWebPlot) p));
    plotTypeHandlers.put(PolarPlot.class, p -> applyToPolarPlot((PolarPlot) p));

    // Apply the corresponding method based on the plot type
    Consumer<Plot> handler = plotTypeHandlers.get(plot.getClass());
    if (handler != null) {
        handler.accept(plot);
    }
}