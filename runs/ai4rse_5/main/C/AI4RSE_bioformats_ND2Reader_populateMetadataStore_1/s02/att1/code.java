private void populateMetadataStore(ND2Handler handler) throws FormatException {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateImageNames(store, handler);
  ArrayList<String> channelNames = initializeChannelColors(handler);

  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  String instrumentID = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentID, 0);
  linkInstrumentAndSetChannelColors(store, instrumentID);
  populatePhysicalDimensions(store, handler);
  resolveExposureTimes(handler);
  populatePlaneMetadata(store, handler);

  if (handler == null) {
    setSeries(0);
    return;
  }

  populateInstrumentMetadata(store, handler, channelNames);
  setSeries(0);

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
    handler.populateROIs(store);
  }
}

private void populateImageNames(MetadataStore store, ND2Handler handler) {
  if (handler == null) {
    return;
  }

  String filename = new Location(getCurrentFile()).getName();
  ArrayList<String> positionNames = handler.getPositionNames();
  int nameWidth = String.valueOf(getSeriesCount()).length();

  for (int series = 0; series < getSeriesCount(); series++) {
    String defaultSuffix =
      String.format("(series %0" + nameWidth + "d)", series + 1);
    String suffix = series < positionNames.size() &&
      !positionNames.get(series).equals("") ?
      positionNames.get(series) : defaultSuffix;

    store.setImageName((filename + " " + suffix).trim(), series);
  }
}

private ArrayList<String> initializeChannelColors(ND2Handler handler) {
  colors = new int[getEffectiveSizeC()];
  if (handler == null) {
    return null;
  }

  ArrayList<String> channelNames = handler.getChannelNames();
  if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
    channelNames = backupHandler.getChannelNames();
  }
  if (channelNames.size() < getEffectiveSizeC()) {
    channelNames = textChannelNames;
  }

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < channelNames.size()) {
      Integer color = channelColors.get(channelNames.get(channel));
      colors[channel] = color == null ? 0 : color;
    }
  }
  return channelNames;
}

private void linkInstrumentAndSetChannelColors(
  MetadataStore store, String instrumentID)
{
  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageInstrumentRef(instrumentID, series);

    for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
      int color = colors[channel];
      int red = color & 0xff;
      int green = (color >> 8) & 0xff;
      int blue = (color >> 16) & 0xff;

      if (red != 0 || green != 0 || blue != 0) {
        store.setChannelColor(
          new Color(red, green, blue, 255), series, channel);
      }
    }
  }
}

private void populatePhysicalDimensions(
  MetadataStore store, ND2Handler handler)
{
  if (handler == null) {
    return;
  }

  double handlerSizeX = handler.getPixelSizeX();
  double handlerSizeY = handler.getPixelSizeY();
  double handlerSizeZ = handler.getPixelSizeZ();

  for (int series = 0; series < getSeriesCount(); series++) {
    Length sizeX = trueSizeX > 0 ?
      FormatTools.getPhysicalSizeX(trueSizeX) :
      FormatTools.getPhysicalSizeX(handlerSizeX);
    if (sizeX != null) {
      store.setPixelsPhysicalSizeX(sizeX, series);
    }

    Length sizeY = getPhysicalSizeY(handlerSizeX, handlerSizeY);
    if (sizeY != null) {
      store.setPixelsPhysicalSizeY(sizeY, series);
    }

    Length sizeZ = trueSizeZ != null && trueSizeZ > 0 ?
      FormatTools.getPhysicalSizeZ(trueSizeZ) :
      FormatTools.getPhysicalSizeZ(handlerSizeZ);
    if (sizeZ != null) {
      store.setPixelsPhysicalSizeZ(sizeZ, series);
    }
  }
}

private Length getPhysicalSizeY(double handlerSizeX, double handlerSizeY) {
  if (trueSizeY > 0) {
    return FormatTools.getPhysicalSizeY(trueSizeY);
  }
  if (trueSizeX > 0) {
    return FormatTools.getPhysicalSizeY(trueSizeX);
  }

  Length sizeY = FormatTools.getPhysicalSizeY(handlerSizeY);
  return sizeY == null ?
    FormatTools.getPhysicalSizeY(handlerSizeX) : sizeY;
}

private void resolveExposureTimes(ND2Handler handler) {
  for (Double time : exposureTime) {
    addGlobalMetaList("Exposure time (text)", time);
  }

  if (handler == null || handler.getExposureTimes().isEmpty()) {
    return;
  }

  ArrayList<Double> primaryExposureTimes = handler.getExposureTimes();
  for (Double time : primaryExposureTimes) {
    addGlobalMetaList("Exposure time (primary XML)", time);
  }

  ArrayList<Double> secondaryExposureTimes = null;
  if (backupHandler != null) {
    secondaryExposureTimes = backupHandler.getExposureTimes();
    for (Double time : secondaryExposureTimes) {
      addGlobalMetaList("Exposure time (secondary XML)", time);
    }
  }

  boolean textExposureTimesInvalid =
    exposureTime.isEmpty() ||
    primaryExposureTimes.size() == 1 ||
    exposureTime.size() % getSizeC() != 0;

  if (textExposureTimesInvalid) {
    exposureTime = primaryExposureTimes;
    if (secondaryExposureTimes != null &&
        secondaryExposureTimes.size() > exposureTime.size())
    {
      exposureTime = secondaryExposureTimes;
    }
  }
  else if (secondaryExposureTimes == null ||
           secondaryExposureTimes.isEmpty())
  {
    exposureTime = primaryExposureTimes;
  }
  else if (secondaryExposureTimes.size() == exposureTime.size()) {
    exposureTime = secondaryExposureTimes;
  }
}

private void populatePlaneMetadata(
  MetadataStore store, ND2Handler handler)
{
  int zcPlanes =
    getImageCount() / ((split ? getSizeC() : 1) * getSizeT());

  initializeStagePositions(handler);

  for (int series = 0; series < getSeriesCount(); series++) {
    populatePlaneTiming(store, series, zcPlanes);
    populateStagePositions(store, series, zcPlanes);
  }
}

private void initializeStagePositions(ND2Handler handler) {
  if (handler == null) {
    return;
  }
  if (posX == null) {
    posX = handler.getXPositions();
  }
  if (posY == null) {
    posY = handler.getYPositions();
  }
  if (posZ == null) {
    posZ = handler.getZPositions();
  }
}

private void populatePlaneTiming(
  MetadataStore store, int series, int zcPlanes)
{
  if (tsT.isEmpty()) {
    return;
  }

  setSeries(series);
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    setPlaneDeltaT(store, series, plane, coordinates, zcPlanes);
    setPlaneExposureTime(store, series, plane, coordinates[1]);
  }
}

private void setPlaneDeltaT(
  MetadataStore store, int series, int plane, int[] coordinates,
  int zcPlanes)
{
  int timestampIndex = getTimestampIndex(
    series, plane, coordinates, zcPlanes);

  if (timestampIndex < tsT.size()) {
    store.setPlaneDeltaT(
      new Time(tsT.get(timestampIndex), UNITS.SECOND), series, plane);
  }
}

private int getTimestampIndex(
  int series, int plane, int[] coordinates, int zcPlanes)
{
  int timestampIndex = coordinates[0];

  if (!split || getSeriesCount() == 1) {
    timestampIndex = getIndex(
      coordinates[0], split ? 0 : coordinates[1], 0);
  }

  timestampIndex +=
    (coordinates[2] * getSeriesCount() + series) * zcPlanes;

  if (tsT.size() == getImageCount()) {
    return plane;
  }
  if (tsT.size() == getSizeZ()) {
    return coordinates[0];
  }
  if (tsT.size() == getSizeZ() * getSizeT()) {
    return plane / getEffectiveSizeC();
  }
  return timestampIndex;
}

private void setPlaneExposureTime(
  MetadataStore store, int series, int plane, int channel)
{
  int index = series * getSizeC() + channel;

  if (exposureTime.size() >= getSizeC() &&
      exposureTime.size() < getSizeC() * getSeriesCount())
  {
    index = channel;
  }
  else if (exposureTime.size() == 1) {
    index = 0;
  }

  if (index < exposureTime.size() && exposureTime.get(index) != null) {
    store.setPlaneExposureTime(
      new Time(exposureTime.get(index), UNITS.SECOND), series, plane);
  }
}

private void populateStagePositions(
  MetadataStore store, int series, int zcPlanes)
{
  String positionSuffix = "for position";

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    int index = coordinates[0] +
      (coordinates[2] * getSeriesCount() + series) * zcPlanes;

    index = setPlanePositionX(
      store, series, plane, index, positionSuffix);
    setPlanePositionY(store, series, plane, index, positionSuffix);
    setPlanePositionZ(store, series, plane, index, positionSuffix);
  }
}

private int setPlanePositionX(
  MetadataStore store, int series, int plane, int index,
  String positionSuffix)
{
  if (posX == null) {
    return index;
  }

  if (index >= posX.size()) {
    index = series;
  }
  if (index < posX.size()) {
    Length position = posX.get(index);
    String key = "X position ";
    store.setPlanePositionX(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key + positionSuffix, position);
  }
  return index;
}

private void setPlanePositionY(
  MetadataStore store, int series, int plane, int index,
  String positionSuffix)
{
  if (posY != null && index < posY.size()) {
    Length position = posY.get(index);
    String key = "Y position ";
    store.setPlanePositionY(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key + positionSuffix, position);
  }
}

private void setPlanePositionZ(
  MetadataStore store, int series, int plane, int index,
  String positionSuffix)
{
  if (posZ != null && index < posZ.size()) {
    Length position = posZ.get(index);
    String key = "Z position " + positionSuffix + ", plane";
    store.setPlanePositionZ(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key, position);
  }
}

private void populateInstrumentMetadata(
  MetadataStore store, ND2Handler handler,
  ArrayList<String> channelNames)
{
  String detectorID = MetadataTools.createLSID("Detector", 0, 0);
  store.setDetectorID(detectorID, 0, 0);
  store.setDetectorModel(handler.getCameraModel(), 0, 0);
  store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

  ArrayList<String> modalities = handler.getModalities();
  ArrayList<String> binnings = handler.getBinnings();
  ArrayList<Double> speeds = handler.getSpeeds();
  ArrayList<Double> gains = handler.getGains();
  ArrayList<Double> temperatures = handler.getTemperatures();
  ArrayList<Double> excitationWavelengths =
    handler.getExcitationWavelengths();
  ArrayList<Double> emissionWavelengths =
    handler.getEmissionWavelengths();

  if (backupHandler != null) {
    if (emissionWavelengths.isEmpty()) {
      emissionWavelengths = backupHandler.getEmissionWavelengths();
    }
    if (excitationWavelengths.isEmpty()) {
      excitationWavelengths = backupHandler.getExcitationWavelengths();
    }
  }

  populateChannelMetadata(
    store, handler, detectorID, channelNames, modalities, binnings,
    speeds, gains, excitationWavelengths, emissionWavelengths);
  populateTemperatures(store, temperatures);
  populateDetectorVoltage(store, handler);
  populateObjectiveMetadata(store, handler);
}

private void populateChannelMetadata(
  MetadataStore store, ND2Handler handler, String detectorID,
  ArrayList<String> channelNames, ArrayList<String> modalities,
  ArrayList<String> binnings, ArrayList<Double> speeds,
  ArrayList<Double> gains, ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths)
{
  Double pinholeSize = handler.getPinholeSize();

  for (int series = 0; series < getSeriesCount(); series++) {
    for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
      populateChannelMetadata(
        store, series, channel, detectorID, pinholeSize, channelNames,
        modalities, binnings, speeds, gains, excitationWavelengths,
        emissionWavelengths);
    }
  }
}

private void populateChannelMetadata(
  MetadataStore store, int series, int channel, String detectorID,
  Double pinholeSize, ArrayList<String> channelNames,
  ArrayList<String> modalities, ArrayList<String> binnings,
  ArrayList<Double> speeds, ArrayList<Double> gains,
  ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths)
{
  if (pinholeSize != null) {
    store.setChannelPinholeSize(
      new Length(pinholeSize, UNITS.MICROMETER), series, channel);
  }

  if (channel < channelNames.size()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
  else if (channelNames.size() >= getEffectiveSizeC()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }

  if (channel < modalities.size()) {
    store.setChannelAcquisitionMode(
      MetadataTools.getAcquisitionMode(modalities.get(channel)),
      series, channel);
  }

  populateChannelWavelengths(
    store, series, channel, excitationWavelengths, emissionWavelengths);

  if (channel < binnings.size()) {
    store.setDetectorSettingsBinning(
      MetadataTools.getBinning(binnings.get(channel)), series, channel);
  }
  if (channel < gains.size()) {
    store.setDetectorSettingsGain(gains.get(channel), series, channel);
  }
  if (channel < speeds.size()) {
    store.setDetectorSettingsReadOutRate(
      new Frequency(speeds.get(channel), UNITS.HERTZ), series, channel);
  }

  store.setDetectorSettingsID(detectorID, series, channel);
}

private void populateChannelWavelengths(
  MetadataStore store, int series, int channel,
  ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths)
{
  if (channel < emissionWavelengths.size() ||
      channel < textEmissionWavelengths.size())
  {
    Double value = channel < emissionWavelengths.size() ?
      emissionWavelengths.get(channel) :
      textEmissionWavelengths.get(channel);
    Length emission = FormatTools.getEmissionWavelength(value);
    if (emission != null) {
      store.setChannelEmissionWavelength(emission, series, channel);
    }
  }
  else if (!emissionWavelengths.isEmpty() ||
           !textEmissionWavelengths.isEmpty())
  {
    store.setChannelColor(
      new Color(255, 255, 255, 255), series, channel);
  }

  if (channel < excitationWavelengths.size()) {
    Length excitation = FormatTools.getExcitationWavelength(
      excitationWavelengths.get(channel));
    if (excitation != null) {
      store.setChannelExcitationWavelength(excitation, series, channel);
    }
  }
}

private void populateTemperatures(
  MetadataStore store, ArrayList<Double> temperatures)
{
  for (int series = 0; series < getSeriesCount(); series++) {
    int index = series * getSizeC();
    if (index < temperatures.size()) {
      store.setImagingEnvironmentTemperature(
        new Temperature(temperatures.get(index), UNITS.CELSIUS), series);
    }
  }
}

private void populateDetectorVoltage(
  MetadataStore store, ND2Handler handler)
{
  Double voltage = handler.getVoltage();
  if (voltage != null) {
    store.setDetectorSettingsVoltage(
      new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
  }
}

private void populateObjectiveMetadata(
  MetadataStore store, ND2Handler handler)
{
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
  store.setObjectiveImmersion(
    MetadataTools.getImmersion(immersion == null ? "Other" : immersion),
    0, 0);

  String correction = handler.getCorrection();
  if (correction == null || correction.isEmpty()) {
    correction = "Other";
  }
  store.setObjectiveCorrection(
    MetadataTools.getCorrection(correction), 0, 0);

  String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
  store.setObjectiveID(objectiveID, 0, 0);

  if (refractiveIndex == null) {
    refractiveIndex = handler.getRefractiveIndex();
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setObjectiveSettingsID(objectiveID, series);
    if (refractiveIndex != null) {
      store.setObjectiveSettingsRefractiveIndex(
        refractiveIndex, series);
    }
  }
}