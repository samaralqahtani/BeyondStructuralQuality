private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = initializeMetadataStore(handler);
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentMetadata(store);
    populateSeriesMetadata(store, handler);
    populatePlaneMetadata(store, handler);
    populateDetectorMetadata(store, handler);
    populateObjectiveMetadata(store, handler);
    populateROIMetadata(store, handler);

    setSeries(0);
}

private MetadataStore initializeMetadataStore(ND2Handler handler) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    String filename = new Location(getCurrentFile()).getName();
    if (handler != null) {
        ArrayList<String> posNames = handler.getPositionNames();
        int nameWidth = String.valueOf(getSeriesCount()).length();
        for (int i = 0; i < getSeriesCount(); i++) {
            String seriesSuffix = String.format("(series %0" + nameWidth + "d)", i + 1);
            String suffix = (i < posNames.size() && !posNames.get(i).isEmpty()) ? posNames.get(i) : seriesSuffix;
            String name = filename + " " + suffix;
            store.setImageName(name.trim(), i);
        }
    }
    return store;
}

private void populateInstrumentMetadata(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageInstrumentRef(instrumentID, i);
    }
}

private void populateSeriesMetadata(MetadataStore store, ND2Handler handler) {
    colors = new int[getEffectiveSizeC()];
    ArrayList<String> channelNames = resolveChannelNames(handler);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (c < channelNames.size()) {
            String channelName = channelNames.get(c);
            Integer channelColor = channelColors.get(channelName);
            colors[c] = (channelColor == null) ? 0 : channelColor;
        }
    }

    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            setChannelColor(store, i, c);
        }
    }

    populatePhysicalSizes(store, handler);
}

private ArrayList<String> resolveChannelNames(ND2Handler handler) {
    ArrayList<String> channelNames = null;
    if (handler != null) {
        channelNames = handler.getChannelNames();
        if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
            channelNames = backupHandler.getChannelNames();
        }
        if (channelNames.size() < getEffectiveSizeC()) {
            channelNames = textChannelNames;
        }
    }
    return channelNames;
}

private void setChannelColor(MetadataStore store, int series, int channel) {
    int red = colors[channel] & 0xff;
    int green = (colors[channel] & 0xff00) >> 8;
    int blue = (colors[channel] & 0xff0000) >> 16;

    if (red != 0 || green != 0 || blue != 0) {
        store.setChannelColor(new Color(red, green, blue, 255), series, channel);
    }
}

private void populatePhysicalSizes(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;

    for (int i = 0; i < getSeriesCount(); i++) {
        double sizeX = handler.getPixelSizeX();
        double sizeY = handler.getPixelSizeY();
        double sizeZ = handler.getPixelSizeZ();

        setPhysicalSize(store, i, sizeX, sizeY, sizeZ);
    }
}

private void setPhysicalSize(MetadataStore store, int series, double sizeX, double sizeY, double sizeZ) {
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), series);
    } else {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(sizeX), series);
    }

    if (trueSizeY > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeY), series);
    } else {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(sizeY), series);
    }

    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), series);
    } else {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(sizeZ), series);
    }
}

private void populatePlaneMetadata(MetadataStore store, ND2Handler handler) {
    if (tsT.isEmpty()) return;

    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        for (int n = 0; n < getImageCount(); n++) {
            setPlaneTiming(store, i, n);
            setPlanePositions(store, handler, i, n);
        }
    }
}

private void setPlaneTiming(MetadataStore store, int series, int plane) {
    int[] coords = getZCTCoords(plane);
    int stampIndex = calculateStampIndex(coords, series, plane);

    if (stampIndex < tsT.size()) {
        double stamp = tsT.get(stampIndex);
        store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), series, plane);
    }

    int index = calculateExposureIndex(series, coords[1]);
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), series, plane);
    }
}

private int calculateStampIndex(int[] coords, int series, int plane) {
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    int stampIndex = coords[0] + (coords[2] * getSeriesCount() + series) * zcPlanes;

    if (tsT.size() == getImageCount()) {
        stampIndex = plane;
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = plane / getEffectiveSizeC();
    }
    return stampIndex;
}

private int calculateExposureIndex(int series, int channel) {
    int index = series * getSizeC() + channel;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channel;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    return index;
}

private void setPlanePositions(MetadataStore store, ND2Handler handler, int series, int plane) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }

    int[] coords = getZCTCoords(plane);
    int index = coords[0] + (coords[2] * getSeriesCount() + series) * (getImageCount() / getSizeT());

    setPosition(store, posX, "X position", index, series, plane, store::setPlanePositionX);
    setPosition(store, posY, "Y position", index, series, plane, store::setPlanePositionY);
    setPosition(store, posZ, "Z position", index, series, plane, store::setPlanePositionZ);
}

private void setPosition(MetadataStore store, ArrayList<Length> positions, String key, int index, int series, int plane, BiConsumer<Length, Integer> setter) {
    if (positions != null && index < positions.size()) {
        Length position = positions.get(index);
        setter.accept(position, series, plane);
        addSeriesMetaList(key, position);
        addGlobalMetaList(key + " for position", position);
    }
}

private void populateDetectorMetadata(MetadataStore store, ND2Handler handler) {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

    populateChannelDetectorSettings(store, handler, detectorID);
}

private void populateChannelDetectorSettings(MetadataStore store, ND2Handler handler, String detectorID) {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    ArrayList<Double> emWave = handler.getEmissionWavelengths();

    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;

            setChannelMetadata(store, handler, i, c, index, modality, binning, speed, gain, exWave, emWave, detectorID);
        }
    }
}

private void setChannelMetadata(MetadataStore store, ND2Handler handler, int series, int channel, int index,
                                 ArrayList<String> modality, ArrayList<String> binning, ArrayList<Double> speed,
                                 ArrayList<Double> gain, ArrayList<Double> exWave, ArrayList<Double> emWave, String detectorID) {
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(MetadataTools.getAcquisitionMode(modality.get(index)), series, channel);
    }
    if (index < emWave.size()) {
        Length emission = FormatTools.getEmissionWavelength(emWave.get(index));
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, series, channel);
        }
    }
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, series, channel);
        }
    }
    if (index < binning.size()) {
        store.setDetectorSettingsBinning(MetadataTools.getBinning(binning.get(index)), series, channel);
    }
    if (index < gain.size()) {
        store.setDetectorSettingsGain(gain.get(index), series, channel);
    }
    if (index < speed.size()) {
        store.setDetectorSettingsReadOutRate(new Frequency(speed.get(index), UNITS.HERTZ), series, channel);
    }
    store.setDetectorSettingsID(detectorID, series, channel);
}

private void populateObjectiveMetadata(MetadataStore store, ND2Handler handler) {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);

    if (lensNA == null) lensNA = handler.getNumericalAperture();
    if (lensNA != null) store.setObjectiveLensNA(lensNA, 0, 0);

    if (objectiveMag == null) objectiveMag = handler.getMagnification();
    if (objectiveMag != null) store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);

    if (objectiveModel == null) objectiveModel = handler.getObjectiveModel();
    store.setObjectiveModel(objectiveModel, 0, 0);

    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);

    String correction = handler.getCorrection();
    if (correction == null || correction.isEmpty()) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);

    if (refractiveIndex == null) refractiveIndex = handler.getRefractiveIndex();
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private void populateROIMetadata(MetadataStore store, ND2Handler handler) {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
        return;
    }
    handler.populateROIs(store);
}