protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  reopenInputStream(series);

  CoreMetadata metadata = initializeCoreMetadata(series, ifd, ifds);
  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);
  linkImageAndInstrument(store, series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    MetadataOffsets offsets =
      readCZMetadata(ras, metadata, store, series, ifds);
    initializeChannelIDs(store, series);

    if (hasExtendedMetadata()) {
      readReferencedMetadata(ras, offsets, store, series);
    }

    imageNames.add(imageName);

    if (hasExtendedMetadata()) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    ras.close();
  }
}

private void reopenInputStream(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private CoreMetadata initializeCoreMetadata(
  int series, IFD ifd, IFDList ifds) throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  CoreMetadata metadata = core.get(series);
  metadata.sizeX = (int) ifd.getImageWidth();
  metadata.sizeY = (int) ifd.getImageLength();
  metadata.rgb = samples > 1 || photo == PhotoInterp.RGB;
  metadata.interleaved = false;
  metadata.sizeC = metadata.rgb ? samples : 1;
  metadata.pixelType = ifd.getPixelType();

  if (metadata.pixelType == FormatTools.UINT32) {
    metadata.pixelType = FormatTools.FLOAT;
  }

  metadata.imageCount = ifds.size();
  metadata.sizeZ = getImageCount();
  metadata.sizeT = 1;

  LOGGER.info("Reading LSM metadata for series #{}", series);
  return metadata;
}

private String createImageName(int series) {
  String imageName = getLSMFileFromSeries(series);

  int extensionIndex = imageName.lastIndexOf('.');
  if (extensionIndex >= 0) {
    imageName = imageName.substring(0, extensionIndex);
  }

  int separatorIndex = imageName.lastIndexOf(File.separator);
  if (separatorIndex >= 0) {
    imageName = imageName.substring(separatorIndex + 1);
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

private MetadataOffsets readCZMetadata(
  RandomAccessInputStream ras,
  CoreMetadata metadata,
  MetadataStore store,
  int series,
  IFDList ifds) throws IOException
{
  readDimensionsAndDataType(ras, metadata);

  if (hasExtendedMetadata()) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, metadata);
  normalizeDimensions(metadata, ifds.size());

  MetadataOffsets offsets = new MetadataOffsets();
  if (hasExtendedMetadata()) {
    readMetadataOffsets(ras, offsets, store, series);
  }
  else {
    ras.skipBytes(182);
  }

  configureSplitPlanes(metadata);
  readModuloDimensions(ras, metadata);
  return offsets;
}

private void readDimensionsAndDataType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();

  addSeriesMeta("DataType", describeDataType(ras.readInt()));
}

private String describeDataType(int dataType) {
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

  pixelSizeX = metersToMicrometers(ras.readDouble());
  pixelSizeY = metersToMicrometers(ras.readDouble());
  pixelSizeZ = metersToMicrometers(ras.readDouble());

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = metersToMicrometers(ras.readDouble());
  originY = metersToMicrometers(ras.readDouble());
  originZ = metersToMicrometers(ras.readDouble());

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double metersToMicrometers(double value) {
  return value * 1000000;
}

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  ScanType scanType = getScanType(ras.readShort());
  addSeriesMeta("ScanType", scanType.description);
  metadata.dimensionOrder = scanType.dimensionOrder;
}

private ScanType getScanType(int value) {
  switch (value) {
    case 1:
      return new ScanType("z scan (x-z plane)", "XYZCT");
    case 2:
      return new ScanType("line scan", "XYZCT");
    case 3:
      return new ScanType("time series x-y", "XYTCZ");
    case 4:
      return new ScanType("time series x-z", "XYZTC");
    case 5:
      return new ScanType("time series 'Mean of ROIs'", "XYTCZ");
    case 6:
      return new ScanType("time series x-y-z", "XYZTC");
    case 7:
      return new ScanType("spline scan", "XYCTZ");
    case 8:
      return new ScanType("spline scan x-z", "XYCZT");
    case 9:
      return new ScanType("time series spline plane x-z", "XYTCZ");
    case 10:
      return new ScanType("point mode", "XYZCT");
    default:
      return new ScanType("x-y-z scan", "XYZCT");
  }
}

private void normalizeDimensions(CoreMetadata metadata, int ifdCount) {
  metadata.indexed = lut != null && lut[getSeries()] != null;
  if (metadata.indexed) {
    metadata.rgb = false;
  }

  if (getSizeC() == 0) {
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

  reconcileImageCount(metadata, ifdCount);

  if (getSizeZ() == 0) {
    metadata.sizeZ = getImageCount();
  }
  if (getSizeT() == 0) {
    metadata.sizeT = getImageCount() / getSizeZ();
  }

  channelColor = new Color[getSizeC()];
}

private void reconcileImageCount(
  CoreMetadata metadata, int ifdCount)
{
  if (getImageCount() == ifdCount) {
    return;
  }

  int difference = getImageCount() - ifdCount;
  metadata.imageCount = ifdCount;

  if (getSizeZ() != 0 && difference % getSizeZ() == 0) {
    metadata.sizeT -= difference / getSizeZ();
  }
  else if (getSizeT() != 0 && difference % getSizeT() == 0) {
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

private void readMetadataOffsets(
  RandomAccessInputStream ras,
  MetadataOffsets offsets,
  MetadataStore store,
  int series) throws IOException
{
  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSeriesMeta("DataType2", describeSecondaryDataType(ras.readInt()));

  offsets.overlayOffsets[0] = ras.readInt();
  offsets.overlayOffsets[1] = ras.readInt();
  offsets.overlayOffsets[2] = ras.readInt();
  offsets.channelColors = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformation = ras.readInt();
  offsets.applicationTags = ras.readInt();
  offsets.timestamps = ras.readInt();
  offsets.events = ras.readInt();
  offsets.overlayOffsets[3] = ras.readInt();
  offsets.overlayOffsets[4] = ras.readInt();

  ras.skipBytes(4);
  addSeriesMeta("DisplayAspectX", ras.readDouble());
  addSeriesMeta("DisplayAspectY", ras.readDouble());
  addSeriesMeta("DisplayAspectZ", ras.readDouble());
  addSeriesMeta("DisplayAspectTime", ras.readDouble());

  offsets.overlayOffsets[5] = ras.readInt();
  offsets.overlayOffsets[6] = ras.readInt();
  offsets.overlayOffsets[7] = ras.readInt();
  offsets.overlayOffsets[8] = ras.readInt();

  readOverlays(store, series, offsets.overlayOffsets);

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);
}

private String describeSecondaryDataType(int dataType) {
  switch (dataType) {
    case 1:
      return "calculated data";
    case 2:
      return "animation";
    default:
      return "original scan data";
  }
}

private void readOverlays(
  MetadataStore store, int series, long[] offsets) throws IOException
{
  if (getMetadataOptions().getMetadataLevel() ==
    MetadataLevel.NO_OVERLAYS)
  {
    return;
  }

  String[] keys = {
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

  for (int i = 0; i < offsets.length; i++) {
    parseOverlays(series, offsets[i], keys[i], store);
  }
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
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  applyRotationModulo(metadata);
  applyIlluminationModulo(metadata);
  applyPhaseModulo(metadata);
}

private void applyRotationModulo(CoreMetadata metadata) {
  if (rotations <= 1) {
    return;
  }

  metadata.moduloZ.step = metadata.sizeZ;
  metadata.moduloZ.end = metadata.sizeZ * (rotations - 1);
  metadata.moduloZ.type = FormatTools.ROTATION;
  metadata.sizeZ *= rotations;
}

private void applyIlluminationModulo(CoreMetadata metadata) {
  if (illuminations <= 1) {
    return;
  }

  metadata.moduloC.step = metadata.sizeC;
  metadata.moduloC.end = metadata.sizeC * (illuminations - 1);
  metadata.moduloC.type = FormatTools.ILLUMINATION;
  metadata.moduloC.parentType = FormatTools.CHANNEL;
  metadata.sizeC *= illuminations;
}

private void applyPhaseModulo(CoreMetadata metadata) {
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
    store.setChannelID(
      MetadataTools.createLSID("Channel", series, channel),
      series,
      channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras,
  MetadataOffsets offsets,
  MetadataStore store,
  int series) throws IOException, FormatException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();

  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addDimensionMetadata();
  prepareCoordinateLists();

  readPositions(positionOffset, false);
  readPositions(tilePositionOffset, true);
  readApplicationTags(offsets.applicationTags);
  readChannelColorsAndNames(offsets.channelColors, series);
  readTimestamps(offsets.timestamps);
  readEvents(offsets.events);
  readScanInformation(offsets.scanInformation, store, series);
}

private void addDimensionMetadata() {
  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void prepareCoordinateLists() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositions(int offset, boolean tilePositions)
  throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int count = in.readInt();

  for (int index = 0; index < count; index++) {
    double x = originX + metersToMicrometers(in.readDouble());
    double y = originY + metersToMicrometers(in.readDouble());
    double z = originZ + metersToMicrometers(in.readDouble());

    if (tilePositions) {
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

    int packedColor = in.readInt();
    int red = packedColor & 0xff;
    int green = (packedColor >> 8) & 0xff;
    int blue = (packedColor >> 16) & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      int[] replacement = getBlackColorReplacement(channel);
      red = replacement[0];
      green = replacement[1];
      blue = replacement[2];
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateLookupTable(series, channel, red, green, blue);
  }
}

private int[] getBlackColorReplacement(int channel) {
  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    Color previous = channelColor[channel - 1];
    return new int[] {
      previous.getRed(),
      previous.getGreen(),
      previous.getBlue()
    };
  }
  return new int[] {255, 255, 255};
}

private void populateLookupTable(
  int series, int channel, int red, int green, int blue)
{
  int baseIndex = channel * 3;

  for (int value = 0; value < 256; value++) {
    lut[series][baseIndex][value] = scaleColor(red, value);
    lut[series][baseIndex + 1][value] = scaleColor(green, value);
    lut[series][baseIndex + 2][value] = scaleColor(blue, value);
  }
}

private byte scaleColor(int color, int value) {
  return (byte) ((color / 255.0) * value);
}

private void readChannelNames(long offset, int series)
  throws IOException
{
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
  while (end > 0 && value.charAt(end - 1) == 0) {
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
  int eventCount = readEventCount();

  if (eventCount < 0 || eventCount > 65535) {
    return;
  }

  for (int index = 0; index < eventCount; index++) {
    if (in.getFilePointer() + 16 > in.length() || !readEvent()) {
      break;
    }
  }
}

private int readEventCount() throws IOException {
  int eventCount = in.readInt();

  in.seek(in.getFilePointer() - 4);
  in.order(!in.isLittleEndian());
  int swappedEventCount = in.readInt();
  in.order(!in.isLittleEndian());

  if (eventCount < 0) {
    return swappedEventCount;
  }
  return (int) Math.min(eventCount, swappedEventCount);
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
  resetMetadataIndices();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks =
    separateNonAcquiredBlocks(blocks);

  validateBlockSequence(blocks, nonAcquiredBlocks);
  populateAcquiredBlocks(blocks, store, series);
  populateAllBlocks(nonAcquiredBlocks, store, series);
}

private void resetMetadataIndices() {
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

  while (isSubBlockHeaderAvailable()) {
    int entry = in.readInt();
    int blockType = in.readInt();
    int dataSize = in.readInt();

    if (blockType == TYPE_SUBBLOCK) {
      SubBlock block = createSubBlock(entry);
      if (block != null) {
        blocks.add(block);
      }
    }
    else if (canSkipSubBlockData(dataSize)) {
      in.skipBytes(dataSize);
    }
    else {
      break;
    }
  }

  return blocks;
}

private boolean isSubBlockHeaderAvailable() throws IOException {
  long filePointer = in.getFilePointer();
  return filePointer >= 0 && filePointer < in.length() - 12;
}

private boolean canSkipSubBlockData(int dataSize) throws IOException {
  return dataSize > 0 &&
    dataSize + in.getFilePointer() <= in.length();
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

private List<SubBlock> separateNonAcquiredBlocks(
  List<SubBlock> blocks)
{
  List<SubBlock> nonAcquiredBlocks = new ArrayList<SubBlock>();
  List<SubBlock> acquiredBlocks = new ArrayList<SubBlock>();

  for (SubBlock block : blocks) {
    block.addToHashtable();
    if (block.acquire) {
      acquiredBlocks.add(block);
    }
    else {
      nonAcquiredBlocks.add(block);
    }
  }

  blocks.clear();
  blocks.addAll(acquiredBlocks);
  return nonAcquiredBlocks;
}

private void validateBlockSequence(
  List<SubBlock> blocks, List<SubBlock> nonAcquiredBlocks)
{
  for (int index = 0; index < blocks.size(); index++) {
    SubBlock block = blocks.get(index);

    if (block instanceof IlluminationChannel) {
      validateIlluminationChannel(blocks, index);
    }
    else if (block instanceof DetectionChannel) {
      validateDetectionChannel(
        blocks, nonAcquiredBlocks, index);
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
  List<SubBlock> blocks,
  List<SubBlock> nonAcquiredBlocks,
  int index)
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
    nonAcquiredBlocks.add(block);
  }
}

private void populateAcquiredBlocks(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateAllBlocks(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    populateMetadataStore(block, store, series);
  }
}

private void populateFinalMetadata(
  MetadataStore store, int series)
{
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
    populatePlaneTimestamp(
      store,
      series,
      plane,
      zct[2],
      timestampIndex,
      firstTimestamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampIndex(int series) {
  int timestampIndex = 0;
  for (int index = 0; index < series; index++) {
    timestampIndex += core.get(index).sizeT;
  }
  return timestampIndex;
}

private double getFirstTimestamp(int timestampIndex) {
  if (!timestamps.isEmpty() && timestampIndex < timestamps.size()) {
    return timestamps.get(timestampIndex);
  }
  return 0;
}

private void populatePlaneTimestamp(
  MetadataStore store,
  int series,
  int plane,
  int timepoint,
  int timestampIndex,
  double firstTimestamp)
{
  int relativeTimestampCount = timestamps.size() - timestampIndex;
  if (getSizeT() <= 1 || timepoint >= relativeTimestampCount) {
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

  store.setPlanePositionX(
    createPosition(xCoordinates.get(series)), series, plane);
  store.setPlanePositionY(
    createPosition(yCoordinates.get(series)), series, plane);
  store.setPlanePositionZ(
    createPosition(zCoordinates.get(series)), series, plane);
}

private Length createPosition(Double coordinate) {
  if (coordinate == null) {
    return null;
  }
  return new Length(coordinate, UNITS.REFERENCEFRAME);
}

private boolean hasExtendedMetadata() {
  return getMetadataOptions().getMetadataLevel() !=
    MetadataLevel.MINIMUM;
}

private static final class MetadataOffsets {
  private final long[] overlayOffsets = new long[9];
  private long channelColors;
  private long timestamps;
  private long events;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTags;
}

private static final class ScanType {
  private final String description;
  private final String dimensionOrder;

  private ScanType(String description, String dimensionOrder) {
    this.description = description;
    this.dimensionOrder = dimensionOrder;
  }
}