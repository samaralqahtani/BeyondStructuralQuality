private void initMetadata(String xml) throws FormatException, IOException {
  verifyOMEXMLService();
  MetadataStore store = makeFilterMetadata();

  String wrappedXml = "<?xml version=\"1.0\" encoding=\"" + ENCODING +
    "\"?><LEICA>" + xml + "</LEICA>";
  wrappedXml = XMLTools.sanitizeXML(wrappedXml);
  LOGGER.trace(wrappedXml);

  translateMetadata(getMetadataRoot(wrappedXml));
  addImageNameMetadata();
  initializeRealChannels();

  MetadataTools.populatePixels(store, this, true, false);

  int roiCount = 0;
  for (int series = 0; series < getSeriesCount(); series++) {
    roiCount = populateSeriesMetadata(store, series, roiCount);
  }
}

private void verifyOMEXMLService() throws FormatException {
  try {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
  }
  catch (DependencyException | ServiceException e) {
    throw new FormatException("Could not create OME-XML store.", e);
  }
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
    int index = getTileIndex(series);
    if (realChannel[index] != null) {
      continue;
    }

    CoreMetadata metadata = core.get(series);
    realChannel[index] = new int[metadata.sizeC];

    for (int channel = 0; channel < metadata.sizeC; channel++) {
      String lut = nextLut < lutNames.size()
        ? lutNames.get(nextLut++).toLowerCase()
        : "";

      if (!CHANNEL_PRIORITIES.containsKey(lut)) {
        lut = "";
      }
      realChannel[index][channel] = CHANNEL_PRIORITIES.get(lut);
    }
  }
}

private int populateSeriesMetadata(
  MetadataStore store, int series, int roiCount) throws FormatException
{
  setSeries(series);
  int index = getTileIndex(series);

  String instrumentID = populateInstrumentMetadata(store, series, index);
  String objectiveID = populateObjectiveMetadata(store, series, index);

  populateFilterMetadata(store, series, index);
  populateLaserMetadata(store, series, index);

  store.setImageInstrumentRef(instrumentID, series);
  store.setObjectiveSettingsID(objectiveID, series);
  store.setObjectiveSettingsRefractiveIndex(refractiveIndex[index], series);

  populateImageMetadata(store, series, index);
  populateDetectorMetadata(store, series, index);
  populateChannelMetadata(store, series, index);
  populatePlaneMetadata(store, series, index);

  return populateROIMetadata(store, series, index, roiCount);
}

private String populateInstrumentMetadata(
  MetadataStore store, int series, int index)
{
  String instrumentID = MetadataTools.createLSID("Instrument", series);
  store.setInstrumentID(instrumentID, series);
  store.setMicroscopeModel(microscopeModels[index], series);
  store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), series);
  return instrumentID;
}

private String populateObjectiveMetadata(
  MetadataStore store, int series, int index)
{
  String objectiveID = MetadataTools.createLSID("Objective", series, 0);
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
  return objectiveID;
}

@SuppressWarnings("unchecked")
private void populateFilterMetadata(
  MetadataStore store, int series, int index)
{
  List<Length> cutInValues = cutIns[index];
  List<Length> cutOutValues = cutOuts[index];
  List<String> models = filterModels[index];

  if (cutInValues == null || models == null) {
    return;
  }

  if (cutInValues.size() >= models.size() * 2) {
    int excess = cutInValues.size() - models.size();
    for (int i = 0; i < excess; i++) {
      cutInValues.remove(models.size());
    }
  }

  for (int filter = 0; filter < cutInValues.size(); filter++) {
    String filterID = MetadataTools.createLSID(
      "Filter", series, filter);
    store.setFilterID(filterID, series, filter);

    if (filter < models.size()) {
      store.setFilterModel(models.get(filter), series, filter);
    }

    store.setTransmittanceRangeCutIn(
      cutInValues.get(filter), series, filter);
    store.setTransmittanceRangeCutOut(
      cutOutValues.get(filter), series, filter);
  }
}

@SuppressWarnings("unchecked")
private void populateLaserMetadata(
  MetadataStore store, int series, int index) throws FormatException
{
  List<Double> lasers = laserWavelength[index];
  if (lasers == null) {
    return;
  }

  removeZeroWavelengths(lasers);
  createLaserMetadata(store, series, lasers);

  if (lasers.isEmpty()) {
    return;
  }

  List<Double> intensities = laserIntensity[index];
  List<Boolean> active = laserActive[index];
  List<Boolean> frap = laserFrap[index];

  Set<Integer> ignoredChannels = new HashSet<Integer>();
  List<Integer> validIntensities = findValidLaserIntensities(
    lasers, intensities, ignoredChannels);

  removeInactiveAndAmbiguousIntensities(
    validIntensities, active, lasers.size(), ignoredChannels);

  boolean noNames = hasNoUsableChannelNames(index, frap);
  applyLaserSettings(
    store, series, index, lasers, intensities, validIntensities,
    ignoredChannels, noNames);
}

private void removeZeroWavelengths(List<Double> lasers) {
  Iterator<Double> iterator = lasers.iterator();
  while (iterator.hasNext()) {
    if (iterator.next() == 0) {
      iterator.remove();
    }
  }
}

private void createLaserMetadata(
  MetadataStore store, int series, List<Double> lasers)
  throws FormatException
{
  for (int laser = 0; laser < lasers.size(); laser++) {
    String id = MetadataTools.createLSID(
      "LightSource", series, laser);
    store.setLaserID(id, series, laser);
    store.setLaserType(LaserType.OTHER, series, laser);
    store.setLaserLaserMedium(LaserMedium.OTHER, series, laser);

    Length wavelength = FormatTools.getWavelength(lasers.get(laser));
    if (wavelength != null) {
      store.setLaserWavelength(wavelength, series, laser);
    }
  }
}

private List<Integer> findValidLaserIntensities(
  List<Double> lasers, List<Double> intensities,
  Set<Integer> ignoredChannels)
{
  List<Integer> valid = new ArrayList<Integer>();
  Set<Integer> channelsWithValidIntensity = new HashSet<Integer>();
  int laserCount = lasers.size();

  for (int i = 0; i < intensities.size(); i++) {
    int channel = i / laserCount;
    if (intensities.get(i) < 100) {
      valid.add(i);
      channelsWithValidIntensity.add(channel);
    }
    ignoredChannels.add(channel);
  }

  ignoredChannels.removeAll(channelsWithValidIntensity);
  return valid;
}

private void removeInactiveAndAmbiguousIntensities(
  List<Integer> validIntensities, List<Boolean> active,
  int laserCount, Set<Integer> ignoredChannels)
{
  Set<Integer> toRemove = new HashSet<Integer>();

  for (int i = 0; i < validIntensities.size(); i++) {
    if (i < active.size() && !active.get(i)) {
      toRemove.add(validIntensities.get(i));
    }

    int next = i + 1;
    if (next < validIntensities.size()) {
      int channel = validIntensities.get(i) / laserCount;
      int nextChannel = validIntensities.get(next) / laserCount;

      if (channel == nextChannel) {
        toRemove.add(validIntensities.get(i));
        toRemove.add(validIntensities.get(next));
        ignoredChannels.add(i);
      }
    }
  }

  validIntensities.removeAll(toRemove);
}

private boolean hasNoUsableChannelNames(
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
    for (Boolean isFrap : frap) {
      if (!isFrap) {
        return true;
      }
    }
  }

  return noNames;
}

@SuppressWarnings("unchecked")
private void applyLaserSettings(
  MetadataStore store, int series, int index, List<Double> lasers,
  List<Double> intensities, List<Integer> validIntensities,
  Set<Integer> ignoredChannels, boolean noNames)
  throws FormatException
{
  int nextChannel = 0;
  int nextFilter = 0;
  List<Length> cutInValues = cutIns[index];

  for (Integer intensityIndex : validIntensities) {
    double intensity = intensities.get(intensityIndex);
    int laser = intensityIndex % lasers.size();
    double wavelength = lasers.get(laser);

    if (wavelength != 0) {
      nextChannel = findNextLaserChannel(
        index, nextChannel, ignoredChannels, noNames);

      if (nextChannel < getEffectiveSizeC()) {
        setChannelLaserMetadata(
          store, series, nextChannel, laser, wavelength, intensity);
        nextFilter = findNextLaserFilter(
          cutInValues, nextFilter, wavelength);
      }
    }

    nextChannel++;
  }
}

private int findNextLaserChannel(
  int index, int nextChannel, Set<Integer> ignoredChannels,
  boolean noNames) throws FormatException
{
  while (ignoredChannels.contains(nextChannel)) {
    nextChannel++;
  }

  while (nextChannel < getEffectiveSizeC() &&
    channelNames[index] != null &&
    isEmpty(channelNames[index][nextChannel]) &&
    !noNames)
  {
    nextChannel++;
  }

  return nextChannel;
}

private boolean isEmpty(String value) {
  return value == null || value.isEmpty();
}

private void setChannelLaserMetadata(
  MetadataStore store, int series, int channel, int laser,
  double wavelength, double intensity) throws FormatException
{
  String id = MetadataTools.createLSID("LightSource", series, laser);
  store.setChannelLightSourceSettingsID(id, series, channel);
  store.setChannelLightSourceSettingsAttenuation(
    new PercentFraction((float) intensity / 100f), series, channel);

  Length excitation = FormatTools.getExcitationWavelength(wavelength);
  if (excitation != null) {
    store.setChannelExcitationWavelength(
      excitation, series, channel);
  }
}

private int findNextLaserFilter(
  List<Length> cutInValues, int nextFilter, double wavelength)
{
  if (wavelength <= 0 ||
    cutInValues == null ||
    nextFilter >= cutInValues.size())
  {
    return nextFilter;
  }

  double cutIn = cutInValues.get(nextFilter)
    .value(UNITS.NANOMETER).doubleValue();

  while (cutIn - wavelength > 20) {
    nextFilter++;
    if (nextFilter >= cutInValues.size()) {
      return nextFilter;
    }

    cutIn = cutInValues.get(nextFilter)
      .value(UNITS.NANOMETER).doubleValue();
  }

  return nextFilter + 1;
}

private void populateImageMetadata(
  MetadataStore store, int series, int index)
{
  store.setImageDescription(descriptions[index], series);

  if (acquiredDate[index] > 0) {
    String date = DateTools.convertDate(
      (long) (acquiredDate[index] * 1000),
      DateTools.COBOL, DateTools.ISO8601_FORMAT, false);
    store.setImageAcquisitionDate(new Timestamp(date), series);
  }

  store.setImageName(imageNames[index].trim(), series);

  Length sizeX = FormatTools.getPhysicalSizeX(
    physicalSizeXs.get(index));
  Length sizeY = FormatTools.getPhysicalSizeY(
    physicalSizeYs.get(index));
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

@SuppressWarnings("unchecked")
private void populateDetectorMetadata(
  MetadataStore store, int series, int index) throws FormatException
{
  List<String> detectors = detectorModels[index];
  if (detectors == null) {
    return;
  }

  int start = Math.max(
    0, detectors.size() - getEffectiveSizeC());
  int nextChannel = 0;

  for (int detector = start;
    detector < detectors.size(); detector++)
  {
    int detectorIndex = detector - start;
    String detectorID = MetadataTools.createLSID(
      "Detector", series, detectorIndex);

    store.setDetectorID(detectorID, series, detectorIndex);
    store.setDetectorModel(
      detectors.get(detector), series, detectorIndex);
    store.setDetectorZoom(
      zooms[index], series, detectorIndex);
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

@SuppressWarnings("unchecked")
private boolean isActiveDetector(
  int index, int detectorIndex) throws FormatException
{
  List<Boolean> active = activeDetector[index];
  if (active == null) {
    return false;
  }

  int activeIndex =
    active.size() - getEffectiveSizeC() + detectorIndex;
  return activeIndex >= 0 &&
    activeIndex < active.size() &&
    active.get(activeIndex);
}

@SuppressWarnings("unchecked")
private void populateChannelMetadata(
  MetadataStore store, int series, int index) throws FormatException
{
  List<Boolean> activeDetectors = activeDetector[index];
  List<String> detectors = detectorModels[index];

  int firstDetector = activeDetectors == null
    ? 0
    : activeDetectors.size() - getEffectiveSizeC();

  int nextDetector = firstDetector;
  int nextFilter = 0;
  int nextFilterDetector = 0;

  if (hasExtraActiveFilters(activeDetectors, index)) {
    nextFilterDetector =
      activeDetectors.size() - cutIns[index].size();

    if (cutIns[index].size() > filterModels[index].size()) {
      nextFilterDetector += filterModels[index].size();
      nextFilter += filterModels[index].size();
    }
  }

  for (int channel = 0;
    channel < getEffectiveSizeC(); channel++)
  {
    nextDetector = populateChannelDetectorSettings(
      store, series, index, channel, activeDetectors, detectors,
      firstDetector, nextDetector);

    populateBasicChannelMetadata(
      store, series, index, channel);

    Color channelColor =
      getChannelColor(realChannel[index][channel]);
    if (!isRGB()) {
      store.setChannelColor(channelColor, series, channel);
    }

    if (channelColor.getValue() != -1 && nextFilter >= 0) {
      int[] filterState = populateChannelFilterReference(
        store, series, index, channel, activeDetectors,
        firstDetector, nextDetector, nextFilter,
        nextFilterDetector);
      nextFilter = filterState[0];
      nextFilterDetector = filterState[1];
    }
  }
}

private boolean hasExtraActiveFilters(
  List<Boolean> activeDetectors, int index)
{
  return activeDetectors != null &&
    cutIns[index] != null &&
    filterModels[index] != null &&
    activeDetectors.size() > cutIns[index].size() &&
    activeDetectors.size() >= 2 &&
    activeDetectors.get(activeDetectors.size() - 1) &&
    activeDetectors.get(activeDetectors.size() - 2);
}

private int populateChannelDetectorSettings(
  MetadataStore store, int series, int index, int channel,
  List<Boolean> activeDetectors, List<String> detectors,
  int firstDetector, int nextDetector)
{
  if (activeDetectors == null) {
    return nextDetector;
  }

  while (nextDetector >= 0 &&
    nextDetector < activeDetectors.size() &&
    !activeDetectors.get(nextDetector))
  {
    nextDetector++;
  }

  if (nextDetector >= activeDetectors.size() ||
    detectors == null ||
    nextDetector - firstDetector >= detectors.size())
  {
    return nextDetector;
  }

  String detectorID = MetadataTools.createLSID(
    "Detector", series, nextDetector - firstDetector);
  store.setDetectorSettingsID(detectorID, series, channel);
  nextDetector++;

  if (detectorOffsets[index] != null &&
    channel < detectorOffsets[index].length)
  {
    store.setDetectorSettingsOffset(
      detectorOffsets[index][channel], series, channel);
  }

  if (gains[index] != null) {
    store.setDetectorSettingsGain(
      gains[index][channel], series, channel);
  }

  return nextDetector;
}

private void populateBasicChannelMetadata(
  MetadataStore store, int series, int index, int channel)
  throws FormatException
{
  if (channelNames[index] != null) {
    store.setChannelName(
      channelNames[index][channel], series, channel);
  }

  if (pinholes[index] != null) {
    store.setChannelPinholeSize(
      new Length(pinholes[index], UNITS.MICROMETER),
      series, channel);
  }

  if (exWaves[index] != null &&
    exWaves[index][channel] != null &&
    exWaves[index][channel] > 1)
  {
    Length excitation = FormatTools.getExcitationWavelength(
      exWaves[index][channel]);
    if (excitation != null) {
      store.setChannelExcitationWavelength(
        excitation, series, channel);
    }
  }
}

private int[] populateChannelFilterReference(
  MetadataStore store, int series, int index, int channel,
  List<Boolean> activeDetectors, int firstDetector,
  int nextDetector, int nextFilter, int nextFilterDetector)
{
  if (nextDetector - firstDetector != getSizeC() &&
    cutIns[index] != null &&
    nextDetector >= cutIns[index].size())
  {
    while (nextFilterDetector < firstDetector) {
      createFilter(store, series, nextFilter);
      nextFilterDetector++;
      nextFilter++;
    }
  }

  while (activeDetectors != null &&
    nextFilterDetector < activeDetectors.size() &&
    !activeDetectors.get(nextFilterDetector))
  {
    createFilter(store, series, nextFilter);
    nextFilterDetector++;
    nextFilter++;
  }

  String filterID = createFilter(store, series, nextFilter);
  store.setLightPathEmissionFilterRef(
    filterID, series, channel, 0);

  return new int[] {
    nextFilter + 1,
    nextFilterDetector + 1
  };
}

private String createFilter(
  MetadataStore store, int series, int filter)
{
  String filterID = MetadataTools.createLSID(
    "Filter", series, filter);
  store.setFilterID(filterID, series, filter);
  return filterID;
}

private void populatePlaneMetadata(
  MetadataStore store, int series, int index) throws FormatException
{
  Length[] position = getPlanePosition(series, index);

  for (int image = 0; image < getImageCount(); image++) {
    if (position[0] != null) {
      store.setPlanePositionX(position[0], series, image);
    }
    if (position[1] != null) {
      store.setPlanePositionY(position[1], series, image);
    }

    store.setPlanePositionZ(posZ[index], series, image);
    populatePlaneTimestamp(store, series, index, image);
    populatePlaneExposureTime(store, series, index, image);
  }
}

private Length[] getPlanePosition(int series, int index) {
  Length x = posX[index];
  Length y = posY[index];

  if (series < fieldPosX.size() &&
    fieldPosX.get(series) != null)
  {
    x = fieldPosX.get(series);
  }
  if (series < fieldPosY.size() &&
    fieldPosY.get(series) != null)
  {
    y = fieldPosY.get(series);
  }

  if (swapXY[index]) {
    Length temporary = x;
    x = y;
    y = temporary;
  }

  return new Length[] {
    checkFlip(flipX[index], x),
    checkFlip(flipY[index], y)
  };
}

private void populatePlaneTimestamp(
  MetadataStore store, int series, int index, int image)
{
  if (timestamps[index] == null ||
    timestamps[index][image] == null)
  {
    return;
  }

  double timestamp = timestamps[index][image];
  if (timestamps[index][0] == acquiredDate[index]) {
    timestamp -= acquiredDate[index];
  }
  else if (timestamp == acquiredDate[index] && image > 0) {
    timestamp = timestamps[index][0];
  }

  store.setPlaneDeltaT(
    new Time(timestamp, UNITS.SECOND), series, image);
}

private void populatePlaneExposureTime(
  MetadataStore store, int series, int index, int image)
  throws FormatException
{
  if (expTimes[index] == null) {
    return;
  }

  int channel = getZCTCoords(image)[1];
  if (expTimes[index][channel] != null) {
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