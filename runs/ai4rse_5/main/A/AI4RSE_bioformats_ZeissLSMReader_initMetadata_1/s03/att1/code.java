protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata metadata = core.get(series);

  initializeInput(series);
  initializeCoreMetadata(metadata, ifd, ifds);

  LOGGER.info("Reading LSM metadata for series #{}", series);

  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);
  linkImageAndInstrument(store, series);

  RandomAccessInputStream czTag = getCZTag(ifd);
  if (czTag == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    MetadataOffsets offsets = readCzMetadata(
      czTag, series, metadata, ifds, store);

    if (isFullMetadata()) {
      readReferencedMetadata(offsets, series, store);
    }

    imageNames.add(imageName);

    if (isFullMetadata()) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    czTag.close();
  }
}

private void initializeInput(int series) throws IOException {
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
  metadata.pixelType = ifd.getPixelType();

  // A 32-bit integer type generally indicates a missing SampleFormat tag.
  if (metadata.pixelType == FormatTools.UINT32) {
    metadata.pixelType = FormatTools.FLOAT;
  }

  metadata.imageCount = ifds.size();
  metadata.sizeZ = getImageCount();
  metadata.sizeT = 1;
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

private MetadataOffsets readCzMetadata(
  RandomAccessInputStream ras, int series, CoreMetadata metadata,
  IFDList ifds, MetadataStore store) throws IOException, FormatException
{
  readDimensionsAndDataType(ras, metadata);
  readPhysicalMetadata(ras);
  readScanType(ras, metadata);
  normalizeDimensions(metadata, ifds);

  MetadataOffsets offsets = readOptionalHeaderMetadata(ras, series, store);
  configureChannels(metadata);
  readModuloDimensions(ras, metadata);
  createChannelIDs(store, series);

  if (isFullMetadata()) {
    offsets.tilePositionOffset = readReferencedStructureOffsets(ras);
  }

  return offsets;
}

private void readDimensionsAndDataType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();

  int dataType = ras.readInt();
  addSeriesMeta("DataType", getDataTypeDescription(dataType));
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

private void readPhysicalMetadata(RandomAccessInputStream ras)
  throws IOException
{
  if (!isFullMetadata()) {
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

  pixelSizeX = toMicrons(ras.readDouble());
  pixelSizeY = toMicrons(ras.readDouble());
  pixelSizeZ = toMicrons(ras.readDouble());

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = toMicrons(ras.readDouble());
  originY = toMicrons(ras.readDouble());
  originZ = toMicrons(ras.readDouble());

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double toMicrons(double meters) {
  return meters * 1000000;
}

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  int scanType = ras.readShort();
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
    case 0:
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
    case 0:
    case 1:
    case 2:
    case 10:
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
  metadata.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    metadata.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(metadata, ifds.size());

  if (metadata.sizeZ == 0) {
    metadata.sizeZ = metadata.imageCount;
  }
  if (metadata.sizeT == 0) {
    metadata.sizeT = metadata.imageCount / metadata.sizeZ;
  }

  channelColor = new Color[getSizeC()];
}

private void reconcileImageCount(CoreMetadata metadata, int ifdCount) {
  if (metadata.imageCount == ifdCount) {
    return;
  }

  int difference = metadata.imageCount - ifdCount;
  metadata.imageCount = ifdCount;

  if (difference % getSizeZ() == 0) {
    metadata.sizeT -= difference / getSizeZ();
  }
  else if (difference % getSizeT() == 0) {
    metadata.sizeZ -= difference / getSizeT();
  }
  else if (getSizeZ() > 1) {
    metadata.sizeZ = ifdCount;
    metadata.sizeT = 1;
  }
  else if (getSizeT() > 1) {
    metadata.sizeT = ifdCount;
    metadata.sizeZ = 1;
  }
}

private MetadataOffsets readOptionalHeaderMetadata(
  RandomAccessInputStream ras, int series, MetadataStore store)
  throws IOException, FormatException
{
  MetadataOffsets offsets = new MetadataOffsets();

  if (!isFullMetadata()) {
    ras.skipBytes(182);
    return offsets;
  }

  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSeriesMeta("DataType2", getSecondaryDataTypeDescription(ras.readInt()));

  long[] overlayOffsets = new long[9];
  String[] overlayKeys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  overlayOffsets[0] = ras.readInt();
  overlayOffsets[1] = ras.readInt();
  overlayOffsets[2] = ras.readInt();

  offsets.channelColorsOffset = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformationOffset = ras.readInt();
  offsets.applicationTagOffset = ras.readInt();
  offsets.timeStampOffset = ras.readInt();
  offsets.eventListOffset = ras.readInt();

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
  offsets.channelWavelengthOffset = ras.readInt();
  ras.skipBytes(64);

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

private void configureChannels(CoreMetadata metadata) {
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
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  // The LSM 6.0 layout contains 16 integers before the tile position offset.
  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  if (rotations > 1) {
    metadata.moduloZ.step = metadata.sizeZ;
    metadata.moduloZ.end = metadata.sizeZ * (rotations - 1);
    metadata.moduloZ.type = FormatTools.ROTATION;
    metadata.sizeZ *= rotations;
  }

  if (illuminations > 1) {
    metadata.moduloC.step = metadata.sizeC;
    metadata.moduloC.end = metadata.sizeC * (illuminations - 1);
    metadata.moduloC.type = FormatTools.ILLUMINATION;
    metadata.moduloC.parentType = FormatTools.CHANNEL;
    metadata.sizeC *= illuminations;
  }

  if (phases > 1) {
    metadata.moduloT.step = metadata.sizeT;
    metadata.moduloT.end = metadata.sizeT * (phases - 1);
    metadata.moduloT.type = FormatTools.PHASE;
    metadata.sizeT *= phases;
  }
}

private void createChannelIDs(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    store.setChannelID(
      MetadataTools.createLSID("Channel", series, channel),
      series,
      channel);
  }
}

private long readReferencedStructureOffsets(RandomAccessInputStream ras)
  throws IOException
{
  ras.skipBytes(52);
  long tilePositionOffset = ras.readInt();
  ras.skipBytes(36);
  long positionOffset = ras.readInt();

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
  return packOffsets(tilePositionOffset, positionOffset);
}

private long packOffsets(long tilePositionOffset, long positionOffset) {
  return (tilePositionOffset << 32) | (positionOffset & 0xffffffffL);
}

private long unpackTilePositionOffset(long packedOffsets) {
  return packedOffsets >> 32;
}

private void readReferencedMetadata(
  MetadataOffsets offsets, int series, MetadataStore store)
  throws IOException, FormatException
{
  long packedOffsets = offsets.tilePositionOffset;
  readTilePositions(unpackTilePositionOffset(packedOffsets));

  if (offsets.applicationTagOffset != 0) {
    in.seek(offsets.applicationTagOffset);
    parseApplicationTags();
  }

  readChannelColorsAndNames(offsets.channelColorsOffset, series);
  readTimestamps(offsets.timeStampOffset);
  readEvents(offsets.eventListOffset);
  readScanInformation(offsets.scanInformationOffset, series, store);
}

private void readPositions(long positionOffset) throws IOException {
  if (positionOffset == 0) {
    return;
  }

  in.seek(positionOffset);
  int positionCount = in.readInt();

  for (int i = 0; i < positionCount; i++) {
    double x = originX + toMicrons(in.readDouble());
    double y = originY + toMicrons(in.readDouble());
    double z = originZ + toMicrons(in.readDouble());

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
    double x = mergeCoordinate(
      xCoordinates, i, originX + toMicrons(in.readDouble()));
    double y = mergeCoordinate(
      yCoordinates, i, originY + toMicrons(in.readDouble()));
    double z = mergeCoordinate(
      zCoordinates, i, originZ + toMicrons(in.readDouble()));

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
    int green = (packedColor >> 8) & 0xff;
    int blue = (packedColor >> 16) & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      if (channel > 0 && isSIM) {
        Color previous = channelColor[channel - 1];
        red = previous.getRed();
        green = previous.getGreen();
        blue = previous.getBlue();
      }
      else {
        red = green = blue = 255;
      }
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(channel, red, green, blue);
  }
}

private void populateChannelLut(
  int channel, int red, int green, int blue)
{
  byte[][] seriesLut = lut[getSeries()];
  for (int value = 0; value < 256; value++) {
    seriesLut[channel * 3][value] =
      (byte) ((red / 255.0) * value);
    seriesLut[channel * 3 + 1][value] =
      (byte) ((green / 255.0) * value);
    seriesLut[channel * 3 + 2][value] =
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
    String name = stripTrailingNulls(in.readString(length));

    if (name.length() <= 128) {
      addSeriesMetaList("ChannelName", name);
    }
    channelNames[series][channel] = name;
  }
}

private String stripTrailingNulls(String value) {
  int end = value.length();
  while (end > 0 && value.codePointAt(end - 1) == 0) {
    end--;
  }
  return value.substring(0, end);
}

private void readTimestamps(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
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

  for (int i = 0; i < eventCount; i++) {
    if (in.getFilePointer() + 16 > in.length()) {
      break;
    }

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
    if (in.getFilePointer() < 0) {
      break;
    }
  }
}

private int readValidatedEventCount() throws IOException {
  int eventCount = in.readInt();

  in.seek(in.getFilePointer() - 4);
  in.order(!in.isLittleEndian());
  int oppositeEndianCount = in.readInt();
  in.order(!in.isLittleEndian());

  eventCount = eventCount < 0
    ? oppositeEndianCount
    : Math.min(eventCount, oppositeEndianCount);

  return eventCount > 65535 ? 0 : eventCount;
}

private void readScanInformation(
  long offset, int series, MetadataStore store)
  throws IOException, FormatException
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
  nextLaser = nextDetector = 0;
  nextFilter = nextDichroicChannel = nextDichroic = 0;
  nextDetectChannel = nextIllumChannel = 0;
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

  for (SubBlock block : new ArrayList<SubBlock>(blocks)) {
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
  int timestampIndex = getTimestampIndex(series);
  double firstTimestamp = getFirstTimestamp(timestampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTime(
      store, series, plane, zct[2], timestampIndex, firstTimestamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampIndex(int series) {
  int index = 0;
  for (int i = 0; i < series; i++) {
    index += core.get(i).sizeT;
  }
  return index;
}

private double getFirstTimestamp(int timestampIndex) {
  if (timestampIndex < timestamps.size()) {
    return timestamps.get(timestampIndex);
  }
  return 0;
}

private void populatePlaneTime(
  MetadataStore store, int series, int plane, int timepoint,
  int timestampIndex, double firstTimestamp)
{
  if (getSizeT() <= 1 ||
    timepoint >= timestamps.size() - timestampIndex)
  {
    return;
  }

  double timestamp = timestamps.get(timestampIndex + timepoint);
  store.setPlaneDeltaT(
    new Time(timestamp - firstTimestamp, UNITS.SECOND),
    series,
    plane);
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
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(position, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(position, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(position, series, plane);
}

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private static final class MetadataOffsets {
  private long channelColorsOffset;
  private long timeStampOffset;
  private long eventListOffset;
  private long scanInformationOffset;
  private long channelWavelengthOffset;
  private long applicationTagOffset;
  private long tilePositionOffset;
}