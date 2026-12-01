protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata metadata = core.get(series);

  reopenSeriesStream(series);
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
    readCZMetadata(czTag, series, ifds, metadata, store);
    imageNames.add(imageName);
    populateFinalMetadata(store, series);
  }
  finally {
    czTag.close();
  }
}

private void reopenSeriesStream(int series) throws IOException {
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
  metadata.sizeC = isRGB() ? samples : 1;
  metadata.pixelType = ifd.getPixelType();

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
  String instrumentID = MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readCZMetadata(
  RandomAccessInputStream ras, int series, IFDList ifds,
  CoreMetadata metadata, MetadataStore store)
  throws FormatException, IOException
{
  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();
  addDataTypeMetadata(ras.readInt());

  boolean fullMetadata = hasFullMetadata();
  if (fullMetadata) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, metadata);
  normalizeDimensions(metadata, ifds);

  LsmOffsets offsets = fullMetadata
    ? readExtendedHeader(ras, series, store)
    : skipExtendedHeader(ras);

  configureMultiChannelData(metadata);
  readModuloDimensions(ras, metadata);
  createChannelIDs(store, series);

  if (fullMetadata) {
    readReferencedMetadata(ras, series, offsets, store);
  }
}

private boolean hasFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void addDataTypeMetadata(int dataType) {
  switch (dataType) {
    case 2:
      addSeriesMeta("DataType", "12 bit unsigned integer");
      break;
    case 5:
      addSeriesMeta("DataType", "32 bit float");
      break;
    case 0:
      addSeriesMeta("DataType", "varying data types");
      break;
    default:
      addSeriesMeta("DataType", "8 bit unsigned integer");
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

private void readScanType(RandomAccessInputStream ras, CoreMetadata metadata)
  throws IOException
{
  int scanType = ras.readShort();
  String description;

  switch (scanType) {
    case 1:
      description = "z scan (x-z plane)";
      metadata.dimensionOrder = "XYZCT";
      break;
    case 2:
      description = "line scan";
      metadata.dimensionOrder = "XYZCT";
      break;
    case 3:
      description = "time series x-y";
      metadata.dimensionOrder = "XYTCZ";
      break;
    case 4:
      description = "time series x-z";
      metadata.dimensionOrder = "XYZTC";
      break;
    case 5:
      description = "time series 'Mean of ROIs'";
      metadata.dimensionOrder = "XYTCZ";
      break;
    case 6:
      description = "time series x-y-z";
      metadata.dimensionOrder = "XYZTC";
      break;
    case 7:
      description = "spline scan";
      metadata.dimensionOrder = "XYCTZ";
      break;
    case 8:
      description = "spline scan x-z";
      metadata.dimensionOrder = "XYCZT";
      break;
    case 9:
      description = "time series spline plane x-z";
      metadata.dimensionOrder = "XYTCZ";
      break;
    case 10:
      description = "point mode";
      metadata.dimensionOrder = "XYZCT";
      break;
    case 0:
    default:
      description = "x-y-z scan";
      metadata.dimensionOrder = "XYZCT";
  }

  addSeriesMeta("ScanType", description);
}

private void normalizeDimensions(CoreMetadata metadata, IFDList ifds) {
  metadata.indexed = lut != null && lut[getSeries()] != null;
  if (isIndexed()) {
    metadata.rgb = false;
  }
  if (getSizeC() == 0) {
    metadata.sizeC = 1;
  }

  if (isRGB()) {
    metadata.dimensionOrder = getDimensionOrder().replace("C", "");
    metadata.dimensionOrder = getDimensionOrder().replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  metadata.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    metadata.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(metadata, ifds.size());

  if (getSizeZ() == 0) {
    metadata.sizeZ = getImageCount();
  }
  if (getSizeT() == 0) {
    metadata.sizeT = getImageCount() / getSizeZ();
  }

  channelColor = new Color[getSizeC()];
}

private void reconcileImageCount(CoreMetadata metadata, int ifdCount) {
  if (getImageCount() == ifdCount) {
    return;
  }

  int difference = getImageCount() - ifdCount;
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

private LsmOffsets readExtendedHeader(
  RandomAccessInputStream ras, int series, MetadataStore store)
  throws FormatException, IOException
{
  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSecondaryDataTypeMetadata(ras.readInt());

  LsmOffsets offsets = new LsmOffsets();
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

private LsmOffsets skipExtendedHeader(RandomAccessInputStream ras)
  throws IOException
{
  ras.skipBytes(182);
  return new LsmOffsets();
}

private void addSecondaryDataTypeMetadata(int type) {
  switch (type) {
    case 1:
      addSeriesMeta("DataType2", "calculated data");
      break;
    case 2:
      addSeriesMeta("DataType2", "animation");
      break;
    default:
      addSeriesMeta("DataType2", "original scan data");
  }
}

private void configureMultiChannelData(CoreMetadata metadata) {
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
    String id = MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(id, series, channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras, int series, LsmOffsets offsets,
  MetadataStore store) throws FormatException, IOException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();
  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addDimensionMetadata();
  preparePositionCoordinates();

  readPositionCoordinates(positionOffset, false);
  readPositionCoordinates(tilePositionOffset, true);
  readApplicationTags(offsets.applicationTag);
  readChannelMetadata(series, offsets.channelColors);
  readTimestamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(series, offsets.scanInformation, store);
}

private void addDimensionMetadata() {
  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void preparePositionCoordinates() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositionCoordinates(long offset, boolean tile)
  throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double x = originX + toMicrons(in.readDouble());
    double y = originY + toMicrons(in.readDouble());
    double z = originZ + toMicrons(in.readDouble());

    if (tile) {
      x = mergeCoordinate(xCoordinates, i, x);
      y = mergeCoordinate(yCoordinates, i, y);
      z = mergeCoordinate(zCoordinates, i, z);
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

private double mergeCoordinate(List<Double> coordinates, int index, double value) {
  if (coordinates.size() > index) {
    value += coordinates.get(index);
    coordinates.set(index, value);
  }
  else if (coordinates.size() == index) {
    coordinates.add(value);
  }
  return value;
}

private void readApplicationTags(long offset)
  throws FormatException, IOException
{
  if (offset != 0) {
    in.seek(offset);
    parseApplicationTags();
  }
}

private void readChannelMetadata(int series, long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 12);
  int colorsOffset = in.readInt();
  int namesOffset = in.readInt();

  readChannelColors(offset, colorsOffset);
  readChannelNames(series, offset, namesOffset);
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
    int green = (packedColor & 0xff00) >> 8;
    int blue = (packedColor & 0xff0000) >> 16;

    if (red == 0 && green == 0 && blue == 0) {
      if (channel > 0 && isSIM) {
        red = channelColor[channel - 1].getRed();
        green = channelColor[channel - 1].getGreen();
        blue = channelColor[channel - 1].getBlue();
      }
      else {
        red = 255;
        green = 255;
        blue = 255;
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
  int series, long baseOffset, int namesOffset) throws IOException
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
  int length = value.length();
  while (length > 0 && value.codePointAt(length - 1) == 0) {
    length--;
  }
  return length == value.length() ? value : value.substring(0, length);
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
  int eventCount = readEventCount();
  if (eventCount > 65535) {
    eventCount = 0;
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

private int readEventCount() throws IOException {
  int eventCount = in.readInt();
  in.seek(in.getFilePointer() - 4);

  in.order(!in.isLittleEndian());
  int reversedCount = in.readInt();
  in.order(!in.isLittleEndian());

  return eventCount < 0
    ? reversedCount
    : (int) Math.min(eventCount, reversedCount);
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
  int series, long offset, MetadataStore store)
  throws FormatException, IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  resetScanInformationCounters();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = removeNonAcquiredBlocks(blocks);

  validateAndPopulateBlocks(blocks, nonAcquiredBlocks, store, series);

  for (SubBlock block : nonAcquiredBlocks) {
    populateMetadataStore(block, store, series);
  }
}

private void resetScanInformationCounters() {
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

  while (in.getFilePointer() < in.length() - 12) {
    if (in.getFilePointer() < 0) {
      break;
    }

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

private List<SubBlock> removeNonAcquiredBlocks(List<SubBlock> blocks) {
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();
  SubBlock[] snapshot = blocks.toArray(new SubBlock[blocks.size()]);

  for (SubBlock block : snapshot) {
    block.addToHashtable();
    if (!block.acquire) {
      nonAcquired.add(block);
      blocks.remove(block);
    }
  }
  return nonAcquired;
}

private void validateAndPopulateBlocks(
  List<SubBlock> blocks, List<SubBlock> nonAcquired,
  MetadataStore store, int series) throws FormatException
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);
    validateBlock(blocks, i, block, nonAcquired);

    if (block.acquire) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void validateBlock(
  List<SubBlock> blocks, int index, SubBlock block,
  List<SubBlock> nonAcquired)
{
  if (block instanceof IlluminationChannel &&
    index < blocks.size() - 1)
  {
    SubBlock next = blocks.get(index + 1);
    if (!(next instanceof DataChannel) &&
      !(next instanceof IlluminationChannel))
    {
      ((IlluminationChannel) block).wavelength = null;
    }
  }
  else if (block instanceof DetectionChannel && index > 0) {
    SubBlock previous = blocks.get(index - 1);
    if (!(previous instanceof Track) &&
      !(previous instanceof DetectionChannel))
    {
      block.acquire = false;
      nonAcquired.add(block);
    }
  }
}

private void populateFinalMetadata(MetadataStore store, int series) {
  if (!hasFullMetadata()) {
    return;
  }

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
      store.setChannelName(
        channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(MetadataStore store, int series) {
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
  int timestampIndex = 0;
  for (int i = 0; i < series; i++) {
    timestampIndex += core.get(i).sizeT;
  }
  return timestampIndex;
}

private double getFirstTimestamp(int timestampIndex) {
  if (!timestamps.isEmpty() && timestampIndex < timestamps.size()) {
    return timestamps.get(timestampIndex).doubleValue();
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

  double timestamp =
    timestamps.get(timestampIndex + timepoint).doubleValue();
  store.setPlaneDeltaT(
    new Time(timestamp - firstTimestamp, UNITS.SECOND), series, plane);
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
  Length value = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(value, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(value, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(value, series, plane);
}

private static final class LsmOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}