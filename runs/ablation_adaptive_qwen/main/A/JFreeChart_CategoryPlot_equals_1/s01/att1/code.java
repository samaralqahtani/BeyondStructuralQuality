    public boolean equals(Object obj)
{
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof CategoryPlot)) {
            return false;
        }
        
        CategoryPlot that = (CategoryPlot) obj;
        
        // Check basic properties
        if (this.orientation != that.orientation) {
            return false;
        }
        if (!ObjectUtilities.equal(this.axisOffset, that.axisOffset)) {
            return false;
        }
        
        // Check domain axes
        if (!checkDomainAxesEquals(that)) {
            return false;
        }
        
        // Check range axes
        if (!checkRangeAxesEquals(that)) {
            return false;
        }
        
        // Check rendering properties
        if (!checkRenderingEquals(that)) {
            return false;
        }
        
        // Check gridline properties
        if (!checkGridlineEquals(that)) {
            return false;
        }
        
        // Check crosshair properties
        if (!checkCrosshairEquals(that)) {
            return false;
        }
        
        // Check marker properties
        if (!checkMarkerEquals(that)) {
            return false;
        }
        
        // Check other properties
        if (!ObjectUtilities.equal(this.annotations, that.annotations)) {
            return false;
        }
        if (this.weight != that.weight) {
            return false;
        }
        
        // Check fixed space properties
        if (!checkFixedSpaceEquals(that)) {
            return false;
        }
        
        // Check baseline properties
        if (!checkBaselineEquals(that)) {
            return false;
        }
        
        return super.equals(obj);
    }

    private boolean checkDomainAxesEquals(CategoryPlot that) {
        return this.domainAxes.equals(that.domainAxes) &&
               this.domainAxisLocations.equals(that.domainAxisLocations) &&
               this.drawSharedDomainAxis == that.drawSharedDomainAxis;
    }

    private boolean checkRangeAxesEquals(CategoryPlot that) {
        return this.rangeAxes.equals(that.rangeAxes) &&
               this.rangeAxisLocations.equals(that.rangeAxisLocations) &&
               ObjectUtilities.equal(this.datasetToDomainAxesMap, that.datasetToDomainAxesMap) &&
               ObjectUtilities.equal(this.datasetToRangeAxesMap, that.datasetToRangeAxesMap) &&
               ObjectUtilities.equal(this.renderers, that.renderers);
    }

    private boolean checkRenderingEquals(CategoryPlot that) {
        return this.renderingOrder == that.renderingOrder &&
               this.columnRenderingOrder == that.columnRenderingOrder &&
               this.rowRenderingOrder == that.rowRenderingOrder;
    }

    private boolean checkGridlineEquals(CategoryPlot that) {
        return this.domainGridlinesVisible == that.domainGridlinesVisible &&
               this.domainGridlinePosition == that.domainGridlinePosition &&
               ObjectUtilities.equal(this.domainGridlineStroke, that.domainGridlineStroke) &&
               PaintUtilities.equal(this.domainGridlinePaint, that.domainGridlinePaint) &&
               this.rangeGridlinesVisible == that.rangeGridlinesVisible &&
               ObjectUtilities.equal(this.rangeGridlineStroke, that.rangeGridlineStroke) &&
               PaintUtilities.equal(this.rangeGridlinePaint, that.rangeGridlinePaint) &&
               this.rangeMinorGridlinesVisible == that.rangeMinorGridlinesVisible &&
               PaintUtilities.equal(this.rangeMinorGridlinePaint, that.rangeMinorGridlinePaint) &&
               ObjectUtilities.equal(this.rangeMinorGridlineStroke, that.rangeMinorGridlineStroke);
    }

    private boolean checkCrosshairEquals(CategoryPlot that) {
        return this.anchorValue == that.anchorValue &&
               this.rangeCrosshairVisible == that.rangeCrosshairVisible &&
               this.rangeCrosshairValue == that.rangeCrosshairValue &&
               ObjectUtilities.equal(this.rangeCrosshairStroke, that.rangeCrosshairStroke) &&
               PaintUtilities.equal(this.rangeCrosshairPaint, that.rangeCrosshairPaint) &&
               this.rangeCrosshairLockedOnData == that.rangeCrosshairLockedOnData &&
               this.domainCrosshairVisible == that.domainCrosshairVisible &&
               this.crosshairDatasetIndex == that.crosshairDatasetIndex &&
               ObjectUtilities.equal(this.domainCrosshairColumnKey, that.domainCrosshairColumnKey) &&
               ObjectUtilities.equal(this.domainCrosshairRowKey, that.domainCrosshairRowKey) &&
               PaintUtilities.equal(this.domainCrosshairPaint, that.domainCrosshairPaint) &&
               ObjectUtilities.equal(this.domainCrosshairStroke, that.domainCrosshairStroke);
    }

    private boolean checkMarkerEquals(CategoryPlot that) {
        return ObjectUtilities.equal(this.foregroundDomainMarkers, that.foregroundDomainMarkers) &&
               ObjectUtilities.equal(this.backgroundDomainMarkers, that.backgroundDomainMarkers) &&
               ObjectUtilities.equal(this.foregroundRangeMarkers, that.foregroundRangeMarkers) &&
               ObjectUtilities.equal(this.backgroundRangeMarkers, that.backgroundRangeMarkers);
    }

    private boolean checkFixedSpaceEquals(CategoryPlot that) {
        return ObjectUtilities.equal(this.fixedDomainAxisSpace, that.fixedDomainAxisSpace) &&
               ObjectUtilities.equal(this.fixedRangeAxisSpace, that.fixedRangeAxisSpace) &&
               ObjectUtilities.equal(this.fixedLegendItems, that.fixedLegendItems);
    }

    private boolean checkBaselineEquals(CategoryPlot that) {
        return this.rangeZeroBaselineVisible == that.rangeZeroBaselineVisible &&
               PaintUtilities.equal(this.rangeZeroBaselinePaint, that.rangeZeroBaselinePaint) &&
               ObjectUtilities.equal(this.rangeZeroBaselineStroke, that.rangeZeroBaselineStroke);
    }