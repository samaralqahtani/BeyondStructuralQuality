protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata metadata = core.get(series);

  openSeriesStream(series);
  initializeCoreMetadata(metadata, ifd, ifds);

  LOGGER.info("Reading LSM metadata for series #{}", series);

  MetadataStore store = makeFilterMetadata();
  initializeImageAndInstrument(store, series);

  String imageName = createImageName(series);
  RandomAccessInputStream czTag = getCZTag(ifd);
  if (czTag == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    initializeFromCZTag(czTag, metadata, ifds, series, store);
    imageNames.add(imageName);

    if (isFullMetadata()) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    czTag.close();
  }
}

private void openSeriesStream(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(
  CoreMetadata metadata, IFD ifd, IFDList ifds) throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  metadata.sizeX = (int) ifd.getImageWidth();
  metadata.sizeY = (int) ifd.getImageLength();
  metadata.rgb = samples > 1 || photo == PhotoInterp.RGB;
  metadata.interleaved = false;
  metadata.sizeC = metadata.rgb ? samples : 1;
  metadata.pixelType = normalizePixelType(ifd.getPixelType());
  metadata.imageCount = ifds.size();
  metadata.sizeZ = metadata.imageCount;
  metadata.sizeT = 1;
}

private int normalizePixelType(int pixelType) {
  return pixelType == FormatTools.UINT32 ? FormatTools.FLOAT : pixelType;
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

private void initializeImageAndInstrument(MetadataStore store, int series) {
  int instrument = getEffectiveSeries(series);
  String instrumentID = MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void initializeFromCZTag(
  RandomAccessInputStream czTag, CoreMetadata metadata, IFDList ifds,
  int series, MetadataStore store) throws IOException, FormatException
{
  readDimensionsAndDataType(czTag, metadata);

  if (isFullMetadata()) {
    readSpatialMetadata(czTag);
  }
  else {
    czTag.seek(88);
  }

  readScanType(czTag, metadata);
  normalizeDimensions(metadata, ifds);
  channelColor = new Color[getSizeC()];

  CZOffsets offsets = isFullMetadata()
    ? readCZOffsets(czTag, series, store)
    : skipCZOffsets(czTag);

  configureSplitPlanes(metadata);
  readModuloDimensions(czTag, metadata);
  initializeChannelIDs(store, series);

  if (isFullMetadata()) {
    readReferencedMetadata(czTag, offsets, series, store);
  }
}

private void readDimensionsAndDataType(
  RandomAccessInputStream czTag, CoreMetadata metadata) throws IOException
{
  czTag.seek(16);
  metadata.sizeZ = czTag.readInt();
  czTag.skipBytes(4);
  metadata.sizeT = czTag.readInt();
  addSeriesMeta("DataType", getDataTypeDescription(czTag.readInt()));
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

private void readSpatialMetadata(RandomAccessInputStream czTag)
  throws IOException
{
  czTag.seek(0);
  addSeriesMeta("MagicNumber ", czTag.readInt());
  addSeriesMeta("StructureSize", czTag.readInt());
  addSeriesMeta("DimensionX", czTag.readInt());
  addSeriesMeta("DimensionY", czTag.readInt());

  czTag.seek(32);
  addSeriesMeta("ThumbnailX", czTag.readInt());
  addSeriesMeta("ThumbnailY", czTag.readInt());

  pixelSizeX = readMicrons(czTag);
  pixelSizeY = readMicrons(czTag);
  pixelSizeZ = readMicrons(czTag);

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = readMicrons(czTag);
  originY = readMicrons(czTag);
  originZ = readMicrons(czTag);

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double readMicrons(RandomAccessInputStream stream) throws IOException {
  return stream.readDouble() * 1000000;
}

private void readScanType(
  RandomAccessInputStream czTag, CoreMetadata metadata) throws IOException
{
  int scanType = czTag.readShort();
  metadata.dimensionOrder = getDimensionOrder(scanType);
  addSeriesMeta("ScanType", getScanTypeDescription(scanType));
}

private String getScanTypeDescription(int scanType) {
  switch (scanType) {
    case 1:
      return "z scan (x-z plane)";
    case 2:
      return "line scan";
    case 3:
      return "time series x-y";
    case 4:
      return "time series x-z";
    case 5:
      return "time series 'Mean of ROIs'";
    case 6:
      return "time series x-y-z";
    case 7:
      return "spline scan";
    case 8:
      return "spline scan x-z";
    case 9:
      return "time series spline plane x-z";
    case 10:
      return "point mode";
    default:
      return "x-y-z scan";
  }
}

private String getDimensionOrder(int scanType) {
  switch (scanType) {
    case 3:
    case 5:
    case 9:
      return "XYTCZ";
    case 4:
    case 6:
      return "XYZTC";
    case 7:
      return "XYCTZ";
    case 8:
      return "XYCZT";
    default:
      return "XYZCT";
  }
}

private void normalizeDimensions(CoreMetadata metadata, IFDList ifds) {
  metadata.indexed = lut != null && lut[getSeries()] != null;
  if (metadata.indexed) {
    metadata.rgb = false;
  }

  if (metadata.sizeC == 0) {
    metadata.sizeC = 1;
  }

  if (metadata.rgb) {
    metadata.dimensionOrder =
      metadata.dimensionOrder.replace("C", "").replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  metadata.imageCount = metadata.sizeZ * metadata.sizeT;
  if (effectiveSizeC > 0) {
    metadata.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(metadata, ifds.size());

  if (metadata.sizeZ == 0) {
    metadata.sizeZ = metadata.imageCount;
  }
  if (metadata.sizeT == 0) {
    metadata.sizeT = metadata.imageCount / metadata.sizeZ;
  }
}

private void reconcileImageCount(CoreMetadata metadata, int ifdCount) {
  if (metadata.imageCount == ifdCount) {
    return;
  }

  int difference = metadata.imageCount - ifdCount;
  metadata.imageCount = ifdCount;

  if (difference % metadata.sizeZ == 0) {
    metadata.sizeT -= difference / metadata.sizeZ;
  }
  else if (difference % metadata.sizeT == 0) {
    metadata.sizeZ -= difference / metadata.sizeT;
  }
  else if (metadata.sizeZ > 1) {
    metadata.sizeZ = ifdCount;
    metadata.sizeT = 1;
  }
  else if (metadata.sizeT > 1) {
    metadata.sizeT = ifdCount;
    metadata.sizeZ = 1;
  }
}

private CZOffsets readCZOffsets(
  RandomAccessInputStream czTag, int series, MetadataStore store)
  throws IOException
{
  CZOffsets offsets = new CZOffsets();

  addSeriesMeta(
    "SpectralScan",
    czTag.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSeriesMeta("DataType2", getSecondaryDataTypeDescription(czTag.readInt()));

  long[] overlayOffsets = new long[9];
  overlayOffsets[0] = czTag.readInt();
  overlayOffsets[1] = czTag.readInt();
  overlayOffsets[2] = czTag.readInt();

  offsets.channelColors = czTag.readInt();

  addSeriesMeta("TimeInterval", czTag.readDouble());
  czTag.skipBytes(4);

  offsets.scanInformation = czTag.readInt();
  offsets.applicationTag = czTag.readInt();
  offsets.timeStamp = czTag.readInt();
  offsets.eventList = czTag.readInt();

  overlayOffsets[3] = czTag.readInt();
  overlayOffsets[4] = czTag.readInt();
  czTag.skipBytes(4);

  addSeriesMeta("DisplayAspectX", czTag.readDouble());
  addSeriesMeta("DisplayAspectY", czTag.readDouble());
  addSeriesMeta("DisplayAspectZ", czTag.readDouble());
  addSeriesMeta("DisplayAspectTime", czTag.readDouble());

  overlayOffsets[5] = czTag.readInt();
  overlayOffsets[6] = czTag.readInt();
  overlayOffsets[7] = czTag.readInt();
  overlayOffsets[8] = czTag.readInt();

  parseOverlayMetadata(overlayOffsets, series, store);

  addSeriesMeta("ToolbarFlags", czTag.readInt());
  offsets.channelWavelength = czTag.readInt();
  czTag.skipBytes(64);

  return offsets;
}

private String getSecondaryDataTypeDescription(int type) {
  switch (type) {
    case 1:
      return "calculated data";
    case 2:
      return "animation";
    default:
      return "original scan data";
  }
}

private void parseOverlayMetadata(
  long[] overlayOffsets, int series, MetadataStore store) throws IOException
{
  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
    return;
  }

  String[] overlayKeys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  for (int i = 0; i < overlayOffsets.length; i++) {
    parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
  }
}

private CZOffsets skipCZOffsets(RandomAccessInputStream czTag)
  throws IOException
{
  czTag.skipBytes(182);
  return new CZOffsets();
}

private void configureSplitPlanes(CoreMetadata metadata) {
  if (getSizeC() <= 1) {
    return;
  }

  if (!splitPlanes) {
    splitPlanes = isRGB();
  }

  metadata.rgb = false;
  if (splitPlanes) {
    metadata.imageCount *= getSizeC();
  }
}

private void readModuloDimensions(
  RandomAccessInputStream czTag, CoreMetadata metadata) throws IOException
{
  rotations = czTag.readInt();
  phases = czTag.readInt();
  illuminations = czTag.readInt();

  applyModuloZ(metadata);
  applyModuloC(metadata);
  applyModuloT(metadata);
}

private void applyModuloZ(CoreMetadata metadata) {
  if (rotations <= 1) {
    return;
  }

  metadata.moduloZ.step = metadata.sizeZ;
  metadata.moduloZ.end = metadata.sizeZ * (rotations - 1);
  metadata.moduloZ.type = FormatTools.ROTATION;
  metadata.sizeZ *= rotations;
}

private void applyModuloC(CoreMetadata metadata) {
  if (illuminations <= 1) {
    return;
  }

  metadata.moduloC.step = metadata.sizeC;
  metadata.moduloC.end = metadata.sizeC * (illuminations - 1);
  metadata.moduloC.type = FormatTools.ILLUMINATION;
  metadata.moduloC.parentType = FormatTools.CHANNEL;
  metadata.sizeC *= illuminations;
}

private void applyModuloT(CoreMetadata metadata) {
  if (phases <= 1) {
    return;
  }

  metadata.moduloT.step = metadata.sizeT;
  metadata.moduloT.end = metadata.sizeT * (phases - 1);
  metadata.moduloT.type = FormatTools.PHASE;
  metadata.sizeT *= phases;
}

private void initializeChannelIDs(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    String channelID = MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(channelID, series, channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream czTag, CZOffsets offsets, int series,
  MetadataStore store) throws IOException, FormatException
{
  czTag.skipBytes(52);
  int tilePositionOffset = czTag.readInt();

  czTag.skipBytes(36);
  int positionOffset = czTag.readInt();

  addDimensionMetadata();
  prepareCoordinateLists();
  readPositionMetadata(positionOffset, false);
  readPositionMetadata(tilePositionOffset, true);
  readApplicationTags(offsets.applicationTag);
  readChannelMetadata(offsets.channelColors, series);
  readTimestamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void addDimensionMetadata() {
  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void prepareCoordinateLists() {
  if (lsmFilenames.length != 1) {
    return;
  }

  xCoordinates.clear();
  yCoordinates.clear();
  zCoordinates.clear();
}

private void readPositionMetadata(long offset, boolean tile) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int count = in.readInt();

  for (int index = 0; index < count; index++) {
    double x = originX + readMicrons(in);
    double y = originY + readMicrons(in);
    double z = originZ + readMicrons(in);

    if (tile) {
      x = mergeCoordinate(xCoordinates, index, x);
      y = mergeCoordinate(yCoordinates, index, y);
      z = mergeCoordinate(zCoordinates, index, z);
    }
    else {
      xCoordinates.add(x);
      yCoordinates.add(y);
      zCoordinates.add(z);
    }

    addGlobalMetaList("X position for position", x);
    addGlobalMetaList("Y position for position", y);
    addGlobalMetaList("Z position for position", z);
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

private void readApplicationTags(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  parseApplicationTags();
}

private void readChannelMetadata(long offset, int series) throws IOException {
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

    Color color = readChannelColor(channel);
    channelColor[channel] = color;
    populateChannelLut(series, channel, color);
  }
}

private Color readChannelColor(int channel) throws IOException {
  int packedColor = in.readInt();
  int red = packedColor & 0xff;
  int green = (packedColor & 0xff00) >> 8;
  int blue = (packedColor & 0xff0000) >> 16;

  if (red == 0 && green == 0 && blue == 0) {
    if (channel > 0 && isSIM) {
      Color previous = channelColor[channel - 1];
      red = previous.getRed();
      green = previous.getGreen();
      blue = previous.getBlue();
    }
    else {
      red = 255;
      green = 255;
      blue = 255;
    }
  }

  return new Color(red, green, blue, 255);
}

private void populateChannelLut(int series, int channel, Color color) {
  for (int value = 0; value < 256; value++) {
    lut[series][channel * 3][value] =
      (byte) ((color.getRed() / 255.0) * value);
    lut[series][channel * 3 + 1][value] =
      (byte) ((color.getGreen() / 255.0) * value);
    lut[series][channel * 3 + 2][value] =
      (byte) ((color.getBlue() / 255.0) * value);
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
    String name = removeTrailingNulls(in.readString(length));

    if (name.length() <= 128) {
      addSeriesMetaList("ChannelName", name);
    }
    channelNames[series][channel] = name;
  }
}

private String removeTrailingNulls(String value) {
  int end = value.length();
  while (end > 0 && value.codePointAt(end - 1) == 0) {
    end--;
  }
  return end == value.length() ? value : value.substring(0, end);
}

private void readTimestamps(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int count = in.readInt();

  for (int index = 0; index < count; index++) {
    double timestamp = in.readDouble();
    addSeriesMetaList("TimeStamp", timestamp);
    timestamps.add(timestamp);
  }
}

private void readEvents(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int eventCount = readValidatedEventCount();
  if (eventCount > 65535) {
    return;
  }

  for (int index = 0; index < eventCount; index++) {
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

  return eventCount < 0
    ? swappedEventCount
    : (int) Math.min(eventCount, swappedEventCount);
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
  long offset, MetadataStore store, int series)
  throws IOException, FormatException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  resetSubBlockCounters();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = filterAcquiredBlocks(blocks);

  validateSubBlockRelationships(blocks, nonAcquiredBlocks);
  populateSubBlockMetadata(blocks, store, series);
  populateSubBlockMetadata(nonAcquiredBlocks, store, series);
}

private void resetSubBlockCounters() {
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

private List<SubBlock> filterAcquiredBlocks(List<SubBlock> blocks) {
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();

  for (SubBlock block : new ArrayList<SubBlock>(blocks)) {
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
  for (int index = 0; index < blocks.size(); index++) {
    SubBlock block = blocks.get(index);

    if (block instanceof IlluminationChannel) {
      validateIlluminationChannel(blocks, index);
    }
    else if (block instanceof DetectionChannel) {
      validateDetectionChannel(blocks, nonAcquired, index);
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

private void validateDetectionChannel(
  List<SubBlock> blocks, List<SubBlock> nonAcquired, int index)
{
  if (index == 0) {
    return;
  }

  SubBlock previous = blocks.get(index - 1);
  if (!(previous instanceof Track) &&
    !(previous instanceof DetectionChannel))
  {
    SubBlock block = blocks.get(index);
    block.acquire = false;
    nonAcquired.add(block);
  }
}

private void populateSubBlockMetadata(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire || blocks.size() > 0) {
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

  String experimenterID = MetadataTools.createLSID("Experimenter", 0);
  store.setExperimenterID(experimenterID, 0);
  store.setExperimenterUserName(userName, 0);
}

private void populatePhysicalPixelSizes(MetadataStore store, int series) {
  Length physicalSizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length physicalSizeY = FormatTools.getPhysicalSizeY(pixelSizeY);
  Length physicalSizeZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);

  if (physicalSizeX != null) {
    store.setPixelsPhysicalSizeX(physicalSizeX, series);
  }
  if (physicalSizeY != null) {
    store.setPixelsPhysicalSizeY(physicalSizeY, series);
  }
  if (physicalSizeZ != null) {
    store.setPixelsPhysicalSizeZ(physicalSizeZ, series);
  }
}

private void populateChannelMetadata(MetadataStore store, int series) {
  for (int channel = 0; channel < getSizeC(); channel++) {
    store.setChannelColor(channelColor[channel], series, channel);

    if (channelNames[series] != null) {
      store.setChannelName(channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(MetadataStore store, int series) {
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp = getFirstTimestamp(stampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTimestamp(store, series, plane, zct[2], stampIndex, firstStamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampStartIndex(int series) {
  int stampIndex = 0;
  for (int index = 0; index < series; index++) {
    stampIndex += core.get(index).sizeT;
  }
  return stampIndex;
}

private double getFirstTimestamp(int stampIndex) {
  return !timestamps.isEmpty() && stampIndex < timestamps.size()
    ? timestamps.get(stampIndex).doubleValue()
    : 0;
}

private void populatePlaneTimestamp(
  MetadataStore store, int series, int plane, int timepoint,
  int stampIndex, double firstStamp)
{
  int timestampIndex = stampIndex + timepoint;
  if (getSizeT() <= 1 || timestampIndex >= timestamps.size()) {
    return;
  }

  double timestamp = timestamps.get(timestampIndex).doubleValue();
  store.setPlaneDeltaT(
    new Time(timestamp - firstStamp, UNITS.SECOND), series, plane);
}

private void populatePlanePosition(
  MetadataStore store, int series, int plane)
{
  if (xCoordinates.size() <= series) {
    return;
  }

  store.setPlanePositionX(
    createReferenceFrameLength(xCoordinates.get(series)), series, plane);
  store.setPlanePositionY(
    createReferenceFrameLength(yCoordinates.get(series)), series, plane);
  store.setPlanePositionZ(
    createReferenceFrameLength(zCoordinates.get(series)), series, plane);
}

private Length createReferenceFrameLength(Double coordinate) {
  return coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
}

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private static final class CZOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}