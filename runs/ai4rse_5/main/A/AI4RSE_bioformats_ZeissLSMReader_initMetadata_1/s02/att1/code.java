protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata ms = core.get(series);

  initializeInput(series);
  initializeCoreMetadata(ifd, ifds, ms);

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
    MetadataLevel metadataLevel =
      getMetadataOptions().getMetadataLevel();
    boolean detailedMetadata = metadataLevel != MetadataLevel.MINIMUM;

    readDimensionsAndDataType(ras, ms);

    if (detailedMetadata) {
      readSpatialMetadata(ras);
    }
    else {
      ras.seek(88);
    }

    readScanType(ras, ms);
    normalizeCoreDimensions(ms, ifds.size());

    LsmOffsets offsets = readExtendedHeader(
      ras, series, store, detailedMetadata, metadataLevel);

    configureSplitPlanes(ms);
    readModuloDimensions(ras, ms);
    initializeChannelIds(store, series);

    if (detailedMetadata) {
      readReferencedMetadata(ras, offsets, series, store);
    }

    imageNames.add(imageName);

    if (detailedMetadata) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    ras.close();
  }
}

private void initializeInput(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(
  IFD ifd, IFDList ifds, CoreMetadata ms) throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  ms.sizeX = (int) ifd.getImageWidth();
  ms.sizeY = (int) ifd.getImageLength();
  ms.rgb = samples > 1 || photo == PhotoInterp.RGB;
  ms.interleaved = false;
  ms.sizeC = ms.rgb ? samples : 1;
  ms.pixelType = ifd.getPixelType();

  // A missing SampleFormat tag frequently causes 32-bit floating-point
  // LSM data to be reported as unsigned integer data.
  if (ms.pixelType == FormatTools.UINT32) {
    ms.pixelType = FormatTools.FLOAT;
  }

  ms.imageCount = ifds.size();
  ms.sizeZ = getImageCount();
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

  int dataType = ras.readInt();
  String description;
  switch (dataType) {
    case 0:
      description = "varying data types";
      break;
    case 2:
      description = "12 bit unsigned integer";
      break;
    case 5:
      description = "32 bit float";
      break;
    default:
      description = "8 bit unsigned integer";
  }
  addSeriesMeta("DataType", description);
}

private void readSpatialMetadata(RandomAccessInputStream ras)
  throws IOException
{
  ras.seek(0);
  addSeriesMeta("MagicNumber ", ras.readInt());
  addSeriesMeta("StructureSize", ras.readInt());
  addSeriesMeta("DimensionX", ras.readInt());
  addSeriesMeta("DimensionY", ras.readInt());

  ras.seek(32);
  addSeriesMeta("ThumbnailX", ras.readInt());
  addSeriesMeta("ThumbnailY", ras.readInt());

  pixelSizeX = readMicrons(ras);
  pixelSizeY = readMicrons(ras);
  pixelSizeZ = readMicrons(ras);

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = readMicrons(ras);
  originY = readMicrons(ras);
  originZ = readMicrons(ras);

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double readMicrons(RandomAccessInputStream stream)
  throws IOException
{
  return stream.readDouble() * 1000000;
}

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
{
  int scanType = ras.readShort();
  String description;

  switch (scanType) {
    case 1:
      description = "z scan (x-z plane)";
      ms.dimensionOrder = "XYZCT";
      break;
    case 2:
      description = "line scan";
      ms.dimensionOrder = "XYZCT";
      break;
    case 3:
      description = "time series x-y";
      ms.dimensionOrder = "XYTCZ";
      break;
    case 4:
      description = "time series x-z";
      ms.dimensionOrder = "XYZTC";
      break;
    case 5:
      description = "time series 'Mean of ROIs'";
      ms.dimensionOrder = "XYTCZ";
      break;
    case 6:
      description = "time series x-y-z";
      ms.dimensionOrder = "XYZTC";
      break;
    case 7:
      description = "spline scan";
      ms.dimensionOrder = "XYCTZ";
      break;
    case 8:
      description = "spline scan x-z";
      ms.dimensionOrder = "XYCZT";
      break;
    case 9:
      description = "time series spline plane x-z";
      ms.dimensionOrder = "XYTCZ";
      break;
    case 10:
      description = "point mode";
      ms.dimensionOrder = "XYZCT";
      break;
    case 0:
    default:
      description = "x-y-z scan";
      ms.dimensionOrder = "XYZCT";
  }

  addSeriesMeta("ScanType", description);
}

private void normalizeCoreDimensions(CoreMetadata ms, int ifdCount) {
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
  ms.imageCount = getSizeZ() * getSizeT() *
    (effectiveSizeC == 0 ? 1 : effectiveSizeC);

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

  int diff = ms.imageCount - ifdCount;
  ms.imageCount = ifdCount;

  if (diff % getSizeZ() == 0) {
    ms.sizeT -= diff / getSizeZ();
  }
  else if (diff % getSizeT() == 0) {
    ms.sizeZ -= diff / getSizeT();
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

private LsmOffsets readExtendedHeader(
  RandomAccessInputStream ras, int series, MetadataStore store,
  boolean detailedMetadata, MetadataLevel metadataLevel) throws IOException
{
  LsmOffsets offsets = new LsmOffsets();

  if (!detailedMetadata) {
    ras.skipBytes(182);
    return offsets;
  }

  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1 ?
      "acquired with spectral scan" : "no spectral scan");

  addSeriesMeta("DataType2", getSecondaryDataType(ras.readInt()));

  long[] overlayOffsets = new long[9];
  String[] overlayKeys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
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

  if (metadataLevel != MetadataLevel.NO_OVERLAYS) {
    for (int i = 0; i < overlayOffsets.length; i++) {
      parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
    }
  }

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);

  return offsets;
}

private String getSecondaryDataType(int type) {
  switch (type) {
    case 1:
      return "calculated data";
    case 2:
      return "animation";
    default:
      return "original scan data";
  }
}

private void configureSplitPlanes(CoreMetadata ms) {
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

private void initializeChannelIds(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    store.setChannelID(
      MetadataTools.createLSID("Channel", series, channel),
      series, channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras, LsmOffsets offsets, int series,
  MetadataStore store) throws IOException
{
  ras.skipBytes(52);
  offsets.tilePosition = ras.readInt();

  ras.skipBytes(36);
  offsets.position = ras.readInt();

  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);

  resetCoordinatesIfSingleFile();
  readPositions(offsets.position);
  readTilePositions(offsets.tilePosition);
  readApplicationTags(offsets.applicationTag);
  readChannelColorsAndNames(offsets.channelColors, series);
  readTimeStamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void resetCoordinatesIfSingleFile() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositions(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int positionCount = in.readInt();

  for (int i = 0; i < positionCount; i++) {
    double x = originX + readMicrons(in);
    double y = originY + readMicrons(in);
    double z = originZ + readMicrons(in);

    xCoordinates.add(x);
    yCoordinates.add(y);
    zCoordinates.add(z);
    addPositionMetadata(x, y, z);
  }
}

private void readTilePositions(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int tileCount = in.readInt();

  for (int i = 0; i < tileCount; i++) {
    double x = mergeCoordinate(xCoordinates, i, originX + readMicrons(in));
    double y = mergeCoordinate(yCoordinates, i, originY + readMicrons(in));
    double z = mergeCoordinate(zCoordinates, i, originZ + readMicrons(in));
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

private void readApplicationTags(long offset) throws IOException {
  if (offset != 0) {
    in.seek(offset);
    parseApplicationTags();
  }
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

  if (colorsOffset > 0) {
    readChannelColors(offset + colorsOffset);
  }
  if (namesOffset > 0) {
    readChannelNames(offset + namesOffset, series);
  }
}

private void readChannelColors(long offset) throws IOException {
  in.seek(offset);

  int series = getSeries();
  lut[series] = new byte[getSizeC() * 3][256];
  core.get(series).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (channel >= channelColor.length) {
      continue;
    }

    int encodedColor = in.readInt();
    int red = encodedColor & 0xff;
    int green = encodedColor >> 8 & 0xff;
    int blue = encodedColor >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      Color replacement = getBlackChannelReplacement(channel);
      red = replacement.getRed();
      green = replacement.getGreen();
      blue = replacement.getBlue();
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(lut[series], channel, red, green, blue);
  }
}

private Color getBlackChannelReplacement(int channel) {
  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    return channelColor[channel - 1];
  }
  return new Color(255, 255, 255, 255);
}

private void populateChannelLut(
  byte[][] seriesLut, int channel, int red, int green, int blue)
{
  for (int value = 0; value < 256; value++) {
    seriesLut[channel * 3][value] =
      (byte) ((red / 255.0) * value);
    seriesLut[channel * 3 + 1][value] =
      (byte) ((green / 255.0) * value);
    seriesLut[channel * 3 + 2][value] =
      (byte) ((blue / 255.0) * value);
  }
}

private void readChannelNames(long offset, int series) throws IOException {
  in.seek(offset);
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

private void readTimeStamps(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int stampCount = in.readInt();

  for (int i = 0; i < stampCount; i++) {
    double stamp = in.readDouble();
    addSeriesMetaList("TimeStamp", stamp);
    timestamps.add(stamp);
  }
}

private void readEvents(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int eventCount = readValidatedEventCount();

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
  int alternateCount = in.readInt();
  in.order(!in.isLittleEndian());

  eventCount = eventCount < 0 ?
    alternateCount : (int) Math.min(eventCount, alternateCount);

  return eventCount > 65535 ? 0 : eventCount;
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

  in.seek(descriptionStart + size - 16);
  return in.getFilePointer() >= 0;
}

private void readScanInformation(
  long offset, MetadataStore store, int series) throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  resetMetadataBlockCounters();

  List<SubBlock> blocks = readMetadataBlocks();
  List<SubBlock> nonAcquiredBlocks = filterAcquiredBlocks(blocks);

  validateMetadataBlockSequence(blocks, nonAcquiredBlocks);

  for (SubBlock block : blocks) {
    if (block.acquire) {
      populateMetadataStore(block, store, series);
    }
  }
  for (SubBlock block : nonAcquiredBlocks) {
    populateMetadataStore(block, store, series);
  }
}

private void resetMetadataBlockCounters() {
  nextLaser = 0;
  nextDetector = 0;
  nextFilter = 0;
  nextDichroicChannel = 0;
  nextDichroic = 0;
  nextDetectChannel = 0;
  nextIllumChannel = 0;
}

private List<SubBlock> readMetadataBlocks() throws IOException {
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

private SubBlock createSubBlock(int entry) {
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

private List<SubBlock> filterAcquiredBlocks(List<SubBlock> blocks) {
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();
  List<SubBlock> snapshot = new ArrayList<SubBlock>(blocks);

  for (SubBlock block : snapshot) {
    block.addToHashtable();
    if (!block.acquire) {
      nonAcquired.add(block);
      blocks.remove(block);
    }
  }

  return nonAcquired;
}

private void validateMetadataBlockSequence(
  List<SubBlock> blocks, List<SubBlock> nonAcquired)
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);

    if (block instanceof IlluminationChannel && i < blocks.size() - 1) {
      SubBlock next = blocks.get(i + 1);
      if (!(next instanceof DataChannel) &&
        !(next instanceof IlluminationChannel))
      {
        ((IlluminationChannel) block).wavelength = null;
      }
    }
    else if (block instanceof DetectionChannel && i > 0) {
      SubBlock previous = blocks.get(i - 1);
      if (!(previous instanceof Track) &&
        !(previous instanceof DetectionChannel))
      {
        block.acquire = false;
        nonAcquired.add(block);
      }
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

private void populateChannelMetadata(
  MetadataStore store, int series)
{
  for (int channel = 0; channel < getSizeC(); channel++) {
    store.setChannelColor(channelColor[channel], series, channel);

    if (channelNames[series] != null) {
      store.setChannelName(
        channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(
  MetadataStore store, int series)
{
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp = getFirstTimestamp(stampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTime(store, series, plane, zct[2],
      stampIndex, firstStamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampStartIndex(int series) {
  int stampIndex = 0;
  for (int i = 0; i < series; i++) {
    stampIndex += core.get(i).sizeT;
  }
  return stampIndex;
}

private double getFirstTimestamp(int stampIndex) {
  if (stampIndex < timestamps.size()) {
    return timestamps.get(stampIndex);
  }
  return 0;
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

  double timestamp = timestamps.get(stampIndex + time);
  store.setPlaneDeltaT(
    new Time(timestamp - firstStamp, UNITS.SECOND),
    series, plane);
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
  MetadataStore store, Double value, int series, int plane)
{
  store.setPlanePositionX(
    value == null ? null :
      new Length(value, UNITS.REFERENCEFRAME),
    series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double value, int series, int plane)
{
  store.setPlanePositionY(
    value == null ? null :
      new Length(value, UNITS.REFERENCEFRAME),
    series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double value, int series, int plane)
{
  store.setPlanePositionZ(
    value == null ? null :
      new Length(value, UNITS.REFERENCEFRAME),
    series, plane);
}

private static final class LsmOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
  private long tilePosition;
  private long position;
}