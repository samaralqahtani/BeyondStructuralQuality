protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  reopenLSMStream(series);

  CoreMetadata metadata = initializeCoreMetadata(series, ifd, ifds);
  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);
  linkImageToInstrument(store, series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    MetadataOffsets offsets =
      readCoreLSMMetadata(ras, metadata, ifds.size(), store, series);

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

private void reopenLSMStream(int series) throws IOException {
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

private void linkImageToInstrument(MetadataStore store, int series) {
  int instrument = getEffectiveSeries(series);
  String instrumentID =
    MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private MetadataOffsets readCoreLSMMetadata(
  RandomAccessInputStream ras,
  CoreMetadata metadata,
  int ifdCount,
  MetadataStore store,
  int series) throws IOException
{
  readDimensionsAndDataType(ras, metadata);

  if (hasExtendedMetadata()) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, metadata);
  normalizeDimensions(metadata, ifdCount);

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

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  int scanType = ras.readShort();
  addSeriesMeta("ScanType", getScanTypeDescription(scanType));
  metadata.dimensionOrder = getScanDimensionOrder(scanType);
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

private String getScanDimensionOrder(int scanType) {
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

  offsets.overlays[0] = ras.readInt();
  offsets.overlays[1] = ras.readInt();
  offsets.overlays[2] = ras.readInt();
  offsets.channelColors = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformation = ras.readInt();
  offsets.applicationTags = ras.readInt();
  offsets.timestamps = ras.readInt();
  offsets.events = ras.readInt();
  offsets.overlays[3] = ras.readInt();
  offsets.overlays[4] = ras.readInt();

  ras.skipBytes(4);
  addSeriesMeta("DisplayAspectX", ras.readDouble());
  addSeriesMeta("DisplayAspectY", ras.readDouble());
  addSeriesMeta("DisplayAspectZ", ras.readDouble());
  addSeriesMeta("DisplayAspectTime", ras.readDouble());

  offsets.overlays[5] = ras.readInt();
  offsets.overlays[6] = ras.readInt();
  offsets.overlays[7] = ras.readInt();
  offsets.overlays[8] = ras.readInt();

  readOverlays(store, series, offsets.overlays);

  addSeriesMeta("ToolbarFlags", ras.readInt());
  ras.readInt();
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

  readPositionData(positionOffset, false);
  readPositionData(tilePositionOffset, true);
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

private void readPositionData(int offset, boolean tileData)
  throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int count = in.readInt();

  for (int index = 0; index < count; index++) {
    double x = originX + toMicrometers(in.readDouble());
    double y = originY + toMicrometers(in.readDouble());
    double z = originZ + toMicrometers(in.readDouble());

    if (tileData) {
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

    channelColor[channel] = new Color(red, green, blue, 255);
    populateLookupTable(series, channel, red, green, blue);
  }
}

private void populateLookupTable(
  int series, int channel, int red, int green, int blue)
{
  int base = channel * 3;

  for (int value = 0; value < 256; value++) {
    lut[series][base][value] =
      (byte) ((red / 255.0) * value);
    lut[series][base + 1][value] =
      (byte) ((green / 255.0) * value);
    lut[series][base + 2][value] =
      (byte) ((blue / 255.0) * value);
  }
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
  int descriptionLength = size - 16;
  descriptionLength = Math.max(0, Math.min(descriptionLength, 65536));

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
  resetSubBlockIndices();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks =
    removeNonAcquiredBlocks(blocks);

  validateSubBlockSequence(blocks, nonAcquiredBlocks);
  populateAcquiredBlocks(blocks, store, series);
  populateNonAcquiredBlocks(nonAcquiredBlocks, store, series);
}

private void resetSubBlockIndices() {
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

  while (hasSubBlockHeader()) {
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

private boolean hasSubBlockHeader() throws IOException {
  long position = in.getFilePointer();
  return position >= 0 && position < in.length() - 12;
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

private List<SubBlock> removeNonAcquiredBlocks(
  List<SubBlock> blocks)
{
  List<SubBlock> acquired = new ArrayList<SubBlock>();
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();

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

private void validateSubBlockSequence(
  List<SubBlock> blocks, List<SubBlock> nonAcquired)
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);

    if (block instanceof IlluminationChannel) {
      validateIlluminationChannel(blocks, i);
    }
    else if (block instanceof DetectionChannel) {
      validateDetectionChannel(blocks, nonAcquired, i);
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
  List<SubBlock> nonAcquired,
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
    nonAcquired.add(block);
  }
}

private void populateAcquiredBlocks(
  List<SubBlock> blocks,
  MetadataStore store,
  int series) throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateNonAcquiredBlocks(
  List<SubBlock> blocks,
  MetadataStore store,
  int series) throws FormatException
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
  Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);
  Length sizeZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);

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

  for (int i = 0; i < series; i++) {
    timestampIndex += core.get(i).sizeT;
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

  store.setPlanePositionX(
    createPosition(xCoordinates.get(series)), series, plane);
  store.setPlanePositionY(
    createPosition(yCoordinates.get(series)), series, plane);
  store.setPlanePositionZ(
    createPosition(zCoordinates.get(series)), series, plane);
}

private Length createPosition(Double coordinate) {
  return coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
}

private boolean hasExtendedMetadata() {
  return getMetadataOptions().getMetadataLevel() !=
    MetadataLevel.MINIMUM;
}

private static final class MetadataOffsets {
  private final long[] overlays = new long[9];
  private long channelColors;
  private long timestamps;
  private long events;
  private long scanInformation;
  private long applicationTags;
}