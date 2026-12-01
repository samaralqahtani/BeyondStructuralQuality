private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    processXMLContent(xml);
    populateImageNamesMetadata();
    setupChannelMapping();
    
    MetadataTools.populatePixels(store, this, true, false);
    
    populatePerSeriesMetadata(store);
}

private void initializeOMEXMLService() throws FormatException {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        service.createOMEXMLMetadata();
    }
    catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }
}

private void processXMLContent(String xml) throws FormatException, IOException {
    xml = buildValidXML(xml);
    LOGGER.trace(xml);
    translateMetadata(getMetadataRoot(xml));
}

private String buildValidXML(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + 
           xml + "</LEICA>";
}

private void populateImageNamesMetadata() {
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
    setSeries(0);
}

private void setupChannelMapping() {
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (realChannel[index] != null) {
            continue;
        }
        
        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        
        for (int q=0; q<ms.sizeC; q++) {
            String lut = "";
            if (nextLut < lutNames.size()) {
                lut = lutNames.get(nextLut++).toLowerCase();
            }
            if (!CHANNEL_PRIORITIES.containsKey(lut)) lut = "";
            realChannel[index][q] = CHANNEL_PRIORITIES.get(lut).intValue();
        }

        int[] sorted = new int[ms.sizeC];
        Arrays.fill(sorted, -1);

        for (int q=0; q<sorted.length; q++) {
            int min = Integer.MAX_VALUE;
            int minIndex = -1;
            for (int n=0; n<ms.sizeC; n++) {
                if (realChannel[index][n] < min &&
                    !DataTools.containsValue(sorted, n))
                {
                    min = realChannel[index][n];
                    minIndex = n;
                }
            }

            sorted[q] = minIndex;
        }
    }
}

private void populatePerSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        populateInstrumentMetadata(store, i, index);
        populateLasersAndFilters(store, i, index);
        populateImageMetadata(store, i, index);
        populateDetectors(store, i, index);
        populateChannels(store, i, index);
        populatePlanes(store, i, index);
        populateROIs(store, i, index, roiCount);
    }
}

private void populateInstrumentMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    
    store.setMicroscopeModel(microscopeModels[dataIndex], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
    
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    store.setObjectiveID(objectiveID, seriesIndex, 0);
    store.setObjectiveLensNA(lensNA[dataIndex], seriesIndex, 0);
    store.setObjectiveSerialNumber(serialNumber[dataIndex], seriesIndex, 0);
    
    if (magnification[dataIndex] != null) {
        store.setObjectiveNominalMagnification(magnification[dataIndex], seriesIndex, 0);
    }
    
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersions[dataIndex]), seriesIndex, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(corrections[dataIndex]), seriesIndex, 0);
    store.setObjectiveModel(objectiveModels[dataIndex], seriesIndex, 0);
}

private void populateLasersAndFilters(MetadataStore store, int seriesIndex, int dataIndex) {
    if (cutIns[dataIndex] == null || filterModels[dataIndex] == null) {
        return;
    }
    
    adjustCutInsForFilters(dataIndex);
    
    for (int filter = 0; filter < cutIns[dataIndex].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
        store.setFilterID(filterID, seriesIndex, filter);
        
        if (filterModels[dataIndex] != null && filter < filterModels[dataIndex].size()) {
            store.setFilterModel((String) filterModels[dataIndex].get(filter), seriesIndex, filter);
        }
        
        store.setTransmittanceRangeCutIn((Length) cutIns[dataIndex].get(filter), seriesIndex, filter);
        store.setTransmittanceRangeCutOut((Length) cutOuts[dataIndex].get(filter), seriesIndex, filter);
    }
}

private void adjustCutInsForFilters(int dataIndex) {
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
}

private void populateImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", seriesIndex), seriesIndex);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", seriesIndex, 0), seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[dataIndex], seriesIndex);
    
    store.setImageDescription(descriptions[dataIndex], seriesIndex);
    
    if (acquiredDate[dataIndex] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[dataIndex] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    
    store.setImageName(imageNames[dataIndex].trim(), seriesIndex);
    
    setPhysicalSizes(store, seriesIndex, dataIndex);
    setTimeIncrement(store, seriesIndex, dataIndex);
}

private void setPhysicalSizes(MetadataStore store, int seriesIndex, int dataIndex) {
    Length sizeX = FormatTools.getPhysicalSizeX(physicalSizeXs.get(dataIndex));
    Length sizeY = FormatTools.getPhysicalSizeY(physicalSizeYs.get(dataIndex));
    Length sizeZ = FormatTools.getPhysicalSizeZ(zSteps[dataIndex]);
    
    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, seriesIndex);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, seriesIndex);
    }
    if (sizeZ != null) {
        store.setPixelsPhysicalSizeZ(sizeZ, seriesIndex);
    }
}

private void setTimeIncrement(MetadataStore store, int seriesIndex, int dataIndex) {
    if (tSteps[dataIndex] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[dataIndex], UNITS.SECOND), seriesIndex);
    }
}

private void populateDetectors(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<String> detectors = detectorModels[dataIndex];
    if (detectors == null) {
        return;
    }
    
    int nextChannel = 0;
    int start = detectors.size() - getEffectiveSizeC();
    if (start < 0) {
        start = 0;
    }
    
    for (int detector=start; detector<detectors.size(); detector++) {
        int dIndex = detector - start;
        String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
        store.setDetectorID(detectorID, seriesIndex, dIndex);
        store.setDetectorModel((String) detectors.get(detector), seriesIndex, dIndex);

        store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
        store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);

        if (activeDetector[dataIndex] != null) {
            int detectorIndex =
                activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
            if (detectorIndex >= 0 &&
                detectorIndex < activeDetector[dataIndex].size() &&
                (Boolean) activeDetector[dataIndex].get(detectorIndex) &&
                detectorOffsets[dataIndex] != null &&
                nextChannel < detectorOffsets[dataIndex].length)
            {
                store.setDetectorOffset(
                    detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
            }
        }
    }
}

private void populateChannels(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 :
        activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;

    int nextFilter = 0;
    int nextFilterDetector = 0;

    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 1) &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 2))
    {
        nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();

        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            nextFilter += filterModels[dataIndex].size();
        }
    }

    for (int c=0; c<getEffectiveSizeC(); c++) {
        if (activeDetectors != null) {
            while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
                !(Boolean) activeDetectors.get(nextDetector))
            {
                nextDetector++;
            }
            if (nextDetector < activeDetectors.size() && detectorModels[dataIndex] != null &&
                nextDetector - firstDetector < detectorModels[dataIndex].size())
            {
                String detectorID = MetadataTools.createLSID(
                    "Detector", seriesIndex, nextDetector - firstDetector);
                store.setDetectorSettingsID(detectorID, seriesIndex, c);
                nextDetector++;

                if (detectorOffsets[dataIndex] != null &&
                    c < detectorOffsets[dataIndex].length)
                {
                    store.setDetectorSettingsOffset(detectorOffsets[dataIndex][c], seriesIndex, c);
                }

                if (gains[dataIndex] != null) {
                    store.setDetectorSettingsGain(gains[dataIndex][c], seriesIndex, c);
                }
            }
        }

        if (channelNames[dataIndex] != null) {
            store.setChannelName(channelNames[dataIndex][c], seriesIndex, c);
        }
        if (pinholes[dataIndex] != null) {
            store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, c);
        }
        if (exWaves[dataIndex] != null) {
            if (exWaves[dataIndex][c] != null && exWaves[dataIndex][c] > 1) {
                Length ex =
                    FormatTools.getExcitationWavelength(exWaves[dataIndex][c]);
                if (ex != null) {
                    store.setChannelExcitationWavelength(ex, seriesIndex, c);
                }
            }
        }

        // channel coloring is implicit if the image is stored as RGB
        Color channelColor = getChannelColor(realChannel[dataIndex][c]);
        if (!isRGB()) {
            store.setChannelColor(channelColor, seriesIndex, c);
        }

        if (channelColor.getValue() != -1 && nextFilter >= 0) {
            if (nextDetector - firstDetector != getSizeC() &&
                cutIns[dataIndex] != null && nextDetector >= cutIns[dataIndex].size())
            {
                while (nextFilterDetector < firstDetector) {
                    String filterID =
                        MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                    store.setFilterID(filterID, seriesIndex, nextFilter);

                    nextFilterDetector++;
                    nextFilter++;
                }
            }
            while (activeDetectors != null &&
                nextFilterDetector < activeDetectors.size() &&
                !(Boolean) activeDetectors.get(nextFilterDetector))
            {
                String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                store.setFilterID(filterID, seriesIndex, nextFilter);
                nextFilterDetector++;
                nextFilter++;
            }
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
            store.setFilterID(filterID, seriesIndex, nextFilter);
            store.setLightPathEmissionFilterRef(filterID, seriesIndex, c, 0);
            nextFilterDetector++;
            nextFilter++;
        }
    }
    
    populateLaserSettings(store, seriesIndex, dataIndex);
}

private void populateLaserSettings(MetadataStore store, int seriesIndex, int dataIndex) throws FormatException {
    final List<Double> lasers = laserWavelength[dataIndex];
    final List<Double> laserIntensities = laserIntensity[dataIndex];

    final List<Boolean> active = laserActive[dataIndex];
    final List<Boolean> frap = laserFrap[dataIndex];
    int nextChannel = 0;

    if (lasers != null) {
        int laserIndex = 0;
        while (laserIndex < lasers.size()) {
            if ((Double) lasers.get(laserIndex) == 0) {
                lasers.remove(laserIndex);
            }
            else {
                laserIndex++;
            }
        }

        for (int laser=0; laser<lasers.size(); laser++) {
            String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
            store.setLaserID(id, seriesIndex, laser);
            store.setLaserType(LaserType.OTHER, seriesIndex, laser);
            store.setLaserLaserMedium(LaserMedium.OTHER, seriesIndex, laser);
            Double wavelength = (Double) lasers.get(laser);
            Length wave = FormatTools.getWavelength(wavelength);
            if (wave != null) {
                store.setLaserWavelength(wave, seriesIndex, laser);
            }
        }

        Set<Integer> ignoredChannels = new HashSet<Integer>();
        final List<Integer> validIntensities = new ArrayList<Integer>();
        int size = lasers.size();
        int channel = 0;
        Set<Integer> channels = new HashSet<Integer>();

        for (int laser=0; laser<laserIntensities.size(); laser++) {
            double intensity = (Double) laserIntensities.get(laser);
            channel = laser/size;
            if (intensity < 100) {
                validIntensities.add(laser);
                channels.add(channel);
            }
            ignoredChannels.add(channel);
        }
        //remove channels w/o valid intensities
        ignoredChannels.removeAll(channels);
        //remove entries if channel has 2 wavelengths
        //e.g. 30% 458 70% 633
        int s = validIntensities.size();

        int jj;
        Set<Integer> toRemove = new HashSet<Integer>();

        int as = active.size();
        for (int j = 0; j < s; j++) {
            if (j < as && !(Boolean) active.get(j)) {
                toRemove.add(validIntensities.get(j));
            }
            jj = j+1;
            if (jj < s) {
                int v = validIntensities.get(j)/size;
                int vv = validIntensities.get(jj)/size;
                if (vv == v) {//do not consider that channel.
                    toRemove.add(validIntensities.get(j));
                    toRemove.add(validIntensities.get(jj));
                    ignoredChannels.add(j);
                }
            }
        }
        if (toRemove.size() > 0) {
            validIntensities.removeAll(toRemove);
        }

        boolean noNames = true;
        if (channelNames[dataIndex] != null) {
            for (String name : channelNames[dataIndex]) {
                if (name != null && !name.equals("")) {
                    noNames = false;
                    break;
                }
            }
        }
        if (!noNames && frap != null) { //only use name for frap.
            for (int k = 0; k < frap.size(); k++) {
                if (!frap.get(k)) {
                    noNames = true;
                    break;
                }
            }
        }

        int nextFilter = 0;
        //int nextFilter = cutIns[dataIndex].size() - getEffectiveSizeC();
        for (int k=0; k<validIntensities.size(); k++, nextChannel++) {
            int laserArrayIndex = validIntensities.get(k);
            double intensity = (Double) laserIntensities.get(laserArrayIndex);
            int laser = laserArrayIndex % lasers.size();
            Double wavelength = (Double) lasers.get(laser);
            if (wavelength != 0) {
                while (ignoredChannels.contains(nextChannel)) {
                    nextChannel++;
                }
                while (channelNames != null && nextChannel < getEffectiveSizeC() &&
                    channelNames[dataIndex] != null &&
                    ((channelNames[dataIndex][nextChannel] == null ||
                    channelNames[dataIndex][nextChannel].equals("")) && !noNames))
                {
                    nextChannel++;
                }
                if (nextChannel < getEffectiveSizeC()) {
                    String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
                    store.setChannelLightSourceSettingsID(id, seriesIndex, nextChannel);
                    store.setChannelLightSourceSettingsAttenuation(
                        new PercentFraction((float) intensity / 100f), seriesIndex, nextChannel);

                    Length ex = FormatTools.getExcitationWavelength(wavelength);
                    if (ex != null) {
                        store.setChannelExcitationWavelength(ex, seriesIndex, nextChannel);
                    }

                    if (wavelength > 0) {
                        if (cutIns[dataIndex] == null || nextFilter >= cutIns[dataIndex].size())
                        {
                            continue;
                        }
                        Double cutIn =
                            ((Length) cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER).doubleValue();
                        while (cutIn - wavelength > 20) {
                            nextFilter++;
                            if (nextFilter < cutIns[dataIndex].size()) {
                                cutIn = ((Length)
                                    cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER).doubleValue();
                            }
                            else {
                                break;
                            }
                        }
                        if (nextFilter < cutIns[dataIndex].size()) {
                            String fid =
                                MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                            //store.setLightPathEmissionFilterRef(fid, seriesIndex, nextChannel, 0);
                            nextFilter++;
                        }
                    }
                }
            }
        }
    }
}

private void populatePlanes(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        populateSinglePlane(store, seriesIndex, dataIndex, image);
    }
}

private void populateSinglePlane(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    Length xPos = calculateXPosition(dataIndex);
    Length yPos = calculateYPosition(dataIndex);
    
    if (swapXY[dataIndex]) {
        Length temp = xPos;
        xPos = yPos;
        yPos = temp;
    }
    
    xPos = checkFlip(flipX[dataIndex], xPos);
    yPos = checkFlip(flipY[dataIndex], yPos);
    
    store.setPlanePositionX(xPos, seriesIndex, imageIndex);
    store.setPlanePositionY(yPos, seriesIndex, imageIndex);
    store.setPlanePositionZ(posZ[dataIndex], seriesIndex, imageIndex);
    
    setPlaneTimestamp(store, seriesIndex, dataIndex, imageIndex);
    setPlaneExposureTime(store, seriesIndex, dataIndex, imageIndex);
}

private Length calculateXPosition(int dataIndex) {
    if (dataIndex < fieldPosX.size() && fieldPosX.get(dataIndex) != null) {
        return fieldPosX.get(dataIndex);
    }
    return posX[dataIndex];
}

private Length calculateYPosition(int dataIndex) {
    if (dataIndex < fieldPosY.size() && fieldPosY.get(dataIndex) != null) {
        return fieldPosY.get(dataIndex);
    }
    return posY[dataIndex];
}

private void setPlaneTimestamp(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (timestamps[dataIndex] != null && timestamps[dataIndex][imageIndex] != null) {
        double timestamp = timestamps[dataIndex][imageIndex];
        
        if (timestamps[dataIndex][0] == acquiredDate[dataIndex]) {
            timestamp -= acquiredDate[dataIndex];
        } else if (timestamp == acquiredDate[dataIndex] && imageIndex > 0) {
            timestamp = timestamps[dataIndex][0];
        }
        
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, imageIndex);
    }
}

private void setPlaneExposureTime(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (expTimes[dataIndex] != null) {
        int channel = getZCTCoords(imageIndex)[1];
        if (expTimes[dataIndex][channel] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][channel], UNITS.SECOND), 
                                      seriesIndex, imageIndex);
        }
    }
}

private void populateROIs(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}