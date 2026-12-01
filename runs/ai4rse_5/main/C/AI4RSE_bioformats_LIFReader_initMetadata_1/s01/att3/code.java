private void initMetadata(String xml) throws FormatException, IOException {
  validateOMEXMLService();

  MetadataStore store = makeFilterMetadata();
  String wrappedXML = "<?xml version=\"1.0\" encoding=\"" + ENCODING +
    "\"?><LEICA>" + xml + "</LEICA>";
  String sanitizedXML = XMLTools.sanitizeXML(wrappedXML);
  LOGGER.trace(sanitizedXML);

  translateMetadata(getMetadataRoot(sanitizedXML));
  addImageNameMetadata();
  initializeRealChannels();

  MetadataTools.populatePixels(store, this, true, false);
  populateSeriesMetadata(store);
}

private void validateOMEXMLService() throws FormatException {
  try {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
  }
  catch (DependencyException | ServiceException exc) {
    throw new FormatException("Could not create OME-XML store.", exc);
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
      String lut = "";
      if (nextLut < lutNames.size()) {
        lut = lutNames.get(nextLut++).toLowerCase();
      }
      if (!CHANNEL_PRIORITIES.containsKey(lut)) {
        lut = "";
      }
      realChannel[index][channel] = CHANNEL_PRIORITIES.get(lut).intValue();
    }

    sortChannelIndexes(realChannel[index]);
  }
}

private int[] sortChannelIndexes(int[] channels) {
  int[] sorted = new int[channels.length];
  Arrays.fill(sorted, -1);

  for (int position = 0; position < sorted.length; position++) {
    int minimum = Integer.MAX_VALUE;
    int minimumIndex = -1;

    for (int channel = 0; channel < channels.length; channel++) {
      if (channels[channel] < minimum &&
        !DataTools.containsValue(sorted, channel))
      {
        minimum = channels[channel];
        minimumIndex = channel;
      }
    }
    sorted[position] = minimumIndex;
  }

  return sorted;
}

private void populateSeriesMetadata(MetadataStore store)
  throws FormatException
{
  int roiCount = 0;

  for (int series = 0; series < getSeriesCount(); series++) {
    setSeries(series);
    int index = getTileIndex(series);

    String instrumentID = populateInstrument(store, series, index);
    String objectiveID = populateObjective(store, series, index);

    populateFilters(store, series, index);
    populateLasers(store, series, index);
    populateImage(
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

  trimDuplicateFilterRanges(index);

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

private void trimDuplicateFilterRanges(int index) {
  int filterCount = filterModels[index].size();
  int cutInCount = cutIns[index].size();

  if (cutInCount < filterCount * 2) {
    return;
  }

  int duplicateCount = cutInCount - filterCount;
  for (int duplicate = 0; duplicate < duplicateCount; duplicate++) {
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
  List<Boolean> active = laserActive[index];
  List<Boolean> frap = laserFrap[index];

  LaserSelection selection =
    selectLaserIntensities(lasers, intensities, active);
  boolean ignoreNames = shouldIgnoreChannelNames(index, frap);

  applyLaserSettings(
    store, series, index, lasers, intensities, selection, ignoreNames);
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

private LaserSelection selectLaserIntensities(
  List<Double> lasers, List<Double> intensities, List<Boolean> active)
{
  List<Integer> validIntensities = new ArrayList<Integer>();
  Set<Integer> ignoredChannels = new HashSet<Integer>();
  Set<Integer> channelsWithValidIntensities = new HashSet<Integer>();
  int laserCount = lasers.size();

  for (int position = 0; position < intensities.size(); position++) {
    int channel = position / laserCount;
    if (intensities.get(position) < 100) {
      validIntensities.add(position);
      channelsWithValidIntensities.add(channel);
    }
    ignoredChannels.add(channel);
  }

  ignoredChannels.removeAll(channelsWithValidIntensities);
  removeInactiveAndAmbiguousIntensities(
    validIntensities, ignoredChannels, active, laserCount);

  return new LaserSelection(validIntensities, ignoredChannels);
}

private void removeInactiveAndAmbiguousIntensities(
  List<Integer> validIntensities, Set<Integer> ignoredChannels,
  List<Boolean> active, int laserCount)
{
  Set<Integer> positionsToRemove = new HashSet<Integer>();
  int validCount = validIntensities.size();
  int activeCount = active.size();

  for (int position = 0; position < validCount; position++) {
    if (position < activeCount && !active.get(position)) {
      positionsToRemove.add(validIntensities.get(position));
    }

    int nextPosition = position + 1;
    if (nextPosition >= validCount) {
      continue;
    }

    int channel = validIntensities.get(position) / laserCount;
    int nextChannel = validIntensities.get(nextPosition) / laserCount;
    if (channel == nextChannel) {
      positionsToRemove.add(validIntensities.get(position));
      positionsToRemove.add(validIntensities.get(nextPosition));
      ignoredChannels.add(position);
    }
  }

  validIntensities.removeAll(positionsToRemove);
}

private boolean shouldIgnoreChannelNames(
  int index, List<Boolean> frap)
{
  boolean noNames = true;

  if (channelNames[index] != null) {
    for (String name : channelNames[index]) {
      if (name != null && !name.equals("")) {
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

private void applyLaserSettings(
  MetadataStore store, int series, int index, List<Double> lasers,
  List<Double> intensities, LaserSelection selection,
  boolean ignoreNames)
{
  int nextChannel = 0;
  int nextFilter = 0;

  for (Integer intensityIndex : selection.validIntensities) {
    double intensity = intensities.get(intensityIndex);
    int laser = intensityIndex % lasers.size();
    double wavelength = lasers.get(laser);

    if (wavelength != 0) {
      nextChannel = findNextLaserChannel(
        index, nextChannel, selection.ignoredChannels, ignoreNames);

      if (nextChannel < getEffectiveSizeC()) {
        setChannelLaser(
          store, series, laser, nextChannel, intensity, wavelength);
        nextFilter = advanceLaserFilter(index, nextFilter, wavelength);
      }
    }

    nextChannel++;
  }
}

private int findNextLaserChannel(
  int index, int channel, Set<Integer> ignoredChannels,
  boolean ignoreNames)
{
  while (ignoredChannels.contains(channel)) {
    channel++;
  }

  while (channelNames != null &&
    channel < getEffectiveSizeC() &&
    channelNames[index] != null &&
    isEmptyChannelName(channelNames[index][channel]) &&
    !ignoreNames)
  {
    channel++;
  }

  return channel;
}

private boolean isEmptyChannelName(String name) {
  return name == null || name.equals("");
}

private void setChannelLaser(
  MetadataStore store, int series, int laser, int channel,
  double intensity, double wavelength)
{
  String laserID =
    MetadataTools.createLSID("LightSource", series, laser);

  store.setChannelLightSourceSettingsID(laserID, series, channel);
  store.setChannelLightSourceSettingsAttenuation(
    new PercentFraction((float) intensity / 100f), series, channel);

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

private void populateImage(
  MetadataStore store, int series, int index,
  String instrumentID, String objectiveID)
{
  store.setImageInstrumentRef(instrumentID, series);
  store.setObjectiveSettingsID(objectiveID, series);
  store.setObjectiveSettingsRefractiveIndex(
    refractiveIndex[index], series);

  store.setImageDescription(descriptions[index], series);
  setImageAcquisitionDate(store, series, index);
  store.setImageName(imageNames[index].trim(), series);
  setPhysicalPixelSizes(store, series, index);

  if (tSteps[index] != null) {
    store.setPixelsTimeIncrement(
      new Time(tSteps[index], UNITS.SECOND), series);
  }
}

private void setImageAcquisitionDate(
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

private void setPhysicalPixelSizes(
  MetadataStore store, int series, int index)
{
  Length sizeX =
    FormatTools.getPhysicalSizeX(physicalSizeXs.get(index));
  Length sizeY =
    FormatTools.getPhysicalSizeY(physicalSizeYs.get(index));
  Length sizeZ =
    FormatTools.getPhysicalSizeZ(zSteps[index]);

  if (sizeX != null) {
    store.setPixelsPhysicalSizeX(sizeX, series);
  }
  if (sizeY != null) {
    store.setPixelsPhysicalSizeY(sizeY, series);
  }
  if (sizeZ != null) {
    store.setPixelsPhysicalSizeZ(sizeZ, series);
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
    activeDetector[index].size() -
    getEffectiveSizeC() +
    detectorIndex;

  return activeIndex >= 0 &&
    activeIndex < activeDetector[index].size() &&
    (Boolean) activeDetector[index].get(activeIndex);
}

private void populateChannels(
  MetadataStore store, int series, int index)
{
  List<String> detectors = detectorModels[index];
  List<Boolean> activeDetectors = activeDetector[index];
  ChannelPopulationState state =
    createChannelPopulationState(index, activeDetectors);

  for (int channel = 0;
    channel < getEffectiveSizeC();
    channel++)
  {
    populateDetectorSettings(
      store, series, index, channel,
      detectors, activeDetectors, state);
    populateChannelProperties(
      store, series, index, channel);
    populateChannelColorAndFilter(
      store, series, index, channel,
      activeDetectors, state);
  }
}

private ChannelPopulationState createChannelPopulationState(
  int index, List<Boolean> activeDetectors)
{
  int firstDetector = activeDetectors == null
    ? 0
    : activeDetectors.size() - getEffectiveSizeC();

  ChannelPopulationState state =
    new ChannelPopulationState(firstDetector);

  if (activeDetectors != null &&
    activeDetectors.size() > cutIns[index].size() &&
    activeDetectors.get(activeDetectors.size() - 1) &&
    activeDetectors.get(activeDetectors.size() - 2))
  {
    state.nextFilterDetector =
      activeDetectors.size() - cutIns[index].size();

    if (cutIns[index].size() > filterModels[index].size()) {
      state.nextFilterDetector += filterModels[index].size();
      state.nextFilter += filterModels[index].size();
    }
  }

  return state;
}

private void populateDetectorSettings(
  MetadataStore store, int series, int index, int channel,
  List<String> detectors, List<Boolean> activeDetectors,
  ChannelPopulationState state)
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
    "Detector",
    series,
    state.nextDetector - state.firstDetector);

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
  List<Boolean> activeDetectors, ChannelPopulationState state)
{
  Color channelColor =
    getChannelColor(realChannel[index][channel]);

  if (!isRGB()) {
    store.setChannelColor(channelColor, series, channel);
  }

  if (channelColor.getValue() == -1 || state.nextFilter < 0) {
    return;
  }

  addSkippedFilters(
    store, series, index, activeDetectors, state);

  String filterID =
    MetadataTools.createLSID("Filter", series, state.nextFilter);
  store.setFilterID(filterID, series, state.nextFilter);
  store.setLightPathEmissionFilterRef(
    filterID, series, channel, 0);

  state.nextFilterDetector++;
  state.nextFilter++;
}

private void addSkippedFilters(
  MetadataStore store, int series, int index,
  List<Boolean> activeDetectors, ChannelPopulationState state)
{
  if (state.nextDetector - state.firstDetector != getSizeC() &&
    cutIns[index] != null &&
    state.nextDetector >= cutIns[index].size())
  {
    while (state.nextFilterDetector < state.firstDetector) {
      createFilter(store, series, state.nextFilter);
      state.nextFilterDetector++;
      state.nextFilter++;
    }
  }

  while (activeDetectors != null &&
    state.nextFilterDetector < activeDetectors.size() &&
    !activeDetectors.get(state.nextFilterDetector))
  {
    createFilter(store, series, state.nextFilter);
    state.nextFilterDetector++;
    state.nextFilter++;
  }
}

private void createFilter(
  MetadataStore store, int series, int filter)
{
  String filterID =
    MetadataTools.createLSID("Filter", series, filter);
  store.setFilterID(filterID, series, filter);
}

private void populatePlanes(
  MetadataStore store, int series, int index)
{
  PlanePosition position = getPlanePosition(series, index);

  for (int image = 0; image < getImageCount(); image++) {
    if (position.x != null) {
      store.setPlanePositionX(position.x, series, image);
    }
    if (position.y != null) {
      store.setPlanePositionY(position.y, series, image);
    }

    store.setPlanePositionZ(posZ[index], series, image);
    populatePlaneTimestamp(store, series, index, image);
    populatePlaneExposure(store, series, index, image);
  }
}

private PlanePosition getPlanePosition(int series, int index) {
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

  x = checkFlip(flipX[index], x);
  y = checkFlip(flipY[index], y);

  return new PlanePosition(x, y);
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

private void populatePlaneExposure(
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
  throws FormatException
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

private static final class LaserSelection {
  private final List<Integer> validIntensities;
  private final Set<Integer> ignoredChannels;

  private LaserSelection(
    List<Integer> validIntensities,
    Set<Integer> ignoredChannels)
  {
    this.validIntensities = validIntensities;
    this.ignoredChannels = ignoredChannels;
  }
}

private static final class ChannelPopulationState {
  private final int firstDetector;
  private int nextDetector;
  private int nextFilter;
  private int nextFilterDetector;

  private ChannelPopulationState(int firstDetector) {
    this.firstDetector = firstDetector;
    this.nextDetector = firstDetector;
  }
}

private static final class PlanePosition {
  private final Length x;
  private final Length y;

  private PlanePosition(Length x, Length y) {
    this.x = x;
    this.y = y;
  }
}