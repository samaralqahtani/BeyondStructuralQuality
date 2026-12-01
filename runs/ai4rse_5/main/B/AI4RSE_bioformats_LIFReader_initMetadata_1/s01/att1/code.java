private void initMetadata(String xml) throws FormatException, IOException {
  verifyOMEXMLService();

  MetadataStore store = makeFilterMetadata();
  Element root = getMetadataRoot(wrapAndSanitizeXML(xml));
  translateMetadata(root);

  addImageNameMetadata();
  initializeChannelMapping();

  MetadataTools.populatePixels(store, this, true, false);
  populateSeriesMetadata(store);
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
  String wrapped = "<?xml version=\"1.0\" encoding=\"" + ENCODING +
    "\"?><LEICA>" + xml + "</LEICA>";
  String sanitized = XMLTools.sanitizeXML(wrapped);
  LOGGER.trace(sanitized);
  return sanitized;
}

private void addImageNameMetadata() {
  for (int i = 0; i < imageNames.length; i++) {
    setSeries(i);
    addSeriesMeta("Image name", imageNames[i]);
  }
  setSeries(0);
}

private void initializeChannelMapping() {
  realChannel = new int[tileCount.length][];
  int nextLut = 0;

  for (int i = 0; i < core.size(); i++) {
    int index = getTileIndex(i);
    if (realChannel[index] != null) {
      continue;
    }

    CoreMetadata metadata = core.get(i);
    realChannel[index] = new int[metadata.sizeC];

    for (int channel = 0; channel < metadata.sizeC; channel++) {
      String lut = nextLut < lutNames.size()
        ? lutNames.get(nextLut++).toLowerCase()
        : "";

      if (!CHANNEL_PRIORITIES.containsKey(lut)) {
        lut = "";
      }
      realChannel[index][channel] = CHANNEL_PRIORITIES.get(lut).intValue();
    }
  }
}

private void populateSeriesMetadata(MetadataStore store) {
  int roiCount = 0;

  for (int series = 0; series < getSeriesCount(); series++) {
    setSeries(series);
    int index = getTileIndex(series);

    String instrumentID = populateInstrumentMetadata(store, series, index);
    String objectiveID = populateObjectiveMetadata(store, series, index);
    populateFilterMetadata(store, series, index);
    populateLaserMetadata(store, series, index);

    populateImageMetadata(
      store, series, index, instrumentID, objectiveID);
    populatePixelMetadata(store, series, index);
    populateDetectorMetadata(store, series, index);
    populateChannelMetadata(store, series, index);
    populatePlaneMetadata(store, series, index);

    roiCount = populateROIMetadata(store, series, index, roiCount);
  }
}

private String populateInstrumentMetadata(
  MetadataStore store, int series, int index)
{
  String instrumentID = MetadataTools.createLSID("Instrument", series);
  store.setInstrumentID(instrumentID, series);
  store.setMicroscopeModel(microscopeModels[index], series);
  store.setMicroscopeType(
    MetadataTools.getMicroscopeType("Other"), series);
  return instrumentID;
}

private String populateObjectiveMetadata(
  MetadataStore store, int series, int index)
{
  String objectiveID =
    MetadataTools.createLSID("Objective", series, 0);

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

private void populateFilterMetadata(
  MetadataStore store, int series, int index)
{
  if (cutIns[index] == null || filterModels[index] == null) {
    return;
  }

  normalizeFilterCutIns(index);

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
    store.setTransmittanceRangeCutOut(
      (Length) cutOuts[index].get(filter), series, filter);
  }
}

private void normalizeFilterCutIns(int index) {
  int modelCount = filterModels[index].size();
  if (cutIns[index].size() < modelCount * 2) {
    return;
  }

  int excess = cutIns[index].size() - modelCount;
  for (int i = 0; i < excess; i++) {
    cutIns[index].remove(modelCount);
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
  createLasers(store, series, lasers);

  List<Double> intensities = laserIntensity[index];
  List<Boolean> active = laserActive[index];
  List<Boolean> frap = laserFrap[index];

  LaserAssignments assignments =
    determineLaserAssignments(lasers, intensities, active);

  boolean noNames = shouldIgnoreChannelNames(index, frap);
  applyLaserAssignments(
    store, series, index, lasers, intensities, assignments, noNames);
}

private void removeZeroWavelengths(List<Double> lasers) {
  Iterator<Double> iterator = lasers.iterator();
  while (iterator.hasNext()) {
    if (iterator.next() == 0) {
      iterator.remove();
    }
  }
}

private void createLasers(
  MetadataStore store, int series, List<Double> lasers)
{
  for (int laser = 0; laser < lasers.size(); laser++) {
    String id = MetadataTools.createLSID("LightSource", series, laser);
    store.setLaserID(id, series, laser);
    store.setLaserType(LaserType.OTHER, series, laser);
    store.setLaserLaserMedium(LaserMedium.OTHER, series, laser);

    Length wavelength = FormatTools.getWavelength(lasers.get(laser));
    if (wavelength != null) {
      store.setLaserWavelength(wavelength, series, laser);
    }
  }
}

private LaserAssignments determineLaserAssignments(
  List<Double> lasers, List<Double> intensities, List<Boolean> active)
{
  Set<Integer> ignoredChannels = new HashSet<Integer>();
  List<Integer> validIntensities = new ArrayList<Integer>();
  Set<Integer> channelsWithValidIntensity = new HashSet<Integer>();

  int laserCount = lasers.size();
  for (int i = 0; i < intensities.size(); i++) {
    int channel = i / laserCount;
    if (intensities.get(i) < 100) {
      validIntensities.add(i);
      channelsWithValidIntensity.add(channel);
    }
    ignoredChannels.add(channel);
  }

  ignoredChannels.removeAll(channelsWithValidIntensity);
  removeInactiveAndAmbiguousAssignments(
    validIntensities, ignoredChannels, active, laserCount);

  return new LaserAssignments(validIntensities, ignoredChannels);
}

private void removeInactiveAndAmbiguousAssignments(
  List<Integer> validIntensities,
  Set<Integer> ignoredChannels,
  List<Boolean> active,
  int laserCount)
{
  Set<Integer> assignmentsToRemove = new HashSet<Integer>();
  int assignmentCount = validIntensities.size();
  int activeCount = active.size();

  for (int i = 0; i < assignmentCount; i++) {
    if (i < activeCount && !active.get(i)) {
      assignmentsToRemove.add(validIntensities.get(i));
    }

    int next = i + 1;
    if (next >= assignmentCount) {
      continue;
    }

    int channel = validIntensities.get(i) / laserCount;
    int nextChannel = validIntensities.get(next) / laserCount;
    if (channel == nextChannel) {
      assignmentsToRemove.add(validIntensities.get(i));
      assignmentsToRemove.add(validIntensities.get(next));
      ignoredChannels.add(i);
    }
  }

  validIntensities.removeAll(assignmentsToRemove);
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
    for (Boolean isFrap : frap) {
      if (!isFrap) {
        return true;
      }
    }
  }

  return noNames;
}

private void applyLaserAssignments(
  MetadataStore store,
  int series,
  int index,
  List<Double> lasers,
  List<Double> intensities,
  LaserAssignments assignments,
  boolean noNames)
{
  int nextChannel = 0;
  int nextFilter = 0;

  for (Integer laserArrayIndex : assignments.validIntensities) {
    double intensity = intensities.get(laserArrayIndex);
    int laser = laserArrayIndex % lasers.size();
    double wavelength = lasers.get(laser);

    if (wavelength == 0) {
      nextChannel++;
      continue;
    }

    nextChannel = findNextLaserChannel(
      index, nextChannel, assignments.ignoredChannels, noNames);

    if (nextChannel < getEffectiveSizeC()) {
      setChannelLaserMetadata(
        store, series, nextChannel, laser, intensity, wavelength);
      nextFilter = advanceLaserFilter(index, nextFilter, wavelength);
    }

    nextChannel++;
  }
}

private int findNextLaserChannel(
  int index,
  int nextChannel,
  Set<Integer> ignoredChannels,
  boolean noNames)
{
  while (ignoredChannels.contains(nextChannel)) {
    nextChannel++;
  }

  while (channelNames != null &&
    nextChannel < getEffectiveSizeC() &&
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
  MetadataStore store,
  int series,
  int channel,
  int laser,
  double intensity,
  double wavelength)
{
  String id = MetadataTools.createLSID("LightSource", series, laser);
  store.setChannelLightSourceSettingsID(id, series, channel);
  store.setChannelLightSourceSettingsAttenuation(
    new PercentFraction((float) intensity / 100f), series, channel);

  Length excitation = FormatTools.getExcitationWavelength(wavelength);
  if (excitation != null) {
    store.setChannelExcitationWavelength(excitation, series, channel);
  }
}

private int advanceLaserFilter(
  int index, int nextFilter, double wavelength)
{
  if (wavelength <= 0 ||
    cutIns[index] == null ||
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
  Length cutIn = (Length) cutIns[index].get(filter);
  return cutIn.value(UNITS.NANOMETER).doubleValue();
}

private void populateImageMetadata(
  MetadataStore store,
  int series,
  int index,
  String instrumentID,
  String objectiveID)
{
  store.setImageInstrumentRef(instrumentID, series);
  store.setObjectiveSettingsID(objectiveID, series);
  store.setObjectiveSettingsRefractiveIndex(
    refractiveIndex[index], series);

  store.setImageDescription(descriptions[index], series);
  setAcquisitionDate(store, series, index);
  store.setImageName(imageNames[index].trim(), series);
}

private void setAcquisitionDate(
  MetadataStore store, int series, int index)
{
  if (acquiredDate[index] <= 0) {
    return;
  }

  String date = DateTools.convertDate(
    (long) (acquiredDate[index] * 1000),
    DateTools.COBOL,
    DateTools.ISO8601_FORMAT,
    false);
  store.setImageAcquisitionDate(new Timestamp(date), series);
}

private void populatePixelMetadata(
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
    store.setDetectorType(DetectorType.PMT, series, detectorIndex);

    if (shouldSetDetectorOffset(index, detectorIndex, nextChannel)) {
      store.setDetectorOffset(
        detectorOffsets[index][nextChannel++],
        series,
        detectorIndex);
    }
  }
}

private boolean shouldSetDetectorOffset(
  int index, int detectorIndex, int nextChannel)
{
  if (activeDetector[index] == null) {
    return false;
  }

  int activeIndex =
    activeDetector[index].size() - getEffectiveSizeC() + detectorIndex;

  return activeIndex >= 0 &&
    activeIndex < activeDetector[index].size() &&
    (Boolean) activeDetector[index].get(activeIndex) &&
    detectorOffsets[index] != null &&
    nextChannel < detectorOffsets[index].length;
}

private void populateChannelMetadata(
  MetadataStore store, int series, int index)
{
  List<Boolean> activeDetectors = activeDetector[index];
  List<String> detectors = detectorModels[index];

  int firstDetector = activeDetectors == null
    ? 0
    : activeDetectors.size() - getEffectiveSizeC();

  ChannelState state =
    createInitialChannelState(index, activeDetectors, firstDetector);

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    populateDetectorSettings(
      store, series, index, channel, detectors,
      activeDetectors, firstDetector, state);
    populateBasicChannelMetadata(store, series, index, channel);
    populateEmissionFilter(
      store, series, index, channel,
      activeDetectors, firstDetector, state);
  }
}

private ChannelState createInitialChannelState(
  int index, List<Boolean> activeDetectors, int firstDetector)
{
  ChannelState state = new ChannelState(firstDetector);

  if (activeDetectors == null ||
    activeDetectors.size() <= cutIns[index].size() ||
    !activeDetectors.get(activeDetectors.size() - 1) ||
    !activeDetectors.get(activeDetectors.size() - 2))
  {
    return state;
  }

  state.nextFilterDetector =
    activeDetectors.size() - cutIns[index].size();

  if (cutIns[index].size() > filterModels[index].size()) {
    state.nextFilterDetector += filterModels[index].size();
    state.nextFilter += filterModels[index].size();
  }

  return state;
}

private void populateDetectorSettings(
  MetadataStore store,
  int series,
  int index,
  int channel,
  List<String> detectors,
  List<Boolean> activeDetectors,
  int firstDetector,
  ChannelState state)
{
  if (activeDetectors == null) {
    return;
  }

  while (state.nextDetector >= 0 &&
    state.nextDetector < activeDetectors.size() &&
    !activeDetectors.get(state.nextDetector))
  {
    state.nextDetector++;
  }

  if (state.nextDetector >= activeDetectors.size() ||
    detectors == null ||
    state.nextDetector - firstDetector >= detectors.size())
  {
    return;
  }

  String detectorID = MetadataTools.createLSID(
    "Detector", series, state.nextDetector - firstDetector);
  store.setDetectorSettingsID(detectorID, series, channel);
  state.nextDetector++;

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
}

private void populateBasicChannelMetadata(
  MetadataStore store, int series, int index, int channel)
{
  if (channelNames[index] != null) {
    store.setChannelName(
      channelNames[index][channel], series, channel);
  }

  if (pinholes[index] != null) {
    store.setChannelPinholeSize(
      new Length(pinholes[index], UNITS.MICROMETER),
      series,
      channel);
  }

  setExplicitExcitationWavelength(store, series, index, channel);

  Color channelColor = getChannelColor(realChannel[index][channel]);
  if (!isRGB()) {
    store.setChannelColor(channelColor, series, channel);
  }
}

private void setExplicitExcitationWavelength(
  MetadataStore store, int series, int index, int channel)
{
  if (exWaves[index] == null ||
    exWaves[index][channel] == null ||
    exWaves[index][channel] <= 1)
  {
    return;
  }

  Length excitation =
    FormatTools.getExcitationWavelength(exWaves[index][channel]);
  if (excitation != null) {
    store.setChannelExcitationWavelength(
      excitation, series, channel);
  }
}

private void populateEmissionFilter(
  MetadataStore store,
  int series,
  int index,
  int channel,
  List<Boolean> activeDetectors,
  int firstDetector,
  ChannelState state)
{
  Color channelColor = getChannelColor(realChannel[index][channel]);
  if (channelColor.getValue() == -1 || state.nextFilter < 0) {
    return;
  }

  addMissingFiltersBeforeDetector(
    store, series, index, firstDetector, state);
  addInactiveDetectorFilters(
    store, series, activeDetectors, state);

  String filterID =
    MetadataTools.createLSID("Filter", series, state.nextFilter);
  store.setFilterID(filterID, series, state.nextFilter);
  store.setLightPathEmissionFilterRef(
    filterID, series, channel, 0);

  state.nextFilterDetector++;
  state.nextFilter++;
}

private void addMissingFiltersBeforeDetector(
  MetadataStore store,
  int series,
  int index,
  int firstDetector,
  ChannelState state)
{
  if (state.nextDetector - firstDetector == getSizeC() ||
    cutIns[index] == null ||
    state.nextDetector < cutIns[index].size())
  {
    return;
  }

  while (state.nextFilterDetector < firstDetector) {
    createFilterPlaceholder(store, series, state.nextFilter);
    state.nextFilterDetector++;
    state.nextFilter++;
  }
}

private void addInactiveDetectorFilters(
  MetadataStore store,
  int series,
  List<Boolean> activeDetectors,
  ChannelState state)
{
  while (activeDetectors != null &&
    state.nextFilterDetector < activeDetectors.size() &&
    !activeDetectors.get(state.nextFilterDetector))
  {
    createFilterPlaceholder(store, series, state.nextFilter);
    state.nextFilterDetector++;
    state.nextFilter++;
  }
}

private void createFilterPlaceholder(
  MetadataStore store, int series, int filter)
{
  String filterID =
    MetadataTools.createLSID("Filter", series, filter);
  store.setFilterID(filterID, series, filter);
}

private void populatePlaneMetadata(
  MetadataStore store, int series, int index)
{
  for (int image = 0; image < getImageCount(); image++) {
    Length[] position = getPlanePosition(series, index);

    if (position[0] != null) {
      store.setPlanePositionX(position[0], series, image);
    }
    if (position[1] != null) {
      store.setPlanePositionY(position[1], series, image);
    }

    store.setPlanePositionZ(posZ[index], series, image);
    setPlaneTimestamp(store, series, index, image);
    setPlaneExposureTime(store, series, index, image);
  }
}

private Length[] getPlanePosition(int series, int index) {
  Length x = posX[index];
  Length y = posY[index];

  if (series < fieldPosX.size() && fieldPosX.get(series) != null) {
    x = fieldPosX.get(series);
  }
  if (series < fieldPosY.size() && fieldPosY.get(series) != null) {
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

private void setPlaneTimestamp(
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

private void setPlaneExposureTime(
  MetadataStore store, int series, int index, int image)
{
  if (expTimes[index] == null) {
    return;
  }

  int channel = getZCTCoords(image)[1];
  if (expTimes[index][channel] != null) {
    store.setPlaneExposureTime(
      new Time(expTimes[index][channel], UNITS.SECOND),
      series,
      image);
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

private static final class LaserAssignments {
  private final List<Integer> validIntensities;
  private final Set<Integer> ignoredChannels;

  private LaserAssignments(
    List<Integer> validIntensities,
    Set<Integer> ignoredChannels)
  {
    this.validIntensities = validIntensities;
    this.ignoredChannels = ignoredChannels;
  }
}

private static final class ChannelState {
  private int nextDetector;
  private int nextFilter;
  private int nextFilterDetector;

  private ChannelState(int nextDetector) {
    this.nextDetector = nextDetector;
  }
}