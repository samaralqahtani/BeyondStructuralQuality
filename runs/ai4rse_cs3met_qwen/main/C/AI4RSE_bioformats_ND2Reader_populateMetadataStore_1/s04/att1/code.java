private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageNames(store, handler);
    
    if (getEffectiveSizeC() > 0) {
        colors = new int[getEffectiveSizeC()];
        populateChannelColors(handler);
    }

    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentAndChannels(store, handler);
    populateDimensions(store, handler);
    populatePlaneTimingAndPositions(store, handler);
    populateDetectorSettings(store, handler);
    populateObjectiveSettings(store, handler);
    
    setSeries(0);

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS && handler != null) {
        handler.populateROIs(store);
    }
}

private void populateImageNames(MetadataStore store, ND2Handler handler) throws FormatException {
    String filename = new Location(getCurrentFile()).getName();
    if (handler != null) {
        ArrayList<String> posNames = handler.getPositionNames();
        int nameWidth = String.valueOf(getSeriesCount()).length();
        for (int i = 0; i < getSeriesCount(); i++) {
            String seriesSuffix = String.format("(series %0" + nameWidth + "d)", i + 1);
            String suffix = (i < posNames.size() && !posNames.get(i).equals("")) ?
                posNames.get(i) : seriesSuffix;
            String name = filename + " " + suffix;
            store.setImageName(name.trim(), i);
        }
    }
}

private void populateChannelColors(ND2Handler handler) {
    ArrayList<String> channelNames = null;
    if (handler != null) {
        channelNames = handler.getChannelNames();
        if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
            channelNames = backupHandler.getChannelNames();
        }
        if (channelNames.size() < getEffectiveSizeC()) {
            channelNames = textChannelNames;
        }
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            if (c < channelNames.size()) {
                String channelName = channelNames.get(c);
                Integer channelColor = channelColors.get(channelName);
                colors[c] = channelColor == null ? 0 : channelColor.intValue();
            }
        }
    }
}

private void populateInstrumentAndChannels(MetadataStore store, ND2Handler handler) throws FormatException {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageInstrumentRef(instrumentID, i);
        setChannelColors(store, i);
    }
}

private void setChannelColors(MetadataStore store, int seriesIndex) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        int red = colors[c] & 0xff;
        int green = (colors[c] & 0xff00) >> 8;
        int blue = (colors[c] & 0xff0000) >> 16;

        if (red != 0 || green != 0 || blue != 0) {
            store.setChannelColor(new Color(red, green, blue, 255), seriesIndex, c);
        }
    }
}

private void populateDimensions(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setPixelSizeX(store, handler, i);
        setPixelSizeY(store, handler, i);
        setPixelSizeZ(store, handler, i);
    }
}

private void setPixelSizeX(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeX(handler.getPixelSizeX());
        if (size != null) {
            store.setPixelsPhysicalSizeX(size, seriesIndex);
        }
    }
}

private void setPixelSizeY(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (trueSizeY > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeY), seriesIndex);
    } else if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeY(handler.getPixelSizeY());
        if (size == null) {
            size = FormatTools.getPhysicalSizeY(handler.getPixelSizeX());
        }
        if (size != null) {
            store.setPixelsPhysicalSizeY(size, seriesIndex);
        }
    }
}

private void setPixelSizeZ(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeZ(handler.getPixelSizeZ());
        if (size != null) {
            store.setPixelsPhysicalSizeZ(size, seriesIndex);
        }
    }
}

private void populatePlaneTimingAndPositions(MetadataStore store, ND2Handler handler) {
    populateExposureTimes(handler);
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    for (int i = 0; i < getSeriesCount(); i++) {
        if (tsT.size() > 0) {
            setSeries(i);
            populateTimestamps(store, i, zcPlanes);
        }
        
        populateStagePositions(store, handler, i, zcPlanes);
    }
}

private void populateExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        for (Double time : handler.getExposureTimes()) {
            addGlobalMetaList("Exposure time (primary XML)", time);
        }
        if (backupHandler != null) {
            for (Double time : backupHandler.getExposureTimes()) {
                addGlobalMetaList("Exposure time (secondary XML)", time);
            }
        }

        selectBestExposureTimes(handler);
    }
}

private void selectBestExposureTimes(ND2Handler handler) {
    if (exposureTime.size() == 0 || handler.getExposureTimes().size() == 1 || exposureTime.size() % getSizeC() != 0) {
        exposureTime = handler.getExposureTimes();
        if (backupHandler != null && backupHandler.getExposureTimes().size() > exposureTime.size()) {
            exposureTime = backupHandler.getExposureTimes();
        }
    } else if (backupHandler == null || backupHandler.getExposureTimes().size() == 0) {
        exposureTime = handler.getExposureTimes();
    } else if (backupHandler != null && backupHandler.getExposureTimes().size() == exposureTime.size()) {
        exposureTime = backupHandler.getExposureTimes();
    }
}

private void populateTimestamps(MetadataStore store, int seriesIndex, int zcPlanes) {
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes, n);
        
        if (stampIndex < tsT.size()) {
            double stamp = tsT.get(stampIndex).doubleValue();
            store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, n);
        }

        setPlaneExposureTime(store, seriesIndex, n, coords[1]);
    }
}

private int calculateStampIndex(int[] coords, int seriesIndex, int zcPlanes, int planeIndex) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    
    if (tsT.size() == getImageCount()) {
        stampIndex = planeIndex;
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = planeIndex / getEffectiveSizeC();
    }
    
    return stampIndex;
}

private void setPlaneExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int channelCoord) {
    int index = seriesIndex * getSizeC() + channelCoord;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channelCoord;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
    }
}

private void populateStagePositions(MetadataStore store, ND2Handler handler, int seriesIndex, int zcPlanes) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }

    String pos = "for position";
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = coords[0];
        index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
        
        setPositionX(store, seriesIndex, n, index, pos);
        setPositionY(store, seriesIndex, n, index, pos);
        setPositionZ(store, seriesIndex, n, index, pos);
    }
}

private void setPositionX(MetadataStore store, int seriesIndex, int planeIndex, int positionIndex, String pos) {
    if (posX != null) {
        if (positionIndex >= posX.size()) positionIndex = seriesIndex;
        if (positionIndex < posX.size()) {
            String key = "X position ";
            store.setPlanePositionX(posX.get(positionIndex), seriesIndex, planeIndex);
            addSeriesMetaList(key, posX.get(positionIndex));
            addGlobalMetaList(key + pos, posX.get(positionIndex));
        }
    }
}

private void setPositionY(MetadataStore store, int seriesIndex, int planeIndex, int positionIndex, String pos) {
    if (posY != null && positionIndex < posY.size()) {
        String key = "Y position ";
        store.setPlanePositionY(posY.get(positionIndex), seriesIndex, planeIndex);
        addSeriesMetaList(key, posY.get(positionIndex));
        addGlobalMetaList(key + pos, posY.get(positionIndex));
    }
}

private void setPositionZ(MetadataStore store, int seriesIndex, int planeIndex, int positionIndex, String pos) {
    if (posZ != null && positionIndex < posZ.size()) {
        store.setPlanePositionZ(posZ.get(positionIndex), seriesIndex, planeIndex);
        String key = "Z position " + pos + ", plane";
        addSeriesMetaList(key, posZ.get(positionIndex));
        addGlobalMetaList(key, posZ.get(positionIndex));
    }
}

private void populateDetectorSettings(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) {
        setSeries(0);
        return;
    }

    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

    populateChannelMetadata(store, handler, detectorID);
    populateImagingEnvironment(store, handler);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateChannelMetadata(MetadataStore store, ND2Handler handler, String detectorID) {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    ArrayList<Integer> power = handler.getPowers();
    ArrayList<Hashtable<String, String>> rois = handler.getROIs();

    if (backupHandler != null) {
        if (emWave.size() == 0) {
            emWave = backupHandler.getEmissionWavelengths();
        }
        if (exWave.size() == 0) {
            exWave = backupHandler.getExcitationWavelengths();
        }
    }

    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;
            setChannelMetadata(store, handler, i, c, index, modality, binning, speed, gain, exWave, emWave);
            store.setDetectorSettingsID(detectorID, i, c);
        }
    }
}

private void setChannelMetadata(MetadataStore store, ND2Handler handler, int seriesIndex, int channelIndex, 
                                int index, ArrayList<String> modality, ArrayList<String> binning, 
                                ArrayList<Double> speed, ArrayList<Double> gain, 
                                ArrayList<Double> exWave, ArrayList<Double> emWave) {
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    ArrayList<String> channelNames = handler.getChannelNames();
    if (index < channelNames.size()) {
        String channelName = channelNames.get(index);
        store.setChannelName(channelName, seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(
            MetadataTools.getAcquisitionMode(modality.get(index)), seriesIndex, channelIndex);
    }
    
    setEmissionWavelength(store, seriesIndex, channelIndex, index, emWave);
    setExcitationWavelength(store, seriesIndex, channelIndex, index, exWave);
    
    if (index < binning.size()) {
        store.setDetectorSettingsBinning(
            MetadataTools.getBinning(binning.get(index)), seriesIndex, channelIndex);
    }
    if (index < gain.size()) {
        store.setDetectorSettingsGain(gain.get(index), seriesIndex, channelIndex);
    }
    if (index < speed.size()) {
        store.setDetectorSettingsReadOutRate(
                new Frequency(speed.get(index), UNITS.HERTZ), seriesIndex, channelIndex);
    }
}

private void setEmissionWavelength(MetadataStore store, int seriesIndex, int channelIndex, 
                                 int index, ArrayList<Double> emWave) {
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) :
            textEmissionWavelengths.get(index);
        Length emission = FormatTools.getEmissionWavelength(value);
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    } else if (emWave.size() > 0 || textEmissionWavelengths.size() > 0) {
        store.setChannelColor(new Color(255, 255, 255, 255), seriesIndex, channelIndex);
    }
}

private void setExcitationWavelength(MetadataStore store, int seriesIndex, int channelIndex, 
                                    int index, ArrayList<Double> exWave) {
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void populateImagingEnvironment(MetadataStore store, ND2Handler handler) {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(
                    new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void populateObjectiveSettings(MetadataStore store, ND2Handler handler) throws FormatException {
    if (lensNA == null) {
        lensNA = handler.getNumericalAperture();
    }
    if (lensNA != null) {
        store.setObjectiveLensNA(lensNA, 0, 0);
    }
    
    if (objectiveMag == null) {
        objectiveMag = handler.getMagnification();
    }
    if (objectiveMag != null) {
        store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);
    }
    
    if (objectiveModel == null) {
        objectiveModel = handler.getObjectiveModel();
    }
    store.setObjectiveModel(objectiveModel, 0, 0);

    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);

    String correction = handler.getCorrection();
    if (correction == null || correction.length() == 0) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);

    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);

    if (refractiveIndex == null) {
        refractiveIndex = handler.getRefractiveIndex();
    }

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}