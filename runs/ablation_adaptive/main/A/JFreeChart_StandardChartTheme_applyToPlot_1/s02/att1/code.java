import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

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

    Map<Class<? extends Plot>, Consumer<Plot>> plotHandlers = new HashMap<>();
    plotHandlers.put(PiePlot.class, this::applyToPiePlot);
    plotHandlers.put(MultiplePiePlot.class, this::applyToMultiplePiePlot);
    plotHandlers.put(CategoryPlot.class, this::applyToCategoryPlot);
    plotHandlers.put(XYPlot.class, this::applyToXYPlot);
    plotHandlers.put(FastScatterPlot.class, this::applyToFastScatterPlot);
    plotHandlers.put(MeterPlot.class, this::applyToMeterPlot);
    plotHandlers.put(ThermometerPlot.class, this::applyToThermometerPlot);
    plotHandlers.put(SpiderWebPlot.class, this::applyToSpiderWebPlot);
    plotHandlers.put(PolarPlot.class, this::applyToPolarPlot);

    Consumer<Plot> handler = plotHandlers.get(plot.getClass());
    if (handler != null) {
        handler.accept(plot);
    }
}