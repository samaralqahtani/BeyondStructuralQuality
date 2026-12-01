protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata ms = core.get(series);

  reopenSeriesStream(series);
  initializeCoreMetadata(ms, ifd, ifds);

  LOGGER.info("Reading LSM metadata for series #{}", series);

  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);
  linkImageAndInstrument(store, series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    readDimensionsAndDataType(ras, ms);

    boolean minimumMetadata =
      getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM;

    readSpatialMetadata(ras, minimumMetadata);
    readScanType(ras, ms);
    normalizeDimensions(ms, ifds.size());

    MetadataOffsets offsets =
      readMetadataOffsets(ras, series, store, minimumMetadata);

    configureMultiChannelMetadata(ms);
    readModuloDimensions(ras, ms);
    initializeChannelIDs(store, series);

    if (!minimumMetadata) {
      readReferencedMetadata(ras, offsets, series, store);
    }

    imageNames.add(imageName);

    if (!minimumMetadata) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    ras.close();
  }
}

private void reopenSeriesStream(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(
  CoreMetadata ms, IFD ifd, IFDList ifds) throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  ms.sizeX = (int) ifd.getImageWidth();
  ms.sizeY = (int) ifd.getImageLength();
  ms.rgb = samples > 1 || photo == PhotoInterp.RGB;
  ms.interleaved = false;
  ms.sizeC = ms.rgb ? samples : 1;
  ms.pixelType = ifd.getPixelType();

  // A UINT32 value generally indicates a missing SampleFormat tag in LSM.
  if (ms.pixelType == FormatTools.UINT32) {
    ms.pixelType = FormatTools.FLOAT;
  }

  ms.imageCount = ifds.size();
  ms.sizeZ = ms.imageCount;
  ms.sizeT = 1;
}

private String createImageName(int series) {
  String imageName = getLSMFileFromSeries(series);

  int extension = imageName.lastIndexOf('.');
  if (extension >= 0) {
    imageName = imageName.substring(0, extension);
  }

  int separator = imageName.lastIndexOf(File.separator);
  if (separator >= 0) {
    imageName = imageName.substring(separator + 1);
  }

  if (lsmFilenames.length != getSeriesCount()) {
    imageName += " #" + (getPosition(series) + 1);
  }

  return imageName;
}

private void linkImageAndInstrument(MetadataStore store, int series) {
  int instrument = getEffectiveSeries(series);
  String instrumentID =
    MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readDimensionsAndDataType(
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
{
  ras.seek(16);
  ms.sizeZ = ras.readInt();
  ras.skipBytes(4);
  ms.sizeT = ras.readInt();

  addSeriesMeta("DataType", getDataTypeDescription(ras.readInt()));
}

private String getDataTypeDescription(int dataType) {
  switch (dataType) {
    case 0:
      return "varying data types";
    case 2:
      return "12 bit unsigned integer";
    case 5:
      return "32 bit float";
    default:
      return "8 bit unsigned integer";
  }
}

private void readSpatialMetadata(
  RandomAccessInputStream ras, boolean minimumMetadata) throws IOException
{
  if (minimumMetadata) {
    ras.seek(88);
    return;
  }

  ras.seek(0);
  addSeriesMeta("MagicNumber ", ras.readInt());
  addSeriesMeta("StructureSize", ras.readInt());
  addSeriesMeta("DimensionX", ras.readInt());
  addSeriesMeta("DimensionY", ras.readInt());

  ras.seek(32);
  addSeriesMeta("ThumbnailX", ras.readInt());
  addSeriesMeta("ThumbnailY", ras.readInt());

  pixelSizeX = metersToMicrons(ras.readDouble());
  pixelSizeY = metersToMicrons(ras.readDouble());
  pixelSizeZ = metersToMicrons(ras.readDouble());

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = metersToMicrons(ras.readDouble());
  originY = metersToMicrons(ras.readDouble());
  originZ = metersToMicrons(ras.readDouble());

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double metersToMicrons(double value) {
  return value * 1000000;
}

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
{
  String[] descriptions = {
    "x-y-z scan",
    "z scan (x-z plane)",
    "line scan",
    "time series x-y",
    "time series x-z",
    "time series 'Mean of ROIs'",
    "time series x-y-z",
    "spline scan",
    "spline scan x-z",
    "time series spline plane x-z",
    "point mode"
  };
  String[] dimensionOrders = {
    "XYZCT",
    "XYZCT",
    "XYZCT",
    "XYTCZ",
    "XYZTC",
    "XYTCZ",
    "XYZTC",
    "XYCTZ",
    "XYCZT",
    "XYTCZ",
    "XYZCT"
  };

  int scanType = ras.readShort();
  int index = scanType >= 0 && scanType < descriptions.length ? scanType : 0;

  addSeriesMeta("ScanType", descriptions[index]);
  ms.dimensionOrder = dimensionOrders[index];
}

private void normalizeDimensions(CoreMetadata ms, int ifdCount) {
  ms.indexed = lut != null && lut[getSeries()] != null;
  if (ms.indexed) {
    ms.rgb = false;
  }

  if (ms.sizeC == 0) {
    ms.sizeC = 1;
  }

  if (ms.rgb) {
    ms.dimensionOrder =
      ms.dimensionOrder.replace("C", "").replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  ms.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    ms.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(ms, ifdCount);

  if (ms.sizeZ == 0) {
    ms.sizeZ = ms.imageCount;
  }
  if (ms.sizeT == 0) {
    ms.sizeT = ms.imageCount / ms.sizeZ;
  }

  channelColor = new Color[getSizeC()];
}

private void reconcileImageCount(CoreMetadata ms, int ifdCount) {
  if (ms.imageCount == ifdCount) {
    return;
  }

  int difference = ms.imageCount - ifdCount;
  ms.imageCount = ifdCount;

  if (difference % getSizeZ() == 0) {
    ms.sizeT -= difference / getSizeZ();
  }
  else if (difference % getSizeT() == 0) {
    ms.sizeZ -= difference / getSizeT();
  }
  else if (getSizeZ() > 1) {
    ms.sizeZ = ifdCount;
    ms.sizeT = 1;
  }
  else if (getSizeT() > 1) {
    ms.sizeT = ifdCount;
    ms.sizeZ = 1;
  }
}

private MetadataOffsets readMetadataOffsets(
  RandomAccessInputStream ras, int series, MetadataStore store,
  boolean minimumMetadata) throws FormatException, IOException
{
  MetadataOffsets offsets = new MetadataOffsets();

  if (minimumMetadata) {
    ras.skipBytes(182);
    return offsets;
  }

  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1 ?
      "acquired with spectral scan" : "no spectral scan");

  addSeriesMeta("DataType2", getSecondaryDataTypeDescription(ras.readInt()));

  long[] overlayOffsets = new long[9];
  String[] overlayKeys = {
    "VectorOverlay",
    "InputLut",
    "OutputLut",
    "ROI",
    "BleachROI",
    "MeanOfRoisOverlay",
    "TopoIsolineOverlay",
    "TopoProfileOverlay",
    "LinescanOverlay"
  };

  overlayOffsets[0] = ras.readInt();
  overlayOffsets[1] = ras.readInt();
  overlayOffsets[2] = ras.readInt();

  offsets.channelColors = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformation = ras.readInt();
  offsets.applicationTag = ras.readInt();
  offsets.timeStamp = ras.readInt();
  offsets.eventList = ras.readInt();

  overlayOffsets[3] = ras.readInt();
  overlayOffsets[4] = ras.readInt();
  ras.skipBytes(4);

  addSeriesMeta("DisplayAspectX", ras.readDouble());
  addSeriesMeta("DisplayAspectY", ras.readDouble());
  addSeriesMeta("DisplayAspectZ", ras.readDouble());
  addSeriesMeta("DisplayAspectTime", ras.readDouble());

  overlayOffsets[5] = ras.readInt();
  overlayOffsets[6] = ras.readInt();
  overlayOffsets[7] = ras.readInt();
  overlayOffsets[8] = ras.readInt();

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
    for (int i = 0; i < overlayOffsets.length; i++) {
      parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
    }
  }

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);

  return offsets;
}

private String getSecondaryDataTypeDescription(int dataType) {
  switch (dataType) {
    case 1:
      return "calculated data";
    case 2:
      return "animation";
    default:
      return "original scan data";
  }
}

private void configureMultiChannelMetadata(CoreMetadata ms) {
  if (getSizeC() <= 1) {
    return;
  }

  if (!splitPlanes) {
    splitPlanes = isRGB();
  }

  ms.rgb = false;
  if (splitPlanes) {
    ms.imageCount *= getSizeC();
  }
}

private void readModuloDimensions(
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
{
  // The LSM 6.0 layout contains 16 integers before the tile offset.
  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  if (rotations > 1) {
    ms.moduloZ.step = ms.sizeZ;
    ms.moduloZ.end = ms.sizeZ * (rotations - 1);
    ms.moduloZ.type = FormatTools.ROTATION;
    ms.sizeZ *= rotations;
  }

  if (illuminations > 1) {
    ms.moduloC.step = ms.sizeC;
    ms.moduloC.end = ms.sizeC * (illuminations - 1);
    ms.moduloC.type = FormatTools.ILLUMINATION;
    ms.moduloC.parentType = FormatTools.CHANNEL;
    ms.sizeC *= illuminations;
  }

  if (phases > 1) {
    ms.moduloT.step = ms.sizeT;
    ms.moduloT.end = ms.sizeT * (phases - 1);
    ms.moduloT.type = FormatTools.PHASE;
    ms.sizeT *= phases;
  }
}

private void initializeChannelIDs(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    String channelID =
      MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(channelID, series, channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras, MetadataOffsets offsets, int series,
  MetadataStore store) throws FormatException, IOException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();

  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);

  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }

  readPositions(positionOffset);
  readTilePositions(tilePositionOffset);
  readApplicationTags(offsets.applicationTag);
  readChannelColorsAndNames(offsets.channelColors, series);
  readTimeStamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void readPositions(long positionOffset) throws IOException {
  if (positionOffset == 0) {
    return;
  }

  in.seek(positionOffset);
  int positionCount = in.readInt();

  for (int i = 0; i < positionCount; i++) {
    double x = originX + metersToMicrons(in.readDouble());
    double y = originY + metersToMicrons(in.readDouble());
    double z = originZ + metersToMicrons(in.readDouble());

    xCoordinates.add(x);
    yCoordinates.add(y);
    zCoordinates.add(z);
    addPositionMetadata(x, y, z);
  }
}

private void readTilePositions(long tilePositionOffset) throws IOException {
  if (tilePositionOffset == 0) {
    return;
  }

  in.seek(tilePositionOffset);
  int tileCount = in.readInt();

  for (int i = 0; i < tileCount; i++) {
    double x = originX + metersToMicrons(in.readDouble());
    double y = originY + metersToMicrons(in.readDouble());
    double z = originZ + metersToMicrons(in.readDouble());

    x = mergeCoordinate(xCoordinates, i, x);
    y = mergeCoordinate(yCoordinates, i, y);
    z = mergeCoordinate(zCoordinates, i, z);

    addPositionMetadata(x, y, z);
  }
}

private double mergeCoordinate(
  List<Double> coordinates, int index, double value)
{
  if (coordinates.size() > index) {
    value += coordinates.get(index);
    coordinates.set(index, value);
  }
  else if (coordinates.size() == index) {
    coordinates.add(value);
  }
  return value;
}

private void addPositionMetadata(double x, double y, double z) {
  addGlobalMetaList("X position for position", x);
  addGlobalMetaList("Y position for position", y);
  addGlobalMetaList("Z position for position", z);
}

private void readApplicationTags(long applicationTagOffset)
  throws IOException
{
  if (applicationTagOffset == 0) {
    return;
  }

  in.seek(applicationTagOffset);
  parseApplicationTags();
}

private void readChannelColorsAndNames(long offset, int series)
  throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset + 12);
  int colorsOffset = in.readInt();
  int namesOffset = in.readInt();

  readChannelColors(offset, colorsOffset);
  readChannelNames(offset, namesOffset, series);
}

private void readChannelColors(long baseOffset, int colorsOffset)
  throws IOException
{
  if (colorsOffset <= 0) {
    return;
  }

  in.seek(baseOffset + colorsOffset);
  lut[getSeries()] = new byte[getSizeC() * 3][256];
  core.get(getSeries()).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (channel >= channelColor.length) {
      continue;
    }

    int packedColor = in.readInt();
    int red = packedColor & 0xff;
    int green = packedColor >> 8 & 0xff;
    int blue = packedColor >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      Color replacement = getReplacementChannelColor(channel);
      red = replacement.getRed();
      green = replacement.getGreen();
      blue = replacement.getBlue();
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(channel, red, green, blue);
  }
}

private Color getReplacementChannelColor(int channel) {
  if (channel > 0 && isSIM) {
    return channelColor[channel - 1];
  }
  return new Color(255, 255, 255, 255);
}

private void populateChannelLut(
  int channel, int red, int green, int blue)
{
  byte[][] seriesLut = lut[getSeries()];
  int lutIndex = channel * 3;

  for (int value = 0; value < 256; value++) {
    seriesLut[lutIndex][value] =
      (byte) ((red / 255.0) * value);
    seriesLut[lutIndex + 1][value] =
      (byte) ((green / 255.0) * value);
    seriesLut[lutIndex + 2][value] =
      (byte) ((blue / 255.0) * value);
  }
}

private void readChannelNames(
  long baseOffset, int namesOffset, int series) throws IOException
{
  if (namesOffset <= 0) {
    return;
  }

  in.seek(baseOffset + namesOffset);
  channelNames[series] = new String[getSizeC()];

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (in.getFilePointer() >= in.length() - 1) {
      break;
    }

    int length = in.readInt();
    String name = trimTrailingNulls(in.readString(length));

    if (name.length() <= 128) {
      addSeriesMetaList("ChannelName", name);
    }
    channelNames[series][channel] = name;
  }
}

private String trimTrailingNulls(String value) {
  int end = value.length();
  while (end > 0 && value.codePointAt(end - 1) == 0) {
    end--;
  }
  return end == value.length() ? value : value.substring(0, end);
}

private void readTimeStamps(long timeStampOffset) throws IOException {
  if (timeStampOffset == 0) {
    return;
  }

  in.seek(timeStampOffset + 4);
  int stampCount = in.readInt();

  for (int i = 0; i < stampCount; i++) {
    double stamp = in.readDouble();
    addSeriesMetaList("TimeStamp", stamp);
    timestamps.add(stamp);
  }
}

private void readEvents(long eventListOffset) throws IOException {
  if (eventListOffset == 0) {
    return;
  }

  in.seek(eventListOffset + 4);
  int eventCount = readValidatedEventCount();
  if (eventCount > 65535) {
    return;
  }

  for (int i = 0; i < eventCount; i++) {
    if (in.getFilePointer() + 16 > in.length()) {
      break;
    }
    if (!readEvent()) {
      break;
    }
  }
}

private int readValidatedEventCount() throws IOException {
  int eventCount = in.readInt();

  in.seek(in.getFilePointer() - 4);
  in.order(!in.isLittleEndian());
  int swappedEventCount = in.readInt();
  in.order(!in.isLittleEndian());

  return eventCount < 0 ?
    swappedEventCount : (int) Math.min(eventCount, swappedEventCount);
}

private boolean readEvent() throws IOException {
  int size = in.readInt();
  double eventTime = in.readDouble();
  int eventType = in.readInt();

  addSeriesMetaList("Event Time", eventTime);
  addSeriesMetaList("Event Type", eventType);

  long descriptionStart = in.getFilePointer();
  int descriptionLength = Math.max(0, Math.min(size - 16, 65536));
  addSeriesMetaList(
    "Event Description", in.readString(descriptionLength));

  long nextEvent = descriptionStart + size - 16;
  if (nextEvent < 0) {
    return false;
  }

  in.seek(nextEvent);
  return true;
}

private void readScanInformation(
  long scanInformationOffset, MetadataStore store, int series)
  throws FormatException, IOException
{
  if (scanInformationOffset == 0) {
    return;
  }

  in.seek(scanInformationOffset);
  resetMetadataIndexes();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = removeNonAcquiredBlocks(blocks);

  validateSubBlockRelationships(blocks, nonAcquiredBlocks);
  populateSubBlocks(blocks, store, series);
  populateSubBlocks(nonAcquiredBlocks, store, series);
}

private void resetMetadataIndexes() {
  nextLaser = 0;
  nextDetector = 0;
  nextFilter = 0;
  nextDichroicChannel = 0;
  nextDichroic = 0;
  nextDetectChannel = 0;
  nextIllumChannel = 0;
}

private List<SubBlock> readSubBlocks() throws IOException {
  List<SubBlock> blocks = new ArrayList<SubBlock>();

  while (in.getFilePointer() >= 0 &&
    in.getFilePointer() < in.length() - 12)
  {
    int entry = in.readInt();
    int blockType = in.readInt();
    int dataSize = in.readInt();

    if (blockType == TYPE_SUBBLOCK) {
      SubBlock block = createSubBlock(entry);
      if (block != null) {
        blocks.add(block);
      }
    }
    else if (dataSize > 0 &&
      dataSize + in.getFilePointer() <= in.length())
    {
      in.skipBytes(dataSize);
    }
    else {
      break;
    }
  }

  return blocks;
}

private SubBlock createSubBlock(int entry) throws IOException {
  switch (entry) {
    case SUBBLOCK_RECORDING:
      return new Recording();
    case SUBBLOCK_LASER:
      return new Laser();
    case SUBBLOCK_TRACK:
      return new Track();
    case SUBBLOCK_DETECTION_CHANNEL:
      return new DetectionChannel();
    case SUBBLOCK_ILLUMINATION_CHANNEL:
      return new IlluminationChannel();
    case SUBBLOCK_BEAM_SPLITTER:
      return new BeamSplitter();
    case SUBBLOCK_DATA_CHANNEL:
      return new DataChannel();
    case SUBBLOCK_TIMER:
      return new Timer();
    case SUBBLOCK_MARKER:
      return new Marker();
    default:
      return null;
  }
}

private List<SubBlock> removeNonAcquiredBlocks(List<SubBlock> blocks) {
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();

  for (SubBlock block : blocks.toArray(new SubBlock[0])) {
    block.addToHashtable();
    if (!block.acquire) {
      nonAcquired.add(block);
      blocks.remove(block);
    }
  }

  return nonAcquired;
}

private void validateSubBlockRelationships(
  List<SubBlock> blocks, List<SubBlock> nonAcquired)
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);

    if (block instanceof IlluminationChannel) {
      validateIlluminationChannel(blocks, i);
    }
    else if (block instanceof DetectionChannel &&
      !isValidDetectionChannel(blocks, i))
    {
      block.acquire = false;
      nonAcquired.add(block);
    }
  }
}

private void validateIlluminationChannel(
  List<SubBlock> blocks, int index)
{
  if (index >= blocks.size() - 1) {
    return;
  }

  SubBlock next = blocks.get(index + 1);
  if (!(next instanceof DataChannel) &&
    !(next instanceof IlluminationChannel))
  {
    ((IlluminationChannel) blocks.get(index)).wavelength = null;
  }
}

private boolean isValidDetectionChannel(
  List<SubBlock> blocks, int index)
{
  if (index == 0) {
    return true;
  }

  SubBlock previous = blocks.get(index - 1);
  return previous instanceof Track ||
    previous instanceof DetectionChannel;
}

private void populateSubBlocks(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire || blocks != null) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateFinalMetadata(MetadataStore store, int series) {
  populateExperimenter(store);
  populatePhysicalPixelSizes(store, series);
  populateChannelMetadata(store, series);
  populatePlaneMetadata(store, series);
}

private void populateExperimenter(MetadataStore store) {
  if (userName == null) {
    return;
  }

  String experimenterID =
    MetadataTools.createLSID("Experimenter", 0);
  store.setExperimenterID(experimenterID, 0);
  store.setExperimenterUserName(userName, 0);
}

private void populatePhysicalPixelSizes(
  MetadataStore store, int series)
{
  Length x = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length y = FormatTools.getPhysicalSizeY(pixelSizeY);
  Length z = FormatTools.getPhysicalSizeZ(pixelSizeZ);

  if (x != null) {
    store.setPixelsPhysicalSizeX(x, series);
  }
  if (y != null) {
    store.setPixelsPhysicalSizeY(y, series);
  }
  if (z != null) {
    store.setPixelsPhysicalSizeZ(z, series);
  }
}

private void populateChannelMetadata(MetadataStore store, int series) {
  for (int channel = 0; channel < getSizeC(); channel++) {
    store.setChannelColor(channelColor[channel], series, channel);

    if (channelNames[series] != null) {
      store.setChannelName(
        channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(MetadataStore store, int series) {
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp =
    stampIndex < timestamps.size() ?
      timestamps.get(stampIndex).doubleValue() : 0;

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTime(store, series, plane, zct[2], stampIndex, firstStamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampStartIndex(int series) {
  int index = 0;
  for (int i = 0; i < series; i++) {
    index += core.get(i).sizeT;
  }
  return index;
}

private void populatePlaneTime(
  MetadataStore store, int series, int plane, int time,
  int stampIndex, double firstStamp)
{
  if (getSizeT() <= 1 ||
    time >= timestamps.size() - stampIndex)
  {
    return;
  }

  double stamp = timestamps.get(stampIndex + time).doubleValue();
  store.setPlaneDeltaT(
    new Time(stamp - firstStamp, UNITS.SECOND), series, plane);
}

private void populatePlanePosition(
  MetadataStore store, int series, int plane)
{
  if (xCoordinates.size() <= series) {
    return;
  }

  setPlanePositionX(store, xCoordinates.get(series), series, plane);
  setPlanePositionY(store, yCoordinates.get(series), series, plane);
  setPlanePositionZ(store, zCoordinates.get(series), series, plane);
}

private void setPlanePositionX(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null ?
    null : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(value, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null ?
    null : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(value, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null ?
    null : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(value, series, plane);
}

private static final class MetadataOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}