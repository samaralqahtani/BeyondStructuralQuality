private void initMetadata(String xml) throws FormatException, IOException {
  validateOMEXMLService();

  MetadataStore store = makeFilterMetadata();
  String wrappedXML = wrapAndSanitizeXML(xml);

  translateMetadata(getMetadataRoot(wrappedXML));
  addImageNameMetadata();
  initializeChannelMappings();

  MetadataTools.populatePixels(store, this, true, false);
  populateSeriesMetadata(store);
  setSeries(0);
}

private void validateOMEXMLService() throws FormatException {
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
  String wrappedXML =
    "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" +
    xml + "</LEICA>";

  wrappedXML = XMLTools.sanitizeXML(wrappedXML);
  LOGGER.trace(wrappedXML);
  return wrappedXML;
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
    int tileIndex = getTileIndex(series);
    if (realChannel[tileIndex] != null) {
      continue;
    }

    CoreMetadata metadata = core.get(series);
    realChannel[tileIndex] = new int[metadata.sizeC];

    for (int channel = 0; channel < metadata.sizeC; channel++) {
      String lut = nextLut < lutNames.size() ?
        lutNames.get(nextLut++).toLowerCase() : "";

      if (!CHANNEL_PRIORITIES.containsKey(lut)) {
        lut = "";
      }
      realChannel[tileIndex][channel] = CHANNEL_PRIORITIES.get(lut).intValue();
    }

    calculateSortedChannelOrder(realChannel[tileIndex]);
  }
}

private int[] calculateSortedChannelOrder(int[] channels) {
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

private void populateSeriesMetadata(MetadataStore store) {
  int roiCount = 0;

  for (int series = 0; series < getSeriesCount(); series++) {
    setSeries(series);
    int tileIndex = getTileIndex(series);

    String instrumentID = populateInstrumentMetadata(store, series, tileIndex);
    String objectiveID = populateObjectiveMetadata(store, series, tileIndex);

    populateFilterMetadata(store, series, tileIndex);
    populateLaserMetadata(store, series, tileIndex);
    linkImageToInstrument(
      store, series, tileIndex, instrumentID, objectiveID);

    populateImageMetadata(store, series, tileIndex);
    populatePixelDimensions(store, series, tileIndex);
    populateDetectorMetadata(store, series, tileIndex);
    populateChannelMetadata(store, series, tileIndex);
    populatePlaneMetadata(store, series, tileIndex);

    roiCount = populateROIMetadata(store, series, tileIndex, roiCount);
  }
}

private String populateInstrumentMetadata(
  MetadataStore store, int series, int tileIndex)
{
  String instrumentID = MetadataTools.createLSID("Instrument", series);
  store.setInstrumentID(instrumentID, series);
  store.setMicroscopeModel(microscopeModels[tileIndex], series);
  store.setMicroscopeType(
    MetadataTools.getMicroscopeType("Other"), series);
  return instrumentID;
}

private String populateObjectiveMetadata(
  MetadataStore store, int series, int tileIndex)
{
  String objectiveID =
    MetadataTools.createLSID("Objective", series, 0);

  store.setObjectiveID(objectiveID, series, 0);
  store.setObjectiveLensNA(lensNA[tileIndex], series, 0);
  store.setObjectiveSerialNumber(serialNumber[tileIndex], series, 0);

  if (magnification[tileIndex] != null) {
    store.setObjectiveNominalMagnification(
      magnification[tileIndex], series, 0);
  }

  store.setObjectiveImmersion(
    MetadataTools.getImmersion(immersions[tileIndex]), series, 0);
  store.setObjectiveCorrection(
    MetadataTools.getCorrection(corrections[tileIndex]), series, 0);
  store.setObjectiveModel(objectiveModels[tileIndex], series, 0);

  return objectiveID;
}

private void populateFilterMetadata(
  MetadataStore store, int series, int tileIndex)
{
  if (cutIns[tileIndex] == null || filterModels[tileIndex] == null) {
    return;
  }

  trimExcessCutIns(tileIndex);

  for (int filter = 0; filter < cutIns[tileIndex].size(); filter++) {
    String filterID =
      MetadataTools.createLSID("Filter", series, filter);

    store.setFilterID(filterID, series, filter);

    if (filter < filterModels[tileIndex].size()) {
      store.setFilterModel(
        filterModels[tileIndex].get(filter), series, filter);
    }

    store.setTransmittanceRangeCutIn(
      cutIns[tileIndex].get(filter), series, filter);
    store.setTransmittanceRangeCutOut(
      cutOuts[tileIndex].get(filter), series, filter);
  }
}

private void trimExcessCutIns(int tileIndex) {
  List<Length> cuts = cutIns[tileIndex];
  List<String> models = filterModels[tileIndex];

  if (cuts.size() < models.size() * 2) {
    return;
  }

  int excess = cuts.size() - models.size();
  for (int i = 0; i < excess; i++) {
    cuts.remove(models.size());
  }
}

private void populateLaserMetadata(
  MetadataStore store, int series, int tileIndex)
{
  List<Double> lasers = laserWavelength[tileIndex];
  if (lasers == null) {
    return;
  }

  removeZeroWavelengths(lasers);
  populateLaserDefinitions(store, series, lasers);

  if (lasers.isEmpty()) {
    return;
  }

  List<Double> intensities = laserIntensity[tileIndex];
  List<Boolean> active = laserActive[tileIndex];
  List<Boolean> frap = laserFrap[tileIndex];

  LaserSelection selection =
    selectValidLaserIntensities(lasers, intensities, active);

  boolean noNames = shouldIgnoreChannelNames(tileIndex, frap);
  applyLaserSettings(
    store, series, tileIndex, lasers, intensities, selection, noNames);
}

private void removeZeroWavelengths(List<Double> lasers) {
  int index = 0;
  while (index < lasers.size()) {
    if (lasers.get(index).doubleValue() == 0) {
      lasers.remove(index);
    }
    else {
      index++;
    }
  }
}

private void populateLaserDefinitions(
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

private LaserSelection selectValidLaserIntensities(
  List<Double> lasers, List<Double> intensities, List<Boolean> active)
{
  int laserCount = lasers.size();
  Set<Integer> ignoredChannels = new HashSet<Integer>();
  Set<Integer> channelsWithValidIntensity = new HashSet<Integer>();
  List<Integer> validIntensities = new ArrayList<Integer>();

  for (int index = 0; index < intensities.size(); index++) {
    int channel = index / laserCount;

    if (intensities.get(index).doubleValue() < 100) {
      validIntensities.add(index);
      channelsWithValidIntensity.add(channel);
    }
    ignoredChannels.add(channel);
  }

  ignoredChannels.removeAll(channelsWithValidIntensity);
  removeInactiveAndAmbiguousLasers(
    validIntensities, ignoredChannels, active, laserCount);

  return new LaserSelection(validIntensities, ignoredChannels);
}

private void removeInactiveAndAmbiguousLasers(
  List<Integer> validIntensities, Set<Integer> ignoredChannels,
  List<Boolean> active, int laserCount)
{
  Set<Integer> toRemove = new HashSet<Integer>();
  int activeCount = active == null ? 0 : active.size();

  for (int index = 0; index < validIntensities.size(); index++) {
    if (index < activeCount && !active.get(index).booleanValue()) {
      toRemove.add(validIntensities.get(index));
    }

    int next = index + 1;
    if (next >= validIntensities.size()) {
      continue;
    }

    int channel = validIntensities.get(index) / laserCount;
    int nextChannel = validIntensities.get(next) / laserCount;

    if (nextChannel == channel) {
      toRemove.add(validIntensities.get(index));
      toRemove.add(validIntensities.get(next));
      ignoredChannels.add(index);
    }
  }

  validIntensities.removeAll(toRemove);
}

private boolean shouldIgnoreChannelNames(
  int tileIndex, List<Boolean> frap)
{
  boolean noNames = true;

  if (channelNames[tileIndex] != null) {
    for (String name : channelNames[tileIndex]) {
      if (name != null && !name.isEmpty()) {
        noNames = false;
        break;
      }
    }
  }

  if (!noNames && frap != null) {
    for (Boolean isFrap : frap) {
      if (!isFrap.booleanValue()) {
        return true;
      }
    }
  }

  return noNames;
}

private void applyLaserSettings(
  MetadataStore store, int series, int tileIndex, List<Double> lasers,
  List<Double> intensities, LaserSelection selection, boolean noNames)
{
  int nextChannel = 0;
  int nextFilter = 0;

  for (Integer intensityIndex : selection.validIntensities) {
    double intensity = intensities.get(intensityIndex).doubleValue();
    int laser = intensityIndex.intValue() % lasers.size();
    double wavelength = lasers.get(laser).doubleValue();

    if (wavelength == 0) {
      nextChannel++;
      continue;
    }

    nextChannel = findNextLaserChannel(
      tileIndex, nextChannel, selection.ignoredChannels, noNames);

    if (nextChannel < getEffectiveSizeC()) {
      setChannelLaserMetadata(
        store, series, nextChannel, laser, intensity, wavelength);
      nextFilter = advanceLaserFilter(tileIndex, nextFilter, wavelength);
    }

    nextChannel++;
  }
}

private int findNextLaserChannel(
  int tileIndex, int channel, Set<Integer> ignoredChannels, boolean noNames)
{
  while (ignoredChannels.contains(channel)) {
    channel++;
  }

  while (channelNames != null &&
    channel < getEffectiveSizeC() &&
    channelNames[tileIndex] != null &&
    isEmpty(channelNames[tileIndex][channel]) &&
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
  double intensity, double wavelength)
{
  String laserID =
    MetadataTools.createLSID("LightSource", series, laser);

  store.setChannelLightSourceSettingsID(laserID, series, channel);
  store.setChannelLightSourceSettingsAttenuation(
    new PercentFraction((float) intensity / 100f), series, channel);

  Length excitation = FormatTools.getExcitationWavelength(wavelength);
  if (excitation != null) {
    store.setChannelExcitationWavelength(excitation, series, channel);
  }
}

private int advanceLaserFilter(
  int tileIndex, int nextFilter, double wavelength)
{
  if (wavelength <= 0 ||
    cutIns[tileIndex] == null ||
    nextFilter >= cutIns[tileIndex].size())
  {
    return nextFilter;
  }

  double cutIn = getNanometerValue(cutIns[tileIndex].get(nextFilter));

  while (cutIn - wavelength > 20) {
    nextFilter++;
    if (nextFilter >= cutIns[tileIndex].size()) {
      return nextFilter;
    }
    cutIn = getNanometerValue(cutIns[tileIndex].get(nextFilter));
  }

  return nextFilter + 1;
}

private double getNanometerValue(Length length) {
  return length.value(UNITS.NANOMETER).doubleValue();
}

private void linkImageToInstrument(
  MetadataStore store, int series, int tileIndex,
  String instrumentID, String objectiveID)
{
  store.setImageInstrumentRef(instrumentID, series);
  store.setObjectiveSettingsID(objectiveID, series);
  store.setObjectiveSettingsRefractiveIndex(
    refractiveIndex[tileIndex], series);
}

private void populateImageMetadata(
  MetadataStore store, int series, int tileIndex)
{
  store.setImageDescription(descriptions[tileIndex], series);

  if (acquiredDate[tileIndex] > 0) {
    long acquisitionTime = (long) (acquiredDate[tileIndex] * 1000);
    String date = DateTools.convertDate(
      acquisitionTime, DateTools.COBOL,
      DateTools.ISO8601_FORMAT, false);
    store.setImageAcquisitionDate(new Timestamp(date), series);
  }

  store.setImageName(imageNames[tileIndex].trim(), series);
}

private void populatePixelDimensions(
  MetadataStore store, int series, int tileIndex)
{
  Length sizeX =
    FormatTools.getPhysicalSizeX(physicalSizeXs.get(tileIndex));
  Length sizeY =
    FormatTools.getPhysicalSizeY(physicalSizeYs.get(tileIndex));
  Length sizeZ =
    FormatTools.getPhysicalSizeZ(zSteps[tileIndex]);

  if (sizeX != null) {
    store.setPixelsPhysicalSizeX(sizeX, series);
  }
  if (sizeY != null) {
    store.setPixelsPhysicalSizeY(sizeY, series);
  }
  if (sizeZ != null) {
    store.setPixelsPhysicalSizeZ(sizeZ, series);
  }
  if (tSteps[tileIndex] != null) {
    store.setPixelsTimeIncrement(
      new Time(tSteps[tileIndex], UNITS.SECOND), series);
  }
}

private void populateDetectorMetadata(
  MetadataStore store, int series, int tileIndex)
{
  List<String> detectors = detectorModels[tileIndex];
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
    store.setDetectorZoom(
      zooms[tileIndex], series, detectorIndex);
    store.setDetectorType(
      DetectorType.PMT, series, detectorIndex);

    if (isActiveDetector(tileIndex, detectorIndex)) {
      Double[] offsets = detectorOffsets[tileIndex];
      if (offsets != null && nextChannel < offsets.length) {
        store.setDetectorOffset(
          offsets[nextChannel++], series, detectorIndex);
      }
    }
  }
}

private boolean isActiveDetector(int tileIndex, int detectorIndex) {
  List<Boolean> active = activeDetector[tileIndex];
  if (active == null) {
    return false;
  }

  int activeIndex =
    active.size() - getEffectiveSizeC() + detectorIndex;

  return activeIndex >= 0 &&
    activeIndex < active.size() &&
    active.get(activeIndex).booleanValue();
}

private void populateChannelMetadata(
  MetadataStore store, int series, int tileIndex)
{
  List<Boolean> activeDetectors = activeDetector[tileIndex];
  List<String> detectors = detectorModels[tileIndex];

  int firstDetector = activeDetectors == null ?
    0 : activeDetectors.size() - getEffectiveSizeC();

  ChannelCursor cursor =
    createChannelCursor(tileIndex, activeDetectors, firstDetector);

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    populateChannelDetectorSettings(
      store, series, tileIndex, channel, detectors,
      activeDetectors, firstDetector, cursor);

    populateBasicChannelMetadata(
      store, series, tileIndex, channel);

    populateChannelFilterMetadata(
      store, series, tileIndex, channel,
      activeDetectors, firstDetector, cursor);
  }
}

private ChannelCursor createChannelCursor(
  int tileIndex, List<Boolean> activeDetectors, int firstDetector)
{
  ChannelCursor cursor = new ChannelCursor();
  cursor.nextDetector = firstDetector;

  if (activeDetectors == null ||
    cutIns[tileIndex] == null ||
    filterModels[tileIndex] == null ||
    activeDetectors.size() <= cutIns[tileIndex].size() ||
    activeDetectors.size() < 2)
  {
    return cursor;
  }

  int last = activeDetectors.size() - 1;
  if (!activeDetectors.get(last).booleanValue() ||
    !activeDetectors.get(last - 1).booleanValue())
  {
    return cursor;
  }

  cursor.nextFilterDetector =
    activeDetectors.size() - cutIns[tileIndex].size();

  if (cutIns[tileIndex].size() > filterModels[tileIndex].size()) {
    cursor.nextFilterDetector += filterModels[tileIndex].size();
    cursor.nextFilter += filterModels[tileIndex].size();
  }

  return cursor;
}

private void populateChannelDetectorSettings(
  MetadataStore store, int series, int tileIndex, int channel,
  List<String> detectors, List<Boolean> activeDetectors,
  int firstDetector, ChannelCursor cursor)
{
  if (activeDetectors == null) {
    return;
  }

  while (cursor.nextDetector >= 0 &&
    cursor.nextDetector < activeDetectors.size() &&
    !activeDetectors.get(cursor.nextDetector).booleanValue())
  {
    cursor.nextDetector++;
  }

  int relativeDetector = cursor.nextDetector - firstDetector;
  if (cursor.nextDetector >= activeDetectors.size() ||
    detectors == null ||
    relativeDetector >= detectors.size())
  {
    return;
  }

  String detectorID =
    MetadataTools.createLSID("Detector", series, relativeDetector);
  store.setDetectorSettingsID(detectorID, series, channel);
  cursor.nextDetector++;

  if (detectorOffsets[tileIndex] != null &&
    channel < detectorOffsets[tileIndex].length)
  {
    store.setDetectorSettingsOffset(
      detectorOffsets[tileIndex][channel], series, channel);
  }

  if (gains[tileIndex] != null) {
    store.setDetectorSettingsGain(
      gains[tileIndex][channel], series, channel);
  }
}

private void populateBasicChannelMetadata(
  MetadataStore store, int series, int tileIndex, int channel)
{
  if (channelNames[tileIndex] != null) {
    store.setChannelName(
      channelNames[tileIndex][channel], series, channel);
  }

  if (pinholes[tileIndex] != null) {
    store.setChannelPinholeSize(
      new Length(pinholes[tileIndex], UNITS.MICROMETER),
      series, channel);
  }

  if (exWaves[tileIndex] != null &&
    exWaves[tileIndex][channel] != null &&
    exWaves[tileIndex][channel] > 1)
  {
    Length excitation =
      FormatTools.getExcitationWavelength(
        exWaves[tileIndex][channel]);

    if (excitation != null) {
      store.setChannelExcitationWavelength(
        excitation, series, channel);
    }
  }

  Color color = getChannelColor(realChannel[tileIndex][channel]);
  if (!isRGB()) {
    store.setChannelColor(color, series, channel);
  }
}

private void populateChannelFilterMetadata(
  MetadataStore store, int series, int tileIndex, int channel,
  List<Boolean> activeDetectors, int firstDetector,
  ChannelCursor cursor)
{
  Color channelColor =
    getChannelColor(realChannel[tileIndex][channel]);

  if (channelColor.getValue() == -1 || cursor.nextFilter < 0) {
    return;
  }

  addSkippedDetectorFilters(
    store, series, tileIndex, activeDetectors,
    firstDetector, cursor);
  addInactiveDetectorFilters(
    store, series, activeDetectors, cursor);

  String filterID =
    MetadataTools.createLSID("Filter", series, cursor.nextFilter);
  store.setFilterID(filterID, series, cursor.nextFilter);
  store.setLightPathEmissionFilterRef(
    filterID, series, channel, 0);

  cursor.nextFilterDetector++;
  cursor.nextFilter++;
}

private void addSkippedDetectorFilters(
  MetadataStore store, int series, int tileIndex,
  List<Boolean> activeDetectors, int firstDetector,
  ChannelCursor cursor)
{
  if (cursor.nextDetector - firstDetector == getSizeC() ||
    cutIns[tileIndex] == null ||
    cursor.nextDetector < cutIns[tileIndex].size())
  {
    return;
  }

  while (cursor.nextFilterDetector < firstDetector) {
    createFilter(store, series, cursor.nextFilter);
    cursor.nextFilterDetector++;
    cursor.nextFilter++;
  }
}

private void addInactiveDetectorFilters(
  MetadataStore store, int series,
  List<Boolean> activeDetectors, ChannelCursor cursor)
{
  while (activeDetectors != null &&
    cursor.nextFilterDetector < activeDetectors.size() &&
    !activeDetectors.get(cursor.nextFilterDetector).booleanValue())
  {
    createFilter(store, series, cursor.nextFilter);
    cursor.nextFilterDetector++;
    cursor.nextFilter++;
  }
}

private void createFilter(
  MetadataStore store, int series, int filter)
{
  String filterID =
    MetadataTools.createLSID("Filter", series, filter);
  store.setFilterID(filterID, series, filter);
}

private void populatePlaneMetadata(
  MetadataStore store, int series, int tileIndex)
{
  for (int plane = 0; plane < getImageCount(); plane++) {
    PlanePosition position =
      calculatePlanePosition(series, tileIndex);

    if (position.x != null) {
      store.setPlanePositionX(position.x, series, plane);
    }
    if (position.y != null) {
      store.setPlanePositionY(position.y, series, plane);
    }

    store.setPlanePositionZ(posZ[tileIndex], series, plane);
    populatePlaneTimestamp(store, series, tileIndex, plane);
    populatePlaneExposure(store, series, tileIndex, plane);
  }
}

private PlanePosition calculatePlanePosition(
  int series, int tileIndex)
{
  Length x = posX[tileIndex];
  Length y = posY[tileIndex];

  if (series < fieldPosX.size() && fieldPosX.get(series) != null) {
    x = fieldPosX.get(series);
  }
  if (series < fieldPosY.size() && fieldPosY.get(series) != null) {
    y = fieldPosY.get(series);
  }

  if (swapXY[tileIndex]) {
    Length temporary = x;
    x = y;
    y = temporary;
  }

  x = checkFlip(flipX[tileIndex], x);
  y = checkFlip(flipY[tileIndex], y);

  return new PlanePosition(x, y);
}

private void populatePlaneTimestamp(
  MetadataStore store, int series, int tileIndex, int plane)
{
  if (timestamps[tileIndex] == null ||
    timestamps[tileIndex][plane] == null)
  {
    return;
  }

  double timestamp = timestamps[tileIndex][plane];

  if (timestamps[tileIndex][0] == acquiredDate[tileIndex]) {
    timestamp -= acquiredDate[tileIndex];
  }
  else if (timestamp == acquiredDate[tileIndex] && plane > 0) {
    timestamp = timestamps[tileIndex][0];
  }

  store.setPlaneDeltaT(
    new Time(timestamp, UNITS.SECOND), series, plane);
}

private void populatePlaneExposure(
  MetadataStore store, int series, int tileIndex, int plane)
{
  if (expTimes[tileIndex] == null) {
    return;
  }

  int channel = getZCTCoords(plane)[1];
  if (expTimes[tileIndex][channel] != null) {
    store.setPlaneExposureTime(
      new Time(expTimes[tileIndex][channel], UNITS.SECOND),
      series, plane);
  }
}

private int populateROIMetadata(
  MetadataStore store, int series, int tileIndex, int roiCount)
{
  if (imageROIs[tileIndex] == null) {
    return roiCount;
  }

  for (int roi = 0; roi < imageROIs[tileIndex].length; roi++) {
    if (imageROIs[tileIndex][roi] != null) {
      imageROIs[tileIndex][roi].storeROI(
        store, series, roiCount++, roi);
    }
  }

  return roiCount;
}

private static final class LaserSelection {
  private final List<Integer> validIntensities;
  private final Set<Integer> ignoredChannels;

  private LaserSelection(
    List<Integer> validIntensities, Set<Integer> ignoredChannels)
  {
    this.validIntensities = validIntensities;
    this.ignoredChannels = ignoredChannels;
  }
}

private static final class ChannelCursor {
  private int nextDetector;
  private int nextFilter;
  private int nextFilterDetector;
}

private static final class PlanePosition {
  private final Length x;
  private final Length y;

  private PlanePosition(Length x, Length y) {
    this.x = x;
    this.y = y;
  }
}