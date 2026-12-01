private void initMetadata(String xml) throws FormatException, IOException {
    verifyOMEXMLService();

    MetadataStore store = makeFilterMetadata();
    Element root = getMetadataRoot(wrapAndSanitizeXML(xml));
    translateMetadata(root);

    addImageNameMetadata();
    initializeRealChannels();
    MetadataTools.populatePixels(store, this, true, false);

    int roiCount = 0;
    for (int series = 0; series < getSeriesCount(); series++) {
      setSeries(series);
      int metadataIndex = getTileIndex(series);

      String instrumentID =
        MetadataTools.createLSID("Instrument", series);
      String objectiveID =
        MetadataTools.createLSID("Objective", series, 0);

      populateInstrumentMetadata(
        store, series, metadataIndex, instrumentID, objectiveID);
      populateFilterMetadata(store, series, metadataIndex);
      populateLaserMetadata(store, series, metadataIndex);
      populateImageMetadata(
        store, series, metadataIndex, instrumentID, objectiveID);
      populateDetectorMetadata(store, series, metadataIndex);
      populateChannelMetadata(store, series, metadataIndex);
      populatePlaneMetadata(store, series, metadataIndex);

      roiCount = populateROIMetadata(
        store, series, metadataIndex, roiCount);
    }

    setSeries(0);
  }

  private void verifyOMEXMLService() throws FormatException {
    try {
      ServiceFactory factory = new ServiceFactory();
      OMEXMLService service = factory.getInstance(OMEXMLService.class);
      service.createOMEXMLMetadata();
    }
    catch (DependencyException | ServiceException exc) {
      throw new FormatException("Could not create OME-XML store.", exc);
    }
  }

  private String wrapAndSanitizeXML(String xml) {
    String wrapped =
      "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" +
      xml + "</LEICA>";
    String sanitized = XMLTools.sanitizeXML(wrapped);
    LOGGER.trace(sanitized);
    return sanitized;
  }

  private void addImageNameMetadata() {
    for (int series = 0; series < imageNames.length; series++) {
      setSeries(series);
      addSeriesMeta("Image name", imageNames[series]);
    }
    setSeries(0);
  }

  private void initializeRealChannels() {
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int series = 0; series < core.size(); series++) {
      int metadataIndex = getTileIndex(series);
      if (realChannel[metadataIndex] != null) {
        continue;
      }

      CoreMetadata metadata = core.get(series);
      realChannel[metadataIndex] = new int[metadata.sizeC];

      for (int channel = 0; channel < metadata.sizeC; channel++) {
        String lut = nextLut < lutNames.size() ?
          lutNames.get(nextLut++).toLowerCase() : "";
        if (!CHANNEL_PRIORITIES.containsKey(lut)) {
          lut = "";
        }
        realChannel[metadataIndex][channel] =
          CHANNEL_PRIORITIES.get(lut).intValue();
      }
    }
  }

  private void populateInstrumentMetadata(
    MetadataStore store, int series, int index,
    String instrumentID, String objectiveID)
  {
    store.setInstrumentID(instrumentID, series);
    store.setMicroscopeModel(microscopeModels[index], series);
    store.setMicroscopeType(
      MetadataTools.getMicroscopeType("Other"), series);

    store.setObjectiveID(objectiveID, series, 0);
    store.setObjectiveLensNA(lensNA[index], series, 0);
    store.setObjectiveSerialNumber(serialNumber[index], series, 0);
    if (magnification[index] != null) {
      store.setObjectiveNominalMagnification(
        magnification[index], series, 0);
    }
    store.setObjectiveImmersion(
      MetadataTools.getImmersion(immersions[index]), series, 0);
    store.setObjectiveCorrection(
      MetadataTools.getCorrection(corrections[index]), series, 0);
    store.setObjectiveModel(objectiveModels[index], series, 0);
  }

  private void populateFilterMetadata(
    MetadataStore store, int series, int index)
  {
    if (cutIns[index] == null || filterModels[index] == null) {
      return;
    }

    trimExcessCutIns(index);

    for (int filter = 0; filter < cutIns[index].size(); filter++) {
      String filterID =
        MetadataTools.createLSID("Filter", series, filter);
      store.setFilterID(filterID, series, filter);

      if (filter < filterModels[index].size()) {
        store.setFilterModel(
          (String) filterModels[index].get(filter), series, filter);
      }

      store.setTransmittanceRangeCutIn(
        (Length) cutIns[index].get(filter), series, filter);

      if (cutOuts[index] != null && filter < cutOuts[index].size()) {
        store.setTransmittanceRangeCutOut(
          (Length) cutOuts[index].get(filter), series, filter);
      }
    }
  }

  private void trimExcessCutIns(int index) {
    int filterCount = filterModels[index].size();
    if (cutIns[index].size() < filterCount * 2) {
      return;
    }

    int excess = cutIns[index].size() - filterCount;
    for (int i = 0; i < excess; i++) {
      cutIns[index].remove(filterCount);
    }
  }

  private void populateLaserMetadata(
    MetadataStore store, int series, int index)
  {
    List<Double> lasers = laserWavelength[index];
    if (lasers == null) {
      return;
    }

    removeZeroWavelengths(lasers);
    createLaserMetadata(store, series, lasers);

    if (lasers.isEmpty() || laserIntensity[index] == null) {
      return;
    }

    List<Double> intensities = laserIntensity[index];
    List<Boolean> active = laserActive[index];
    Set<Integer> ignoredChannels = new HashSet<Integer>();
    List<Integer> validIntensities = findValidLaserIntensities(
      lasers.size(), intensities, ignoredChannels);

    removeInactiveAndAmbiguousLasers(
      lasers.size(), validIntensities, active, ignoredChannels);

    boolean noNames = shouldIgnoreChannelNames(index, laserFrap[index]);
    applyLaserSettings(
      store, series, index, lasers, intensities,
      validIntensities, ignoredChannels, noNames);
  }

  private void removeZeroWavelengths(List<Double> lasers) {
    Iterator<Double> iterator = lasers.iterator();
    while (iterator.hasNext()) {
      Double wavelength = iterator.next();
      if (wavelength != null && wavelength.doubleValue() == 0) {
        iterator.remove();
      }
    }
  }

  private void createLaserMetadata(
    MetadataStore store, int series, List<Double> lasers)
  {
    for (int laser = 0; laser < lasers.size(); laser++) {
      String laserID =
        MetadataTools.createLSID("LightSource", series, laser);
      store.setLaserID(laserID, series, laser);
      store.setLaserType(LaserType.OTHER, series, laser);
      store.setLaserLaserMedium(LaserMedium.OTHER, series, laser);

      Length wavelength = FormatTools.getWavelength(lasers.get(laser));
      if (wavelength != null) {
        store.setLaserWavelength(wavelength, series, laser);
      }
    }
  }

  private List<Integer> findValidLaserIntensities(
    int laserCount, List<Double> intensities,
    Set<Integer> ignoredChannels)
  {
    List<Integer> valid = new ArrayList<Integer>();
    Set<Integer> channelsWithValidIntensity = new HashSet<Integer>();

    for (int i = 0; i < intensities.size(); i++) {
      int channel = i / laserCount;
      Double value = intensities.get(i);
      if (value != null && value.doubleValue() < 100) {
        valid.add(i);
        channelsWithValidIntensity.add(channel);
      }
      ignoredChannels.add(channel);
    }

    ignoredChannels.removeAll(channelsWithValidIntensity);
    return valid;
  }

  private void removeInactiveAndAmbiguousLasers(
    int laserCount, List<Integer> valid,
    List<Boolean> active, Set<Integer> ignoredChannels)
  {
    Set<Integer> toRemove = new HashSet<Integer>();

    for (int i = 0; i < valid.size(); i++) {
      if (active != null && i < active.size() &&
        !Boolean.TRUE.equals(active.get(i)))
      {
        toRemove.add(valid.get(i));
      }

      int next = i + 1;
      if (next < valid.size()) {
        int channel = valid.get(i) / laserCount;
        int nextChannel = valid.get(next) / laserCount;
        if (channel == nextChannel) {
          toRemove.add(valid.get(i));
          toRemove.add(valid.get(next));
          ignoredChannels.add(i);
        }
      }
    }

    valid.removeAll(toRemove);
  }

  private boolean shouldIgnoreChannelNames(
    int index, List<Boolean> frap)
  {
    boolean noNames = true;
    if (channelNames[index] != null) {
      for (String name : channelNames[index]) {
        if (name != null && !name.isEmpty()) {
          noNames = false;
          break;
        }
      }
    }

    if (!noNames && frap != null) {
      for (Boolean enabled : frap) {
        if (!Boolean.TRUE.equals(enabled)) {
          return true;
        }
      }
    }
    return noNames;
  }

  private void applyLaserSettings(
    MetadataStore store, int series, int index,
    List<Double> lasers, List<Double> intensities,
    List<Integer> validIntensities,
    Set<Integer> ignoredChannels, boolean noNames)
  {
    int nextChannel = 0;
    int nextFilter = 0;

    for (Integer laserArrayIndex : validIntensities) {
      nextChannel = findNextLaserChannel(
        index, nextChannel, ignoredChannels, noNames);

      int laser = laserArrayIndex % lasers.size();
      Double wavelength = lasers.get(laser);
      Double intensity = intensities.get(laserArrayIndex);

      if (wavelength != null && wavelength.doubleValue() != 0 &&
        nextChannel < getEffectiveSizeC())
      {
        setChannelLaserMetadata(
          store, series, nextChannel, laser, wavelength, intensity);
        nextFilter = advanceLaserFilter(index, nextFilter, wavelength);
      }

      nextChannel++;
    }
  }

  private int findNextLaserChannel(
    int index, int channel, Set<Integer> ignoredChannels,
    boolean noNames)
  {
    while (ignoredChannels.contains(channel)) {
      channel++;
    }

    while (!noNames &&
      channel < getEffectiveSizeC() &&
      channelNames[index] != null &&
      (channelNames[index][channel] == null ||
       channelNames[index][channel].isEmpty()))
    {
      channel++;
    }
    return channel;
  }

  private void setChannelLaserMetadata(
    MetadataStore store, int series, int channel, int laser,
    Double wavelength, Double intensity)
  {
    String laserID =
      MetadataTools.createLSID("LightSource", series, laser);
    store.setChannelLightSourceSettingsID(laserID, series, channel);
    store.setChannelLightSourceSettingsAttenuation(
      new PercentFraction(intensity.floatValue() / 100f),
      series, channel);

    Length excitation =
      FormatTools.getExcitationWavelength(wavelength);
    if (excitation != null) {
      store.setChannelExcitationWavelength(
        excitation, series, channel);
    }
  }

  private int advanceLaserFilter(
    int index, int nextFilter, double wavelength)
  {
    if (wavelength <= 0 || cutIns[index] == null ||
      nextFilter >= cutIns[index].size())
    {
      return nextFilter;
    }

    double cutIn = getCutInNanometers(index, nextFilter);
    while (cutIn - wavelength > 20) {
      nextFilter++;
      if (nextFilter >= cutIns[index].size()) {
        return nextFilter;
      }
      cutIn = getCutInNanometers(index, nextFilter);
    }
    return nextFilter + 1;
  }

  private double getCutInNanometers(int index, int filter) {
    return ((Length) cutIns[index].get(filter))
      .value(UNITS.NANOMETER).doubleValue();
  }

  private void populateImageMetadata(
    MetadataStore store, int series, int index,
    String instrumentID, String objectiveID)
  {
    store.setImageInstrumentRef(instrumentID, series);
    store.setObjectiveSettingsID(objectiveID, series);
    store.setObjectiveSettingsRefractiveIndex(
      refractiveIndex[index], series);

    store.setImageDescription(descriptions[index], series);
    if (acquiredDate[index] > 0) {
      String date = DateTools.convertDate(
        (long) (acquiredDate[index] * 1000),
        DateTools.COBOL, DateTools.ISO8601_FORMAT, false);
      store.setImageAcquisitionDate(new Timestamp(date), series);
    }

    store.setImageName(imageNames[index].trim(), series);
    setPixelDimensions(store, series, index);
  }

  private void setPixelDimensions(
    MetadataStore store, int series, int index)
  {
    Length sizeX =
      FormatTools.getPhysicalSizeX(physicalSizeXs.get(index));
    Length sizeY =
      FormatTools.getPhysicalSizeY(physicalSizeYs.get(index));
    Length sizeZ = FormatTools.getPhysicalSizeZ(zSteps[index]);

    if (sizeX != null) {
      store.setPixelsPhysicalSizeX(sizeX, series);
    }
    if (sizeY != null) {
      store.setPixelsPhysicalSizeY(sizeY, series);
    }
    if (sizeZ != null) {
      store.setPixelsPhysicalSizeZ(sizeZ, series);
    }
    if (tSteps[index] != null) {
      store.setPixelsTimeIncrement(
        new Time(tSteps[index], UNITS.SECOND), series);
    }
  }

  private void populateDetectorMetadata(
    MetadataStore store, int series, int index)
  {
    List<String> detectors = detectorModels[index];
    if (detectors == null) {
      return;
    }

    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    int nextChannel = 0;

    for (int detector = start; detector < detectors.size(); detector++) {
      int detectorIndex = detector - start;
      String detectorID =
        MetadataTools.createLSID("Detector", series, detectorIndex);

      store.setDetectorID(detectorID, series, detectorIndex);
      store.setDetectorModel(
        detectors.get(detector), series, detectorIndex);
      store.setDetectorZoom(zooms[index], series, detectorIndex);
      store.setDetectorType(
        DetectorType.PMT, series, detectorIndex);

      if (isActiveDetector(index, detectorIndex) &&
        detectorOffsets[index] != null &&
        nextChannel < detectorOffsets[index].length)
      {
        store.setDetectorOffset(
          detectorOffsets[index][nextChannel++],
          series, detectorIndex);
      }
    }
  }

  private boolean isActiveDetector(int index, int detectorIndex) {
    List<Boolean> active = activeDetector[index];
    if (active == null) {
      return false;
    }

    int activeIndex =
      active.size() - getEffectiveSizeC() + detectorIndex;
    return activeIndex >= 0 &&
      activeIndex < active.size() &&
      Boolean.TRUE.equals(active.get(activeIndex));
  }

  private void populateChannelMetadata(
    MetadataStore store, int series, int index)
  {
    ChannelState state = createChannelState(index);

    for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
      assignDetectorToChannel(
        store, series, index, channel, state);
      setBasicChannelMetadata(
        store, series, index, channel);
      assignEmissionFilter(
        store, series, index, channel, state);
    }
  }

  private ChannelState createChannelState(int index) {
    ChannelState state = new ChannelState();
    List<Boolean> active = activeDetector[index];

    state.firstDetector = active == null ?
      0 : active.size() - getEffectiveSizeC();
    state.nextDetector = state.firstDetector;

    if (active != null && cutIns[index] != null &&
      active.size() > cutIns[index].size() &&
      active.size() >= 2 &&
      Boolean.TRUE.equals(active.get(active.size() - 1)) &&
      Boolean.TRUE.equals(active.get(active.size() - 2)))
    {
      state.nextFilterDetector =
        active.size() - cutIns[index].size();

      if (filterModels[index] != null &&
        cutIns[index].size() > filterModels[index].size())
      {
        state.nextFilterDetector += filterModels[index].size();
        state.nextFilter += filterModels[index].size();
      }
    }

    return state;
  }

  private void assignDetectorToChannel(
    MetadataStore store, int series, int index,
    int channel, ChannelState state)
  {
    List<Boolean> active = activeDetector[index];
    List<String> detectors = detectorModels[index];
    if (active == null) {
      return;
    }

    while (state.nextDetector >= 0 &&
      state.nextDetector < active.size() &&
      !Boolean.TRUE.equals(active.get(state.nextDetector)))
    {
      state.nextDetector++;
    }

    int detectorIndex = state.nextDetector - state.firstDetector;
    if (state.nextDetector >= active.size() ||
      detectors == null ||
      detectorIndex < 0 ||
      detectorIndex >= detectors.size())
    {
      return;
    }

    String detectorID =
      MetadataTools.createLSID("Detector", series, detectorIndex);
    store.setDetectorSettingsID(detectorID, series, channel);
    state.nextDetector++;

    if (detectorOffsets[index] != null &&
      channel < detectorOffsets[index].length)
    {
      store.setDetectorSettingsOffset(
        detectorOffsets[index][channel], series, channel);
    }

    if (gains[index] != null && channel < gains[index].length) {
      store.setDetectorSettingsGain(
        gains[index][channel], series, channel);
    }
  }

  private void setBasicChannelMetadata(
    MetadataStore store, int series, int index, int channel)
  {
    if (channelNames[index] != null &&
      channel < channelNames[index].length)
    {
      store.setChannelName(
        channelNames[index][channel], series, channel);
    }

    if (pinholes[index] != null) {
      store.setChannelPinholeSize(
        new Length(pinholes[index], UNITS.MICROMETER),
        series, channel);
    }

    if (exWaves[index] != null &&
      channel < exWaves[index].length &&
      exWaves[index][channel] != null &&
      exWaves[index][channel] > 1)
    {
      Length excitation =
        FormatTools.getExcitationWavelength(exWaves[index][channel]);
      if (excitation != null) {
        store.setChannelExcitationWavelength(
          excitation, series, channel);
      }
    }

    Color color = getChannelColor(realChannel[index][channel]);
    if (!isRGB()) {
      store.setChannelColor(color, series, channel);
    }
  }

  private void assignEmissionFilter(
    MetadataStore store, int series, int index,
    int channel, ChannelState state)
  {
    Color color = getChannelColor(realChannel[index][channel]);
    if (color.getValue() == -1 || state.nextFilter < 0) {
      return;
    }

    List<Boolean> active = activeDetector[index];

    if (state.nextDetector - state.firstDetector != getSizeC() &&
      cutIns[index] != null &&
      state.nextDetector >= cutIns[index].size())
    {
      while (state.nextFilterDetector < state.firstDetector) {
        createFilter(store, series, state.nextFilter++);
        state.nextFilterDetector++;
      }
    }

    while (active != null &&
      state.nextFilterDetector < active.size() &&
      !Boolean.TRUE.equals(active.get(state.nextFilterDetector)))
    {
      createFilter(store, series, state.nextFilter++);
      state.nextFilterDetector++;
    }

    String filterID =
      createFilter(store, series, state.nextFilter++);
    store.setLightPathEmissionFilterRef(
      filterID, series, channel, 0);
    state.nextFilterDetector++;
  }

  private String createFilter(
    MetadataStore store, int series, int filter)
  {
    String filterID =
      MetadataTools.createLSID("Filter", series, filter);
    store.setFilterID(filterID, series, filter);
    return filterID;
  }

  private void populatePlaneMetadata(
    MetadataStore store, int series, int index)
  {
    for (int image = 0; image < getImageCount(); image++) {
      setPlanePosition(store, series, index, image);
      setPlaneTiming(store, series, index, image);
      setPlaneExposure(store, series, index, image);
    }
  }

  private void setPlanePosition(
    MetadataStore store, int series, int index, int image)
  {
    Length xPosition = posX[index];
    Length yPosition = posY[index];

    if (series < fieldPosX.size() && fieldPosX.get(series) != null) {
      xPosition = fieldPosX.get(series);
    }
    if (series < fieldPosY.size() && fieldPosY.get(series) != null) {
      yPosition = fieldPosY.get(series);
    }

    if (swapXY[index]) {
      Length temporary = xPosition;
      xPosition = yPosition;
      yPosition = temporary;
    }

    xPosition = checkFlip(flipX[index], xPosition);
    yPosition = checkFlip(flipY[index], yPosition);

    if (xPosition != null) {
      store.setPlanePositionX(xPosition, series, image);
    }
    if (yPosition != null) {
      store.setPlanePositionY(yPosition, series, image);
    }
    store.setPlanePositionZ(posZ[index], series, image);
  }

  private void setPlaneTiming(
    MetadataStore store, int series, int index, int image)
  {
    if (timestamps[index] == null ||
      image >= timestamps[index].length ||
      timestamps[index][image] == null)
    {
      return;
    }

    double timestamp = timestamps[index][image];
    if (timestamps[index][0] != null &&
      timestamps[index][0] == acquiredDate[index])
    {
      timestamp -= acquiredDate[index];
    }
    else if (timestamp == acquiredDate[index] && image > 0 &&
      timestamps[index][0] != null)
    {
      timestamp = timestamps[index][0];
    }

    store.setPlaneDeltaT(
      new Time(timestamp, UNITS.SECOND), series, image);
  }

  private void setPlaneExposure(
    MetadataStore store, int series, int index, int image)
  {
    if (expTimes[index] == null) {
      return;
    }

    int channel = getZCTCoords(image)[1];
    if (channel < expTimes[index].length &&
      expTimes[index][channel] != null)
    {
      store.setPlaneExposureTime(
        new Time(expTimes[index][channel], UNITS.SECOND),
        series, image);
    }
  }

  private int populateROIMetadata(
    MetadataStore store, int series, int index, int roiCount)
  {
    if (imageROIs[index] == null) {
      return roiCount;
    }

    for (int roi = 0; roi < imageROIs[index].length; roi++) {
      if (imageROIs[index][roi] != null) {
        imageROIs[index][roi].storeROI(
          store, series, roiCount++, roi);
      }
    }
    return roiCount;
  }

  private static final class ChannelState {
    private int firstDetector;
    private int nextDetector;
    private int nextFilter;
    private int nextFilterDetector;
  }