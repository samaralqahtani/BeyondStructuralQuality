private void initMetadata(String xml) throws FormatException, IOException {
  validateOMEXMLService();

  MetadataStore store = makeFilterMetadata();
  translateMetadata(getMetadataRoot(prepareMetadataXML(xml)));
  addImageNameMetadata();
  initializeChannelMappings();

  MetadataTools.populatePixels(store, this, true, false);

  int roiCount = 0;
  for (int series = 0; series < getSeriesCount(); series++) {
    setSeries(series);
    roiCount = initializeSeriesMetadata(store, series, roiCount);
  }

  setSeries(0);
}

private void validateOMEXMLService() throws FormatException {
  try {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
  }
  catch (DependencyException | ServiceException e) {
    throw new FormatException("Could not create OME-XML store.", e);
  }
}

private String prepareMetadataXML(String xml) {
  String wrappedXML =
    "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" +
    xml + "</LEICA>";
  String sanitizedXML = XMLTools.sanitizeXML(wrappedXML);
  LOGGER.trace(sanitizedXML);
  return sanitizedXML;
}

private void addImageNameMetadata() {
  for (int series = 0; series < imageNames.length; series++) {
    setSeries(series);
    addSeriesMeta("Image name", imageNames[series]);
  }
  setSeries(0);
}

private void initializeChannelMappings() {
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
      String lut = nextLut < lutNames.size() ?
        lutNames.get(nextLut++).toLowerCase() : "";

      if (!CHANNEL_PRIORITIES.containsKey(lut)) {
        lut = "";
      }
      realChannel[index][channel] = CHANNEL_PRIORITIES.get(lut).intValue();
    }
  }
}

private int initializeSeriesMetadata(
  MetadataStore store, int series, int roiCount)
{
  int index = getTileIndex(series);
  String instrumentID = createInstrumentMetadata(store, series, index);
  String objectiveID = createObjectiveMetadata(store, series, index);

  createFilterMetadata(store, series, index);
  createLaserMetadata(store, series, index);

  store.setImageInstrumentRef(instrumentID, series);
  store.setObjectiveSettingsID(objectiveID, series);
  store.setObjectiveSettingsRefractiveIndex(refractiveIndex[index], series);

  createImageMetadata(store, series, index);
  createPixelMetadata(store, series, index);
  createDetectorMetadata(store, series, index);
  createChannelMetadata(store, series, index);
  createPlaneMetadata(store, series, index);

  if (imageROIs[index] != null) {
    for (int roi = 0; roi < imageROIs[index].length; roi++) {
      if (imageROIs[index][roi] != null) {
        imageROIs[index][roi].storeROI(store, series, roiCount++, roi);
      }
    }
  }

  return roiCount;
}

private String createInstrumentMetadata(
  MetadataStore store, int series, int index)
{
  String instrumentID = MetadataTools.createLSID("Instrument", series);
  store.setInstrumentID(instrumentID, series);
  store.setMicroscopeModel(microscopeModels[index], series);
  store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), series);
  return instrumentID;
}

private String createObjectiveMetadata(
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

private void createFilterMetadata(
  MetadataStore store, int series, int index)
{
  if (cutIns[index] == null || filterModels[index] == null) {
    return;
  }

  trimExcessCutIns(index);

  for (int filter = 0; filter < cutIns[index].size(); filter++) {
    String filterID = MetadataTools.createLSID("Filter", series, filter);
    store.setFilterID(filterID, series, filter);

    if (filter < filterModels[index].size()) {
      store.setFilterModel(
        (String) filterModels[index].get(filter), series, filter);
    }

    store.setTransmittanceRangeCutIn(
      (Length) cutIns[index].get(filter), series, filter);
    store.setTransmittanceRangeCutOut(
      (Length) cutOuts[index].get(filter), series, filter);
  }
}

private void trimExcessCutIns(int index) {
  if (cutIns[index].size() < filterModels[index].size() * 2) {
    return;
  }

  int excess = cutIns[index].size() - filterModels[index].size();
  for (int i = 0; i < excess; i++) {
    cutIns[index].remove(filterModels[index].size());
  }
}

private void createLaserMetadata(
  MetadataStore store, int series, int index)
{
  List<Double> lasers = laserWavelength[index];
  if (lasers == null) {
    return;
  }

  removeZeroWavelengths(lasers);
  registerLasers(store, series, lasers);

  List<Integer> validIntensities = findValidLaserIntensities(
    lasers, laserIntensity[index], laserActive[index]);

  boolean useUnnamedChannels = shouldUseUnnamedChannels(index);
  assignLasersToChannels(
    store, series, index, lasers, laserIntensity[index],
    validIntensities, useUnnamedChannels);
}

private void removeZeroWavelengths(List<Double> lasers) {
  int laser = 0;
  while (laser < lasers.size()) {
    if (lasers.get(laser) == 0) {
      lasers.remove(laser);
    }
    else {
      laser++;
    }
  }
}

private void registerLasers(
  MetadataStore store, int series, List<Double> lasers)
{
  for (int laser = 0; laser < lasers.size(); laser++) {
    String laserID = MetadataTools.createLSID(
      "LightSource", series, laser);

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
  List<Double> lasers, List<Double> intensities, List<Boolean> active)
{
  List<Integer> valid = new ArrayList<Integer>();
  if (lasers.isEmpty()) {
    return valid;
  }

  Set<Integer> channelsWithValidIntensity = new HashSet<Integer>();
  int laserCount = lasers.size();

  for (int i = 0; i < intensities.size(); i++) {
    if (intensities.get(i) < 100) {
      valid.add(i);
      channelsWithValidIntensity.add(i / laserCount);
    }
  }

  Set<Integer> toRemove = new HashSet<Integer>();
  int activeCount = active.size();

  for (int i = 0; i < valid.size(); i++) {
    if (i < activeCount && !active.get(i)) {
      toRemove.add(valid.get(i));
    }

    int next = i + 1;
    if (next < valid.size() &&
      valid.get(i) / laserCount == valid.get(next) / laserCount)
    {
      toRemove.add(valid.get(i));
      toRemove.add(valid.get(next));
    }
  }

  valid.removeAll(toRemove);
  return valid;
}

private boolean shouldUseUnnamedChannels(int index) {
  boolean noNames = true;

  if (channelNames[index] != null) {
    for (String name : channelNames[index]) {
      if (name != null && !name.isEmpty()) {
        noNames = false;
        break;
      }
    }
  }

  List<Boolean> frap = laserFrap[index];
  if (!noNames && frap != null) {
    for (Boolean enabled : frap) {
      if (!enabled) {
        return true;
      }
    }
  }

  return noNames;
}

private void assignLasersToChannels(
  MetadataStore store, int series, int index, List<Double> lasers,
  List<Double> intensities, List<Integer> validIntensities,
  boolean useUnnamedChannels)
{
  Set<Integer> ignoredChannels =
    findIgnoredLaserChannels(lasers, intensities, validIntensities);

  int nextChannel = 0;
  int nextFilter = 0;

  for (Integer laserArrayIndex : validIntensities) {
    nextChannel = findNextLaserChannel(
      index, nextChannel, ignoredChannels, useUnnamedChannels);

    if (nextChannel >= getEffectiveSizeC()) {
      nextChannel++;
      continue;
    }

    int laser = laserArrayIndex % lasers.size();
    double wavelength = lasers.get(laser);
    if (wavelength == 0) {
      nextChannel++;
      continue;
    }

    double intensity = intensities.get(laserArrayIndex);
    String laserID = MetadataTools.createLSID(
      "LightSource", series, laser);

    store.setChannelLightSourceSettingsID(
      laserID, series, nextChannel);
    store.setChannelLightSourceSettingsAttenuation(
      new PercentFraction((float) intensity / 100f),
      series, nextChannel);

    Length excitation = FormatTools.getExcitationWavelength(wavelength);
    if (excitation != null) {
      store.setChannelExcitationWavelength(
        excitation, series, nextChannel);
    }

    if (wavelength > 0) {
      nextFilter = findMatchingFilter(index, nextFilter, wavelength);
    }

    nextChannel++;
  }
}

private Set<Integer> findIgnoredLaserChannels(
  List<Double> lasers, List<Double> intensities,
  List<Integer> validIntensities)
{
  Set<Integer> ignored = new HashSet<Integer>();
  if (lasers.isEmpty()) {
    return ignored;
  }

  Set<Integer> validChannels = new HashSet<Integer>();
  for (int i = 0; i < intensities.size(); i++) {
    int channel = i / lasers.size();
    ignored.add(channel);
    if (intensities.get(i) < 100) {
      validChannels.add(channel);
    }
  }

  ignored.removeAll(validChannels);

  for (int i = 0; i + 1 < validIntensities.size(); i++) {
    int current = validIntensities.get(i) / lasers.size();
    int next = validIntensities.get(i + 1) / lasers.size();
    if (current == next) {
      ignored.add(i);
    }
  }

  return ignored;
}

private int findNextLaserChannel(
  int index, int channel, Set<Integer> ignoredChannels,
  boolean useUnnamedChannels)
{
  while (ignoredChannels.contains(channel)) {
    channel++;
  }

  while (channelNames != null &&
    channel < getEffectiveSizeC() &&
    channelNames[index] != null &&
    isEmpty(channelNames[index][channel]) &&
    !useUnnamedChannels)
  {
    channel++;
  }

  return channel;
}

private boolean isEmpty(String value) {
  return value == null || value.isEmpty();
}

private int findMatchingFilter(
  int index, int nextFilter, double wavelength)
{
  if (cutIns[index] == null || nextFilter >= cutIns[index].size()) {
    return nextFilter;
  }

  double cutIn = getNanometerValue(cutIns[index].get(nextFilter));
  while (cutIn - wavelength > 20) {
    nextFilter++;
    if (nextFilter >= cutIns[index].size()) {
      break;
    }
    cutIn = getNanometerValue(cutIns[index].get(nextFilter));
  }

  return nextFilter < cutIns[index].size() ?
    nextFilter + 1 : nextFilter;
}

private double getNanometerValue(Object value) {
  return ((Length) value).value(UNITS.NANOMETER).doubleValue();
}

private void createImageMetadata(
  MetadataStore store, int series, int index)
{
  store.setImageDescription(descriptions[index], series);

  if (acquiredDate[index] > 0) {
    long acquisitionTime = (long) (acquiredDate[index] * 1000);
    String formattedDate = DateTools.convertDate(
      acquisitionTime, DateTools.COBOL,
      DateTools.ISO8601_FORMAT, false);
    store.setImageAcquisitionDate(new Timestamp(formattedDate), series);
  }

  store.setImageName(imageNames[index].trim(), series);
}

private void createPixelMetadata(
  MetadataStore store, int series, int index)
{
  Length sizeX = FormatTools.getPhysicalSizeX(physicalSizeXs.get(index));
  Length sizeY = FormatTools.getPhysicalSizeY(physicalSizeYs.get(index));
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

private void createDetectorMetadata(
  MetadataStore store, int series, int index)
{
  List<String> detectors = detectorModels[index];
  if (detectors == null) {
    return;
  }

  int firstDetector = Math.max(
    0, detectors.size() - getEffectiveSizeC());
  int nextOffset = 0;

  for (int detector = firstDetector;
    detector < detectors.size(); detector++)
  {
    int detectorIndex = detector - firstDetector;
    String detectorID = MetadataTools.createLSID(
      "Detector", series, detectorIndex);

    store.setDetectorID(detectorID, series, detectorIndex);
    store.setDetectorModel(
      detectors.get(detector), series, detectorIndex);
    store.setDetectorZoom(zooms[index], series, detectorIndex);
    store.setDetectorType(
      DetectorType.PMT, series, detectorIndex);

    if (isActiveDetector(index, detectorIndex) &&
      detectorOffsets[index] != null &&
      nextOffset < detectorOffsets[index].length)
    {
      store.setDetectorOffset(
        detectorOffsets[index][nextOffset++],
        series, detectorIndex);
    }
  }
}

private boolean isActiveDetector(int index, int detectorIndex) {
  if (activeDetector[index] == null) {
    return false;
  }

  int activeIndex =
    activeDetector[index].size() - getEffectiveSizeC() + detectorIndex;

  return activeIndex >= 0 &&
    activeIndex < activeDetector[index].size() &&
    activeDetector[index].get(activeIndex);
}

private void createChannelMetadata(
  MetadataStore store, int series, int index)
{
  List<Boolean> activeDetectors = activeDetector[index];
  List<String> detectors = detectorModels[index];

  int firstDetector = activeDetectors == null ? 0 :
    activeDetectors.size() - getEffectiveSizeC();
  int nextDetector = firstDetector;

  int[] filterState = initializeChannelFilterState(
    index, activeDetectors);

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    nextDetector = assignDetectorToChannel(
      store, series, index, channel, detectors,
      activeDetectors, firstDetector, nextDetector);

    setBasicChannelMetadata(store, series, index, channel);

    Color channelColor = getChannelColor(realChannel[index][channel]);
    if (!isRGB()) {
      store.setChannelColor(channelColor, series, channel);
    }

    if (channelColor.getValue() != -1 && filterState[0] >= 0) {
      assignEmissionFilter(
        store, series, index, channel, activeDetectors,
        firstDetector, nextDetector, filterState);
    }
  }
}

private int[] initializeChannelFilterState(
  int index, List<Boolean> activeDetectors)
{
  int nextFilter = 0;
  int nextFilterDetector = 0;

  if (activeDetectors != null &&
    activeDetectors.size() > cutIns[index].size() &&
    activeDetectors.get(activeDetectors.size() - 1) &&
    activeDetectors.get(activeDetectors.size() - 2))
  {
    nextFilterDetector =
      activeDetectors.size() - cutIns[index].size();

    if (cutIns[index].size() > filterModels[index].size()) {
      nextFilterDetector += filterModels[index].size();
      nextFilter += filterModels[index].size();
    }
  }

  return new int[] {nextFilter, nextFilterDetector};
}

private int assignDetectorToChannel(
  MetadataStore store, int series, int index, int channel,
  List<String> detectors, List<Boolean> activeDetectors,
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

private void setBasicChannelMetadata(
  MetadataStore store, int series, int index, int channel)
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

  if (exWaves[index] == null ||
    exWaves[index][channel] == null ||
    exWaves[index][channel] <= 1)
  {
    return;
  }

  Length excitation = FormatTools.getExcitationWavelength(
    exWaves[index][channel]);
  if (excitation != null) {
    store.setChannelExcitationWavelength(
      excitation, series, channel);
  }
}

private void assignEmissionFilter(
  MetadataStore store, int series, int index, int channel,
  List<Boolean> activeDetectors, int firstDetector,
  int nextDetector, int[] filterState)
{
  int nextFilter = filterState[0];
  int nextFilterDetector = filterState[1];

  if (nextDetector - firstDetector != getSizeC() &&
    cutIns[index] != null &&
    nextDetector >= cutIns[index].size())
  {
    while (nextFilterDetector < firstDetector) {
      registerFilter(store, series, nextFilter++);
      nextFilterDetector++;
    }
  }

  while (activeDetectors != null &&
    nextFilterDetector < activeDetectors.size() &&
    !activeDetectors.get(nextFilterDetector))
  {
    registerFilter(store, series, nextFilter++);
    nextFilterDetector++;
  }

  String filterID = registerFilter(store, series, nextFilter);
  store.setLightPathEmissionFilterRef(
    filterID, series, channel, 0);

  filterState[0] = nextFilter + 1;
  filterState[1] = nextFilterDetector + 1;
}

private String registerFilter(
  MetadataStore store, int series, int filter)
{
  String filterID = MetadataTools.createLSID(
    "Filter", series, filter);
  store.setFilterID(filterID, series, filter);
  return filterID;
}

private void createPlaneMetadata(
  MetadataStore store, int series, int index)
{
  for (int plane = 0; plane < getImageCount(); plane++) {
    setPlanePositionMetadata(store, series, index, plane);
    setPlaneTimeMetadata(store, series, index, plane);
    setPlaneExposureMetadata(store, series, index, plane);
  }
}

private void setPlanePositionMetadata(
  MetadataStore store, int series, int index, int plane)
{
  Length xPosition = getFieldPosition(fieldPosX, series, posX[index]);
  Length yPosition = getFieldPosition(fieldPosY, series, posY[index]);

  if (swapXY[index]) {
    Length temporary = xPosition;
    xPosition = yPosition;
    yPosition = temporary;
  }

  xPosition = checkFlip(flipX[index], xPosition);
  yPosition = checkFlip(flipY[index], yPosition);

  if (xPosition != null) {
    store.setPlanePositionX(xPosition, series, plane);
  }
  if (yPosition != null) {
    store.setPlanePositionY(yPosition, series, plane);
  }

  store.setPlanePositionZ(posZ[index], series, plane);
}

private Length getFieldPosition(
  List<Length> fieldPositions, int series, Length defaultPosition)
{
  if (series < fieldPositions.size() &&
    fieldPositions.get(series) != null)
  {
    return fieldPositions.get(series);
  }
  return defaultPosition;
}

private void setPlaneTimeMetadata(
  MetadataStore store, int series, int index, int plane)
{
  if (timestamps[index] == null ||
    timestamps[index][plane] == null)
  {
    return;
  }

  double timestamp = timestamps[index][plane];
  if (timestamps[index][0] == acquiredDate[index]) {
    timestamp -= acquiredDate[index];
  }
  else if (timestamp == acquiredDate[index] && plane > 0) {
    timestamp = timestamps[index][0];
  }

  store.setPlaneDeltaT(
    new Time(timestamp, UNITS.SECOND), series, plane);
}

private void setPlaneExposureMetadata(
  MetadataStore store, int series, int index, int plane)
{
  if (expTimes[index] == null) {
    return;
  }

  int channel = getZCTCoords(plane)[1];
  if (expTimes[index][channel] != null) {
    store.setPlaneExposureTime(
      new Time(expTimes[index][channel], UNITS.SECOND),
      series, plane);
  }
}