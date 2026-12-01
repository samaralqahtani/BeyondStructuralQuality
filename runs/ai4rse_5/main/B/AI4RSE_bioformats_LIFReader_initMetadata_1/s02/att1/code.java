private void initMetadata(String xml) throws FormatException, IOException {
  verifyOMEXMLService();

  MetadataStore store = makeFilterMetadata();
  Element root = getMetadataRoot(wrapAndSanitizeXML(xml));
  translateMetadata(root);

  addImageNameMetadata();
  initializeRealChannels();

  MetadataTools.populatePixels(store, this, true, false);
  populateSeriesMetadata(store);
}

private void verifyOMEXMLService() throws FormatException {
  try {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
  }
  catch (DependencyException exc) {
    throw new FormatException("Could not create OME-XML store.", exc);
  }
  catch (ServiceException exc) {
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

private void initializeRealChannels() {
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
      String lut = nextLut < lutNames.size() ?
        lutNames.get(nextLut++).toLowerCase() : "";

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

    String instrumentID = populateInstrument(store, series, index);
    String objectiveID = populateObjective(store, series, index);
    populateFilters(store, series, index);
    populateLasers(store, series, index);
    populateImageMetadata(
      store, series, index, instrumentID, objectiveID);
    populateDetectors(store, series, index);
    populateChannels(store, series, index);
    populatePlanes(store, series, index);
    roiCount = populateROIs(store, series, index, roiCount);
  }
}

private String populateInstrument(
  MetadataStore store, int series, int index)
{
  String instrumentID = MetadataTools.createLSID("Instrument", series);
  store.setInstrumentID(instrumentID, series);
  store.setMicroscopeModel(microscopeModels[index], series);
  store.setMicroscopeType(
    MetadataTools.getMicroscopeType("Other"), series);
  return instrumentID;
}

private String populateObjective(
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

private void populateFilters(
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
    store.setTransmittanceRangeCutOut(
      (Length) cutOuts[index].get(filter), series, filter);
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

private void populateLasers(
  MetadataStore store, int series, int index)
{
  List<Double> lasers = laserWavelength[index];
  if (lasers == null) {
    return;
  }

  removeZeroWavelengths(lasers);
  createLaserMetadata(store, series, lasers);

  List<Double> intensities = laserIntensity[index];
  List<Integer> validIntensities = findValidLaserIntensities(
    lasers, intensities, laserActive[index]);

  boolean noNames = hasNoUsableChannelNames(index, laserFrap[index]);
  assignLasersToChannels(
    store, series, index, lasers, intensities, validIntensities,
    findIgnoredLaserChannels(lasers, intensities, laserActive[index]),
    noNames);
}

private void removeZeroWavelengths(List<Double> lasers) {
  int index = 0;
  while (index < lasers.size()) {
    if (lasers.get(index) == 0) {
      lasers.remove(index);
    }
    else {
      index++;
    }
  }
}

private void createLaserMetadata(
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

private List<Integer> findValidLaserIntensities(
  List<Double> lasers, List<Double> intensities, List<Boolean> active)
{
  List<Integer> valid = new ArrayList<Integer>();
  int laserCount = lasers.size();

  for (int i = 0; i < intensities.size(); i++) {
    if (intensities.get(i) < 100) {
      valid.add(i);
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

private Set<Integer> findIgnoredLaserChannels(
  List<Double> lasers, List<Double> intensities, List<Boolean> active)
{
  Set<Integer> ignored = new HashSet<Integer>();
  Set<Integer> channelsWithValidIntensity = new HashSet<Integer>();
  List<Integer> valid = new ArrayList<Integer>();
  int laserCount = lasers.size();

  for (int i = 0; i < intensities.size(); i++) {
    int channel = i / laserCount;
    if (intensities.get(i) < 100) {
      valid.add(i);
      channelsWithValidIntensity.add(channel);
    }
    ignored.add(channel);
  }

  ignored.removeAll(channelsWithValidIntensity);

  for (int i = 0; i < valid.size(); i++) {
    int next = i + 1;
    if (next < valid.size() &&
      valid.get(i) / laserCount == valid.get(next) / laserCount)
    {
      ignored.add(i);
    }
  }

  return ignored;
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

private void assignLasersToChannels(
  MetadataStore store, int series, int index, List<Double> lasers,
  List<Double> intensities, List<Integer> validIntensities,
  Set<Integer> ignoredChannels, boolean noNames)
{
  int nextChannel = 0;
  int nextFilter = 0;

  for (Integer intensityIndex : validIntensities) {
    double intensity = intensities.get(intensityIndex);
    int laser = intensityIndex % lasers.size();
    double wavelength = lasers.get(laser);

    if (wavelength == 0) {
      nextChannel++;
      continue;
    }

    nextChannel = findNextLaserChannel(
      index, nextChannel, ignoredChannels, noNames);

    if (nextChannel < getEffectiveSizeC()) {
      setChannelLaserMetadata(
        store, series, nextChannel, laser, wavelength, intensity);
      nextFilter = advanceExcitationFilter(index, nextFilter, wavelength);
    }

    nextChannel++;
  }
}

private int findNextLaserChannel(
  int index, int channel, Set<Integer> ignoredChannels, boolean noNames)
{
  while (ignoredChannels.contains(channel)) {
    channel++;
  }

  while (channelNames != null &&
    channel < getEffectiveSizeC() &&
    channelNames[index] != null &&
    isEmpty(channelNames[index][channel]) &&
    !noNames)
  {
    channel++;
  }

  return channel;
}

private boolean isEmpty(String value) {
  return value == null || value.isEmpty();
}

private void setChannelLaserMetadata(
  MetadataStore store, int series, int channel, int laser,
  double wavelength, double intensity)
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

private int advanceExcitationFilter(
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
  populatePixelDimensions(store, series, index);
}

private void populatePixelDimensions(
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

private void populateDetectors(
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
  if (activeDetector[index] == null) {
    return false;
  }

  int activeIndex =
    activeDetector[index].size() - getEffectiveSizeC() + detectorIndex;

  return activeIndex >= 0 &&
    activeIndex < activeDetector[index].size() &&
    (Boolean) activeDetector[index].get(activeIndex);
}

private void populateChannels(
  MetadataStore store, int series, int index)
{
  List<Boolean> activeDetectors = activeDetector[index];
  List<String> detectors = detectorModels[index];

  int firstDetector = activeDetectors == null ?
    0 : activeDetectors.size() - getEffectiveSizeC();

  ChannelState state = new ChannelState(firstDetector);
  initializeEmissionFilterState(index, activeDetectors, state);

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    populateChannelDetector(
      store, series, index, channel, activeDetectors, detectors, state);
    populateChannelProperties(store, series, index, channel);
    populateChannelColorAndFilter(
      store, series, index, channel, activeDetectors, state);
  }
}

private void initializeEmissionFilterState(
  int index, List<Boolean> activeDetectors, ChannelState state)
{
  if (activeDetectors == null ||
    activeDetectors.size() <= cutIns[index].size() ||
    !activeDetectors.get(activeDetectors.size() - 1) ||
    !activeDetectors.get(activeDetectors.size() - 2))
  {
    return;
  }

  state.nextFilterDetector =
    activeDetectors.size() - cutIns[index].size();

  if (cutIns[index].size() > filterModels[index].size()) {
    state.nextFilterDetector += filterModels[index].size();
    state.nextFilter += filterModels[index].size();
  }
}

private void populateChannelDetector(
  MetadataStore store, int series, int index, int channel,
  List<Boolean> activeDetectors, List<String> detectors,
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
    state.nextDetector - state.firstDetector >= detectors.size())
  {
    return;
  }

  String detectorID = MetadataTools.createLSID(
    "Detector", series, state.nextDetector - state.firstDetector);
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

private void populateChannelProperties(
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

  Length excitation =
    FormatTools.getExcitationWavelength(exWaves[index][channel]);
  if (excitation != null) {
    store.setChannelExcitationWavelength(
      excitation, series, channel);
  }
}

private void populateChannelColorAndFilter(
  MetadataStore store, int series, int index, int channel,
  List<Boolean> activeDetectors, ChannelState state)
{
  Color color = getChannelColor(realChannel[index][channel]);

  if (!isRGB()) {
    store.setChannelColor(color, series, channel);
  }

  if (color.getValue() == -1 || state.nextFilter < 0) {
    return;
  }

  addSkippedEmissionFilters(
    store, series, index, activeDetectors, state);

  String filterID =
    MetadataTools.createLSID("Filter", series, state.nextFilter);
  store.setFilterID(filterID, series, state.nextFilter);
  store.setLightPathEmissionFilterRef(
    filterID, series, channel, 0);

  state.nextFilterDetector++;
  state.nextFilter++;
}

private void addSkippedEmissionFilters(
  MetadataStore store, int series, int index,
  List<Boolean> activeDetectors, ChannelState state)
{
  if (state.nextDetector - state.firstDetector != getSizeC() &&
    cutIns[index] != null &&
    state.nextDetector >= cutIns[index].size())
  {
    while (state.nextFilterDetector < state.firstDetector) {
      createFilterPlaceholder(store, series, state.nextFilter);
      state.nextFilterDetector++;
      state.nextFilter++;
    }
  }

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

private void populatePlanes(
  MetadataStore store, int series, int index)
{
  for (int image = 0; image < getImageCount(); image++) {
    Length[] positions = getPlanePositions(series, index);
    setPlanePositions(store, series, image, positions);
    setPlaneTimestamp(store, series, index, image);
    setPlaneExposureTime(store, series, index, image);
  }
}

private Length[] getPlanePositions(int series, int index) {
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
    checkFlip(flipY[index], y),
    posZ[index]
  };
}

private void setPlanePositions(
  MetadataStore store, int series, int image, Length[] positions)
{
  if (positions[0] != null) {
    store.setPlanePositionX(positions[0], series, image);
  }
  if (positions[1] != null) {
    store.setPlanePositionY(positions[1], series, image);
  }
  store.setPlanePositionZ(positions[2], series, image);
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
      series, image);
  }
}

private int populateROIs(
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
  private final int firstDetector;
  private int nextDetector;
  private int nextFilter;
  private int nextFilterDetector;

  private ChannelState(int firstDetector) {
    this.firstDetector = firstDetector;
    this.nextDetector = firstDetector;
  }
}