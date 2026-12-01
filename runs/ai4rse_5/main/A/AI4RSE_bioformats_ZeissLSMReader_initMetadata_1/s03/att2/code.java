protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata ms = core.get(series);

  reopenSeriesStream(series);
  initializeCoreMetadata(ifd, ifds, ms);

  LOGGER.info("Reading LSM metadata for series #{}", series);

  MetadataStore store = makeFilterMetadata();
  linkImageAndInstrument(store, series);
  String imageName = createImageName(series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    readCoreLsmMetadata(ras, ms);
    normalizeDimensions(ms, ifds.size());

    LsmOffsets offsets = readLsmOffsets(ras, series, store);
    configureChannelsAndModuloDimensions(ras, ms, series, store);

    if (hasExtendedMetadata()) {
      readReferencedMetadata(offsets, series, store);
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

private void reopenSeriesStream(int series) throws IOException {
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

  // A missing SampleFormat tag commonly causes 32-bit float data to appear
  // as unsigned integer data in LSM files.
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
  String instrumentID = MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readCoreLsmMetadata(
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
{
  ras.seek(16);
  ms.sizeZ = ras.readInt();
  ras.skipBytes(4);
  ms.sizeT = ras.readInt();

  addSeriesMeta("DataType", getDataTypeDescription(ras.readInt()));

  if (hasExtendedMetadata()) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  applyScanType(ras.readShort(), ms);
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

  pixelSizeX = toMicrometers(ras.readDouble());
  pixelSizeY = toMicrometers(ras.readDouble());
  pixelSizeZ = toMicrometers(ras.readDouble());

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = toMicrometers(ras.readDouble());
  originY = toMicrometers(ras.readDouble());
  originZ = toMicrometers(ras.readDouble());

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double toMicrometers(double meters) {
  return meters * 1000000;
}

private void applyScanType(int scanType, CoreMetadata ms) {
  String description;
  String dimensionOrder;

  switch (scanType) {
    case 1:
      description = "z scan (x-z plane)";
      dimensionOrder = "XYZCT";
      break;
    case 2:
      description = "line scan";
      dimensionOrder = "XYZCT";
      break;
    case 3:
      description = "time series x-y";
      dimensionOrder = "XYTCZ";
      break;
    case 4:
      description = "time series x-z";
      dimensionOrder = "XYZTC";
      break;
    case 5:
      description = "time series 'Mean of ROIs'";
      dimensionOrder = "XYTCZ";
      break;
    case 6:
      description = "time series x-y-z";
      dimensionOrder = "XYZTC";
      break;
    case 7:
      description = "spline scan";
      dimensionOrder = "XYCTZ";
      break;
    case 8:
      description = "spline scan x-z";
      dimensionOrder = "XYCZT";
      break;
    case 9:
      description = "time series spline plane x-z";
      dimensionOrder = "XYTCZ";
      break;
    case 10:
      description = "point mode";
      dimensionOrder = "XYZCT";
      break;
    case 0:
    default:
      description = "x-y-z scan";
      dimensionOrder = "XYZCT";
      break;
  }

  addSeriesMeta("ScanType", description);
  ms.dimensionOrder = dimensionOrder;
}

private void normalizeDimensions(CoreMetadata ms, int ifdCount) {
  ms.indexed = lut != null && lut[getSeries()] != null;
  if (ms.indexed) {
    ms.rgb = false;
  }
  if (getSizeC() == 0) {
    ms.sizeC = 1;
  }

  if (isRGB()) {
    ms.dimensionOrder = ms.dimensionOrder.replace("C", "");
    ms.dimensionOrder = ms.dimensionOrder.replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  ms.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    ms.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(ms, ifdCount);

  if (getSizeZ() == 0) {
    ms.sizeZ = getImageCount();
  }
  if (getSizeT() == 0) {
    ms.sizeT = getImageCount() / getSizeZ();
  }

  channelColor = new Color[getSizeC()];
}

private void reconcileImageCount(CoreMetadata ms, int ifdCount) {
  if (getImageCount() == ifdCount) {
    return;
  }

  int difference = getImageCount() - ifdCount;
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

private LsmOffsets readLsmOffsets(
  RandomAccessInputStream ras, int series, MetadataStore store)
  throws IOException
{
  LsmOffsets offsets = new LsmOffsets();

  if (!hasExtendedMetadata()) {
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

private void configureChannelsAndModuloDimensions(
  RandomAccessInputStream ras,
  CoreMetadata ms,
  int series,
  MetadataStore store) throws IOException
{
  if (getSizeC() > 1) {
    if (!splitPlanes) {
      splitPlanes = isRGB();
    }
    ms.rgb = false;
    if (splitPlanes) {
      ms.imageCount *= getSizeC();
    }
  }

  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  applyModuloDimensions(ms);

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    String channelID =
      MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(channelID, series, channel);
  }
}

private void applyModuloDimensions(CoreMetadata ms) {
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

private void readReferencedMetadata(
  LsmOffsets offsets, int series, MetadataStore store)
  throws FormatException, IOException
{
  readPositionOffsets(offsets);

  if (offsets.applicationTag != 0) {
    in.seek(offsets.applicationTag);
    parseApplicationTags();
  }

  if (offsets.channelColors != 0) {
    readChannelColorsAndNames(offsets.channelColors, series);
  }

  if (offsets.timeStamp != 0) {
    readTimestamps(offsets.timeStamp);
  }

  if (offsets.eventList != 0) {
    readEvents(offsets.eventList);
  }

  if (offsets.scanInformation != 0) {
    readScanInformation(offsets.scanInformation, series, store);
  }
}

private void readPositionOffsets(LsmOffsets offsets) throws IOException {
  // The LSM 6.0 structure contains 16 integers before tilePositionOffset.
  in.skipBytes(52);
  offsets.tilePosition = in.readInt();
  in.skipBytes(36);
  offsets.position = in.readInt();

  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);

  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }

  if (offsets.position != 0) {
    readPositions(offsets.position);
  }
  if (offsets.tilePosition != 0) {
    readTilePositions(offsets.tilePosition);
  }
}

private void readPositions(long positionOffset) throws IOException {
  in.seek(positionOffset);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double x = originX + toMicrometers(in.readDouble());
    double y = originY + toMicrometers(in.readDouble());
    double z = originZ + toMicrometers(in.readDouble());

    xCoordinates.add(x);
    yCoordinates.add(y);
    zCoordinates.add(z);
    addPositionMetadata(x, y, z);
  }
}

private void readTilePositions(long tilePositionOffset) throws IOException {
  in.seek(tilePositionOffset);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double x = originX + toMicrometers(in.readDouble());
    double y = originY + toMicrometers(in.readDouble());
    double z = originZ + toMicrometers(in.readDouble());

    x = mergeCoordinate(xCoordinates, i, x);
    y = mergeCoordinate(yCoordinates, i, y);
    z = mergeCoordinate(zCoordinates, i, z);

    addPositionMetadata(x, y, z);
  }
}

private double mergeCoordinate(
  List<Double> coordinates, int index, double coordinate)
{
  if (coordinates.size() > index) {
    coordinate += coordinates.get(index);
    coordinates.set(index, coordinate);
  }
  else if (coordinates.size() == index) {
    coordinates.add(coordinate);
  }
  return coordinate;
}

private void addPositionMetadata(double x, double y, double z) {
  addGlobalMetaList("X position for position", x);
  addGlobalMetaList("Y position for position", y);
  addGlobalMetaList("Z position for position", z);
}

private void readChannelColorsAndNames(long offset, int series)
  throws IOException
{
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
    int green = (encodedColor & 0xff00) >> 8;
    int blue = (encodedColor & 0xff0000) >> 16;

    if (red == 0 && green == 0 && blue == 0) {
      Color fallback = getFallbackChannelColor(channel);
      red = fallback.getRed();
      green = fallback.getGreen();
      blue = fallback.getBlue();
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(series, channel, red, green, blue);
  }
}

private Color getFallbackChannelColor(int channel) {
  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    return channelColor[channel - 1];
  }
  return new Color(255, 255, 255, 255);
}

private void populateChannelLut(
  int series, int channel, int red, int green, int blue)
{
  for (int value = 0; value < 256; value++) {
    lut[series][channel * 3][value] =
      (byte) ((red / 255.0) * value);
    lut[series][channel * 3 + 1][value] =
      (byte) ((green / 255.0) * value);
    lut[series][channel * 3 + 2][value] =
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
  return value.substring(0, end);
}

private void readTimestamps(long offset) throws IOException {
  in.seek(offset + 4);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double timestamp = in.readDouble();
    addSeriesMetaList("TimeStamp", timestamp);
    timestamps.add(timestamp);
  }
}

private void readEvents(long offset) throws IOException {
  in.seek(offset + 4);
  int eventCount = readSafeEventCount();

  for (int i = 0; i < eventCount; i++) {
    if (in.getFilePointer() + 16 > in.length()) {
      break;
    }
    if (!readEvent()) {
      break;
    }
  }
}

private int readSafeEventCount() throws IOException {
  int eventCount = in.readInt();
  in.seek(in.getFilePointer() - 4);

  in.order(!in.isLittleEndian());
  int swappedEventCount = in.readInt();
  in.order(!in.isLittleEndian());

  eventCount = eventCount < 0 ?
    swappedEventCount : (int) Math.min(eventCount, swappedEventCount);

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
  long offset, int series, MetadataStore store)
  throws FormatException, IOException
{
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

private List<SubBlock> filterAcquiredBlocks(List<SubBlock> blocks)
  throws FormatException, IOException
{
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();
  List<SubBlock> acquired = new ArrayList<SubBlock>();

  for (SubBlock block : blocks) {
    block.addToHashtable();
    if (block.acquire) {
      acquired.add(block);
    }
    else {
      nonAcquired.add(block);
    }
  }

  blocks.clear();
  blocks.addAll(acquired);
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
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp = getFirstTimestamp(stampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTimestamp(
      store, series, plane, zct[2], stampIndex, firstStamp);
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
  if (!timestamps.isEmpty() && stampIndex < timestamps.size()) {
    return timestamps.get(stampIndex).doubleValue();
  }
  return 0;
}

private void populatePlaneTimestamp(
  MetadataStore store,
  int series,
  int plane,
  int timeIndex,
  int stampIndex,
  double firstStamp)
{
  if (getSizeT() <= 1 ||
    timeIndex >= timestamps.size() - stampIndex)
  {
    return;
  }

  double timestamp =
    timestamps.get(stampIndex + timeIndex).doubleValue();
  store.setPlaneDeltaT(
    new Time(timestamp - firstStamp, UNITS.SECOND), series, plane);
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

private boolean hasExtendedMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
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