protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  parser.setCommentDelimiter(null);
  isOIB = checkSuffix(id, OIB_SUFFIX);
  if (isOIB) {
    initPOIService();
  }

  boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
  initializeMetadataCollections();

  String oifName = resolveOifName(id);
  String path = resolveDatasetPath(oifName, mappedOIF);
  oifName = normalizeOifCase(oifName);

  initializeAxisArrays();

  IniList oif = getIniFile(oifName);
  parseSaveInfo(oif, path);

  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseCommonAxes(oif);
  parseReferenceImageParameters(oif);
  parseLaserParameters(oif);
  parseExtendedOifMetadata(oif);

  LOGGER.info("Initializing helper readers");

  initializePreviewSeries();
  CoreMetadata primary = core.get(0);
  primary.imageCount = filenames.size();

  tiffs = new ArrayList<String>(getImageCount());
  thumbReader = new BMPReader();
  sanitizeThumbnail(path);

  LOGGER.info("Reading additional metadata");

  PtyMetadata ptyMetadata =
    readPtyFiles(path, mappedOIF, primary);

  addPtyGlobalMetadata(ptyMetadata.values, ptyMetadata.baseKeys);

  if (tiffs.size() != getImageCount()) {
    primary.imageCount = tiffs.size();
  }

  initializeUsedFiles(id, oifName, ptyMetadata.tiffPath, mappedOIF);

  LOGGER.info("Populating metadata");

  calculateCoreDimensions(primary);
  initializeThumbnail();
  initializeLookupTable();
  initializeTiffIfds();

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  normalizeCreationDate();
  populateImageMetadata(store);

  if (hasExtendedMetadata()) {
    populateMetadataStore(store, path);
  }
}

private void initializeMetadataCollections() {
  wavelengths = new ArrayList<Double>();
  illuminations = new ArrayList<String>();
  channels = new ArrayList<ChannelData>();
  planes = new ArrayList<PlaneData>();
  previewNames = new ArrayList<String>();
}

private String resolveOifName(String id) throws FormatException, IOException {
  if (isOIB) {
    return mapOIBFiles();
  }

  if (!checkSuffix(id, OIF_SUFFIX)) {
    currentId = findOIFFile(id);
    initFile(currentId);
  }
  return currentId;
}

private String resolveDatasetPath(String oifName, boolean mappedOIF) {
  String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
  if (mappedOIF) {
    int separator = oifName.lastIndexOf(File.separator);
    oifPath = oifName.substring(0, separator + 1);
  }

  if (isOIB) {
    return "";
  }

  int separator = oifPath.lastIndexOf(File.separator);
  return oifPath.substring(0, separator + 1);
}

private String normalizeOifCase(String oifName) throws FormatException {
  try (RandomAccessInputStream stream = getFile(oifName)) {
    return oifName;
  }
  catch (IOException e) {
    return replaceExtension(oifName, "oif", "OIF");
  }
}

private void initializeAxisArrays() {
  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];
}

private void parseSaveInfo(IniList oif, String path)
  throws FormatException, IOException
{
  IniTable saveInfo = oif.getTable("ProfileSaveInfo");
  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  for (String key : saveInfo.keySet()) {
    String value = sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isDataFileName(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiFileName(key, value)) {
      addRoiFileName(key, value);
    }
    else if ("PtyFileNameS".equals(key)) {
      ptyStart = value;
    }
    else if ("PtyFileNameE".equals(key)) {
      ptyEnd = value;
    }
    else if ("PtyFileNameT2".equals(key)) {
      ptyPattern = value;
    }
    else if (key.contains("Thumb")) {
      if (thumbId == null) {
        thumbId = value.trim();
      }
    }
    else if (key.startsWith("LutFileName")) {
      lutNames.add(path + value);
    }
    else if (isPreviewName(value)) {
      addPreviewFile(key, value, path, sortedPreviews);
    }
  }

  previewNames.addAll(sortedPreviews.values());
}

private boolean isDataFileName(String key, String value) {
  return key.startsWith("IniFileName") &&
    !key.contains("Thumb") &&
    !isPreviewName(value);
}

private boolean isRoiFileName(String key, String value) {
  return key.startsWith("RoiFileName") &&
    !key.contains("Thumb") &&
    !isPreviewName(value);
}

private void addRoiFileName(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Invalid ROI file index in key {}", key, e);
  }
}

private void addPreviewFile(
  String key,
  String value,
  String path,
  SortedMap<Integer, String> sortedPreviews)
{
  String previewName = path + value.trim();

  try (RandomAccessInputStream ignored = getFile(previewName)) {
    if (ignored == null) {
      return;
    }

    Integer previewIndex = getPreviewNameIndex(key);
    if (previewIndex == null) {
      previewNames.add(previewName);
    }
    else {
      sortedPreviews.put(previewIndex, previewName);
    }
  }
  catch (FormatException | IOException e) {
    LOGGER.debug("Preview file not found", e);
  }
}

private void parseCommonAxes(IniList oif) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    IniTable parameters =
      oif.getTable("Axis " + i + " Parameters Common");

    code[i] = parameters.get("AxisCode");
    size[i] = parameters.get("MaxSize");

    double end = DataTools.parseDouble(parameters.get("EndPosition"));
    double start = DataTools.parseDouble(parameters.get("StartPosition"));
    pixelSize[i] = end - start;
  }
}

private void parseReferenceImageParameters(IniList oif) {
  IniTable parameters = oif.getTable("Reference Image Parameter");

  imageDepth = Integer.parseInt(parameters.get("ImageDepth"));
  pixelSizeX = parameters.get("WidthConvertValue");
  pixelSizeY = parameters.get("HeightConvertValue");

  String validBitCounts = parameters.get("ValidBitCounts");
  if (validBitCounts != null) {
    validBits = Integer.parseInt(validBitCounts);
  }
}

private void parseLaserParameters(IniList oif) {
  for (int index = 0; ; index++) {
    IniTable laser =
      oif.getTable("Laser " + index + " Parameters");
    if (laser == null) {
      return;
    }

    if ("1".equals(laser.get("Laser Enable"))) {
      wavelengths.add(
        DataTools.parseDouble(laser.get("LaserWavelength")));
    }

    creationDate = laser.get("ImageCaputreDate");
    if (creationDate == null) {
      creationDate = laser.get("ImageCaptureDate");
    }
  }
}

private void parseExtendedOifMetadata(IniList oif) {
  if (!hasExtendedMetadata()) {
    return;
  }

  parseGuiChannels(oif);
  parseIlluminations(oif);

  HashMap<String, String> iniMap = oif.flattenIntoHashMap();
  metadata.putAll(iniMap);
}

private boolean hasExtendedMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void parseGuiChannels(IniList oif) {
  for (int index = 1; ; index++) {
    IniTable parameters =
      oif.getTable("GUI Channel " + index + " Parameters");
    if (parameters == null) {
      return;
    }

    ChannelData channel = new ChannelData();
    channel.gain =
      DataTools.parseDouble(parameters.get("AnalogPMTGain"));
    channel.voltage =
      DataTools.parseDouble(parameters.get("AnalogPMTVoltage"));
    channel.barrierFilter =
      channel.getFilter(parameters.get("BF Name"));
    channel.active =
      Integer.parseInt(parameters.get("CH Activate")) != 0;
    channel.name = parameters.get("CH Name");
    channel.dyeName = parameters.get("DyeName");
    channel.emissionFilter =
      channel.getFilter(parameters.get("EmissionDM Name"));
    channel.emWave =
      DataTools.parseDouble(parameters.get("EmissionWavelength"));
    channel.excitationFilter =
      channel.getFilter(parameters.get("ExcitationDM Name"));
    channel.exWave =
      DataTools.parseDouble(parameters.get("ExcitationWavelength"));

    channels.add(channel);
  }
}

private void parseIlluminations(IniList oif) {
  for (int index = 1; ; index++) {
    IniTable parameters =
      oif.getTable("Channel " + index + " Parameters");
    if (parameters == null) {
      return;
    }

    illuminations.add(
      normalizeIllumination(parameters.get("LightType")));
  }
}

private String normalizeIllumination(String illumination) {
  if (illumination == null) {
    return null;
  }

  String normalized = illumination.toLowerCase();
  if (normalized.contains("fluorescence")) {
    return "Epifluorescence";
  }
  if (normalized.contains("transmitted")) {
    return "Transmitted";
  }
  return null;
}

private void initializePreviewSeries()
  throws FormatException, IOException
{
  List<String> validPreviews = new ArrayList<String>();
  for (String previewName : previewNames) {
    String tiffName =
      replaceExtension(previewName, "pty", "tif");
    if (tiffName.endsWith(".tif")) {
      validPreviews.add(tiffName);
    }
  }
  previewNames = validPreviews;

  if (previewNames.isEmpty()) {
    return;
  }

  core.clear();
  core.add(new CoreMetadata());
  core.add(new CoreMetadata());

  CoreMetadata previewMetadata = core.get(1);
  IFD firstIfd = null;

  for (String previewName : previewNames) {
    try (RandomAccessInputStream preview = getFile(previewName)) {
      IFDList previewIfds =
        new TiffParser(preview).getMainIFDs();
      previewMetadata.imageCount += previewIfds.size();

      if (firstIfd == null && !previewIfds.isEmpty()) {
        firstIfd = previewIfds.get(0);
      }
    }
  }

  if (firstIfd == null) {
    return;
  }

  previewMetadata.sizeX = (int) firstIfd.getImageWidth();
  previewMetadata.sizeY = (int) firstIfd.getImageLength();
  previewMetadata.sizeZ = 1;
  previewMetadata.sizeT = 1;
  previewMetadata.sizeC = previewMetadata.imageCount;
  previewMetadata.rgb = false;
  previewMetadata.pixelType =
    FormatTools.pixelTypeFromBytes(
      bytesPerSample(firstIfd), false, false);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private int bytesPerSample(IFD ifd) throws FormatException {
  int bits = ifd.getBitsPerSample()[0];
  return (bits + 7) / 8;
}

private void sanitizeThumbnail(String path) {
  if (thumbId != null) {
    thumbId = replaceExtension(thumbId, "pty", "bmp");
    thumbId = sanitizeFile(thumbId, path);
  }
}

private PtyMetadata readPtyFiles(
  String path,
  boolean mappedOIF,
  CoreMetadata primary)
  throws FormatException, IOException
{
  PtyMetadata result = new PtyMetadata();
  primary.dimensionOrder = "XY";

  for (int fileIndex = 0, imageIndex = 0;
       imageIndex < getImageCount();
       fileIndex++, imageIndex++)
  {
    String file = nextPtyFile(fileIndex);
    while (file == null) {
      file = nextPtyFile(++fileIndex);
    }

    file = sanitizeFile(file, path);
    result.tiffPath = extractTiffPath(file);

    PtyLocation location =
      resolvePtyLocation(file, result.tiffPath, mappedOIF);
    file = location.file;
    result.tiffPath = location.tiffPath;

    if (location.directTiff != null) {
      tiffs.add(imageIndex, location.directTiff);
      continue;
    }

    IniList pty = getIniFile(file);
    addTiffFile(pty, result.tiffPath, imageIndex);

    PlaneData plane = parsePlaneData(pty, primary);
    planes.add(plane);

    parseAcquisitionParameters(pty, primary);

    if (hasExtendedMetadata()) {
      collectPtyMetadata(
        pty, imageIndex, result.values, result.baseKeys);
    }
  }

  return result;
}

private String nextPtyFile(int index) {
  return filenames.get(index);
}

private String extractTiffPath(String file) {
  int separator = file.lastIndexOf(File.separator);
  return separator < 0 ? file : file.substring(0, separator);
}

private PtyLocation resolvePtyLocation(
  String file,
  String tiffPath,
  boolean mappedOIF)
{
  Location ptyFile = new Location(file);

  if (isOIB) {
    return new PtyLocation(file, tiffPath, null);
  }

  if (ptyFile.exists()) {
    return new PtyLocation(
      ptyFile.getAbsolutePath(), tiffPath, null);
  }

  LOGGER.warn(
    "Could not find .pty file ({}); guessing at the corresponding TIFF file.",
    file);

  Location tiffFile =
    new Location(replaceExtension(file, "pty", "tif"));
  if (tiffFile.exists()) {
    return new PtyLocation(
      file, tiffPath, tiffFile.getAbsolutePath());
  }

  Location parent = tiffFile.getParentFile();
  if (parent == null || parent.exists()) {
    return new PtyLocation(file, tiffPath, null);
  }

  String realOifName = new Location(currentId).getName();
  String basePath = parent.getParent();

  if (mappedOIF) {
    String mappedPath =
      basePath + File.separator + realOifName + ".files";
    Location mappedPty =
      new Location(mappedPath, ptyFile.getName());
    return new PtyLocation(
      mappedPty.getAbsolutePath(), mappedPath, null);
  }

  Location dataDirectory =
    new Location(basePath, realOifName + ".files");
  Location relocatedPty =
    new Location(dataDirectory, ptyFile.getName());

  return new PtyLocation(
    relocatedPty.getAbsolutePath(),
    dataDirectory.getAbsolutePath(),
    null);
}

private void addTiffFile(
  IniList pty,
  String tiffPath,
  int imageIndex)
{
  IniTable fileInfo = pty.getTable("File Info");
  String dataName = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(dataName)) {
    return;
  }

  while (dataName.contains("GST")) {
    dataName = removeGST(dataName);
  }

  String file = isOIB
    ? tiffPath + File.separator + dataName
    : new Location(tiffPath, dataName).getAbsolutePath();

  tiffs.add(
    imageIndex, replaceExtension(file, "pty", "tif"));
}

private PlaneData parsePlaneData(
  IniList pty,
  CoreMetadata primary)
{
  PlaneData plane = new PlaneData();

  for (int dimension = 0;
       dimension < NUM_DIMENSIONS;
       dimension++)
  {
    IniTable axis =
      pty.getTable("Axis " + dimension + " Parameters");
    if (axis == null) {
      break;
    }

    boolean varying =
      Integer.parseInt(axis.get("Number")) > 1;
    updateDimensionOrder(primary, dimension, varying);
    updatePlanePosition(plane, axis, dimension);
  }

  primary.bitsPerPixel = validBits;
  return plane;
}

private void updateDimensionOrder(
  CoreMetadata primary,
  int dimension,
  boolean varying)
{
  if (!varying) {
    return;
  }

  if (dimension == 2) {
    appendDimension(primary, 'C');
  }
  else if (dimension == 3) {
    appendDimension(primary, 'Z');
  }
  else if (dimension == 4) {
    appendDimension(primary, 'T');
  }
}

private void appendDimension(CoreMetadata metadata, char dimension) {
  if (metadata.dimensionOrder.indexOf(dimension) < 0) {
    metadata.dimensionOrder += dimension;
  }
}

private void updatePlanePosition(
  PlaneData plane,
  IniTable axis,
  int dimension)
{
  if (dimension == 3) {
    plane.positionZ = referenceLength(
      axis.get("AbsPositionValue"));
  }
  else if (dimension == 4) {
    plane.deltaT =
      Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
  }
  else if (dimension == 7) {
    plane.positionX =
      optionalReferenceLength(axis.get("AbsPositionValueX"));
    plane.positionY =
      optionalReferenceLength(axis.get("AbsPositionValueY"));
  }
}

private Length referenceLength(String value) {
  return new Length(
    Double.valueOf(value), UNITS.REFERENCEFRAME);
}

private Length optionalReferenceLength(String value) {
  if (value == null) {
    return null;
  }

  try {
    return referenceLength(value);
  }
  catch (NumberFormatException e) {
    return null;
  }
}

private void parseAcquisitionParameters(
  IniList pty,
  CoreMetadata primary)
{
  IniTable acquisition =
    pty.getTable("Acquisition Parameters Common");
  if (acquisition == null) {
    return;
  }

  magnification = acquisition.get("Magnification");
  lensNA = acquisition.get("ObjectiveLens NAValue");
  objectiveName = acquisition.get("ObjectiveLens Name");
  workingDistance = acquisition.get("ObjectiveLens WDValue");
  pinholeSize = acquisition.get("PinholeDiameter");

  String validBitCounts = acquisition.get("ValidBitCounts");
  if (validBitCounts != null) {
    primary.bitsPerPixel = Integer.parseInt(validBitCounts);
  }
}

private void collectPtyMetadata(
  IniList pty,
  int imageIndex,
  Map<String, String> values,
  List<String> baseKeys)
{
  for (IniTable table : pty) {
    for (String key : table.keySet()) {
      values.put(
        imageMetadataKey(imageIndex, key),
        table.get(key));

      if (!baseKeys.contains(key)) {
        baseKeys.add(key);
      }
    }
  }
}

private String imageMetadataKey(int imageIndex, String key) {
  return "Image " + imageIndex + " : " + key;
}

private void addPtyGlobalMetadata(
  Map<String, String> values,
  List<String> baseKeys)
{
  for (String key : baseKeys) {
    if ("DataName".equals(key) || key.contains("FileName")) {
      break;
    }

    String first = values.get(imageMetadataKey(0, key));
    if (isSameForAllImages(key, first, values)) {
      addGlobalMeta(key, first);
    }
    else {
      addPerImageMetadata(key, values);
    }
  }
}

private boolean isSameForAllImages(
  String key,
  String first,
  Map<String, String> values)
{
  for (int image = 1; image < getImageCount(); image++) {
    String value = values.get(imageMetadataKey(image, key));
    if (first == null ? value != null : !first.equals(value)) {
      return false;
    }
  }
  return true;
}

private void addPerImageMetadata(
  String key,
  Map<String, String> values)
{
  for (int image = 0; image < getImageCount(); image++) {
    String metadataKey = imageMetadataKey(image, key);
    addGlobalMeta(metadataKey, values.get(metadataKey));
  }
}

private void initializeUsedFiles(
  String id,
  String oifName,
  String tiffPath,
  boolean mappedOIF)
  throws FormatException
{
  usedFiles = new ArrayList<String>();

  if (tiffPath == null) {
    return;
  }

  usedFiles.add(isOIB ? id : oifName);
  if (isOIB) {
    return;
  }

  Location directory = new Location(tiffPath);
  if (!mappedOIF && !directory.exists()) {
    throw new FormatException(
      "Required directory " + tiffPath + " was not found.");
  }

  String[] entries = mappedOIF
    ? Location.getIdMap().keySet().toArray(new String[0])
    : directory.list(true);

  for (String entry : entries) {
    if (mappedOIF) {
      usedFiles.add(entry);
    }
    else {
      addSupportedUsedFile(tiffPath, entry);
    }
  }
}

private void addSupportedUsedFile(String directory, String entry) {
  String path =
    new Location(directory, entry).getAbsolutePath();
  String lowerPath = path.toLowerCase();

  if (lowerPath.endsWith(".tif") ||
      lowerPath.endsWith(".pty") ||
      lowerPath.endsWith(".roi") ||
      lowerPath.endsWith(".lut") ||
      lowerPath.endsWith(".bmp"))
  {
    usedFiles.add(path);
  }
}

private void calculateCoreDimensions(CoreMetadata primary) {
  int realChannels = 0;

  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    int axisSize = Integer.parseInt(size[i]);
    if (pixelSize[i] == null) {
      pixelSize[i] = 1.0;
    }

    realChannels =
      applyAxis(primary, code[i], axisSize, pixelSize[i], realChannels);
  }

  applyDefaultDimensions(primary);
  reconcileImageCount(primary);
  completeDimensionOrder(primary);

  primary.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private int applyAxis(
  CoreMetadata metadata,
  String axisCode,
  int axisSize,
  double axisRange,
  int realChannels)
{
  if ("X".equals(axisCode)) {
    metadata.sizeX = axisSize;
  }
  else if ("Y".equals(axisCode) && axisSize > 1) {
    metadata.sizeY = axisSize;
  }
  else if ("Z".equals(axisCode)) {
    applyZAxis(metadata, axisSize, axisRange);
  }
  else if ("T".equals(axisCode)) {
    applyTAxis(metadata, axisSize, axisRange);
  }
  else if (axisSize > 0) {
    applyChannelAxis(metadata, axisSize);
    if ("C".equals(axisCode)) {
      realChannels = axisSize;
    }
  }

  return realChannels;
}

private void applyZAxis(
  CoreMetadata metadata,
  int axisSize,
  double axisRange)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeZ = axisSize;
  if (getSizeZ() > 1) {
    pixelSizeZ =
      Math.abs((axisRange / (getSizeZ() - 1)) / 1000);
  }
}

private void applyTAxis(
  CoreMetadata metadata,
  int axisSize,
  double axisRange)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeT = axisSize;
  if (getSizeT() > 1) {
    pixelSizeT =
      Math.abs((axisRange / (getSizeT() - 1)) / 1000);
  }
}

private void applyChannelAxis(
  CoreMetadata metadata,
  int axisSize)
{
  if (getSizeC() == 0) {
    metadata.sizeC = axisSize;
  }
  else {
    metadata.sizeC *= axisSize;
  }
}

private void applyDefaultDimensions(CoreMetadata metadata) {
  if (getSizeZ() == 0) {
    metadata.sizeZ = 1;
  }
  if (getSizeC() == 0) {
    metadata.sizeC = 1;
  }
  if (getSizeT() == 0) {
    metadata.sizeT = 1;
  }
}

private void reconcileImageCount(CoreMetadata metadata) {
  if (getImageCount() == getSizeC() && getSizeY() == 1) {
    metadata.imageCount *= getSizeZ() * getSizeT();
  }
  else if (getImageCount() == getSizeC()) {
    metadata.sizeZ = 1;
    metadata.sizeT = 1;
  }

  int expected =
    getSizeZ() * getSizeT() * getSizeC();
  if (expected == getImageCount()) {
    return;
  }

  int difference = expected - getImageCount();
  if (difference == previewNames.size() || difference < 0) {
    adjustZTDimensions(metadata, difference / getSizeC());
  }
  else {
    metadata.imageCount += difference;
  }
}

private void adjustZTDimensions(
  CoreMetadata metadata,
  int difference)
{
  if (getSizeT() > 1 && getSizeZ() == 1) {
    metadata.sizeT -= difference;
  }
  else if (getSizeZ() > 1 && getSizeT() == 1) {
    metadata.sizeZ -= difference;
  }
}

private void completeDimensionOrder(CoreMetadata metadata) {
  if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
    appendDimension(metadata, 'C');
  }

  appendDimension(metadata, 'Z');
  appendDimension(metadata, 'C');
  appendDimension(metadata, 'T');
}

private void initializeThumbnail() {
  try (RandomAccessInputStream thumbnail = getFile(thumbId)) {
    byte[] bytes = new byte[(int) thumbnail.length()];
    thumbnail.read(bytes);

    Location.mapFile("thumbnail.bmp", new ByteArrayHandle(bytes));
    try {
      thumbReader.setId("thumbnail.bmp");
      for (CoreMetadata metadata : core) {
        metadata.thumbSizeX = thumbReader.getSizeX();
        metadata.thumbSizeY = thumbReader.getSizeY();
      }
    }
    finally {
      thumbReader.close();
      Location.mapFile("thumbnail.bmp", null);
    }
  }
  catch (IOException | FormatException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
}

private void initializeLookupTable() {
  lut = new short[getSizeC()][3][65536];
  int count = (int) Math.min(getSizeC(), lutNames.size());

  for (int channel = 0; channel < count; channel++) {
    try {
      readLookupTable(channel, lutNames.get(channel));
    }
    catch (IOException | FormatException e) {
      LOGGER.debug("Could not read LUT", e);
      lut = null;
      return;
    }
  }
}

private void readLookupTable(int channel, String file)
  throws FormatException, IOException
{
  byte[] buffer = new byte[65536 * 4];

  try (RandomAccessInputStream stream = getFile(file)) {
    stream.seek(stream.length() - buffer.length);
    stream.read(buffer);
  }

  for (int offset = 0; offset < buffer.length; offset += 4) {
    int index = offset / 4;
    lut[channel][0][index] =
      (short) ((buffer[offset + 2] & 0xff) * 257);
    lut[channel][1][index] =
      (short) ((buffer[offset + 1] & 0xff) * 257);
    lut[channel][2][index] =
      (short) ((buffer[offset] & 0xff) * 257);
  }
}

private void initializeTiffIfds()
  throws FormatException, IOException
{
  for (int series = 0; series < getSeriesCount(); series++) {
    CoreMetadata metadata = core.get(series);
    metadata.rgb = false;
    metadata.littleEndian = true;
    metadata.interleaved = false;
    metadata.metadataComplete = true;
    metadata.indexed = lut != null;
    metadata.falseColor = true;

    List<String> files =
      series == 0 ? tiffs : previewNames;
    for (String file : files) {
      addIfds(file);
    }
  }
}

private void addIfds(String file)
  throws FormatException, IOException
{
  RandomAccessInputStream stream = getFile(file);
  if (stream == null) {
    ifds.add(null);
    return;
  }

  try {
    ifds.add(new TiffParser(stream).getMainIFDs());
  }
  finally {
    stream.close();
  }
}

private void normalizeCreationDate() {
  if (creationDate == null) {
    return;
  }

  creationDate = creationDate.replace("'", "");
  creationDate =
    DateTools.formatDate(creationDate, DATE_FORMAT);
}

private void populateImageMetadata(MetadataStore store) {
  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageName("Series " + (series + 1), series);
    if (creationDate != null) {
      store.setImageAcquisitionDate(
        new Timestamp(creationDate), series);
    }
  }
}

private static final class PtyMetadata {
  private final Map<String, String> values =
    new HashMap<String, String>();
  private final List<String> baseKeys =
    new ArrayList<String>();
  private String tiffPath;
}

private static final class PtyLocation {
  private final String file;
  private final String tiffPath;
  private final String directTiff;

  private PtyLocation(
    String file,
    String tiffPath,
    String directTiff)
  {
    this.file = file;
    this.tiffPath = tiffPath;
    this.directTiff = directTiff;
  }
}