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
  PathInfo paths = createPathInfo(oifName, mappedOIF);
  oifName = normalizeOifName(oifName);

  initializeDimensionArrays();

  IniList oif = getIniFile(oifName);
  parseSaveInfo(oif, paths.dataPath);

  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseCommonAxisParameters(oif);
  parseReferenceImageParameters(oif);
  parseLaserParameters(oif);

  if (hasFullMetadata()) {
    parseChannelParameters(oif);
    metadata.putAll(oif.flattenIntoHashMap());
  }

  LOGGER.info("Initializing helper readers");

  initializePreviewMetadata();
  CoreMetadata primary = core.get(0);
  primary.imageCount = filenames.size();
  tiffs = new ArrayList<String>(getImageCount());

  initializeThumbnailReader(paths.dataPath);

  LOGGER.info("Reading additional metadata");

  PtyMetadata ptyMetadata =
    readPtyMetadata(paths.dataPath, mappedOIF, primary);
  addPtyGlobalMetadata(ptyMetadata.values, ptyMetadata.baseKeys);

  if (tiffs.size() != getImageCount()) {
    primary.imageCount = tiffs.size();
  }

  buildUsedFiles(id, oifName, ptyMetadata.tiffPath, mappedOIF);

  LOGGER.info("Populating metadata");

  calculateCoreDimensions(primary);
  initializeThumbnailMetadata();
  initializeLookupTable();
  initializeTiffMetadata();

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  normalizeCreationDate();
  populateImageMetadata(store);

  if (hasFullMetadata()) {
    populateMetadataStore(store, paths.dataPath);
  }
}

private void initializeMetadataCollections() {
  wavelengths = new ArrayList<Double>();
  illuminations = new ArrayList<String>();
  channels = new ArrayList<ChannelData>();
  planes = new ArrayList<PlaneData>();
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

private PathInfo createPathInfo(String oifName, boolean mappedOIF) {
  String oifPath =
    new Location(oifName).getAbsoluteFile().getAbsolutePath();

  if (mappedOIF) {
    oifPath =
      oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
  }

  String dataPath = isOIB ? "" :
    oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);

  return new PathInfo(dataPath);
}

private String normalizeOifName(String oifName)
  throws FormatException
{
  try (RandomAccessInputStream stream = getFile(oifName)) {
    return oifName;
  }
  catch (IOException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
}

private void initializeDimensionArrays() {
  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];
}

private void parseSaveInfo(IniList oif, String path)
  throws FormatException, IOException
{
  previewNames = new ArrayList<String>();
  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  IniTable saveInfo = oif.getTable("ProfileSaveInfo");
  String[] keys =
    saveInfo.keySet().toArray(new String[saveInfo.size()]);

  for (String key : keys) {
    String value = sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isImageFileEntry(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiFileEntry(key, value)) {
      addRoiFilename(key, value);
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
    else if (key.indexOf("Thumb") != -1) {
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

private boolean isImageFileEntry(String key, String value) {
  return key.startsWith("IniFileName") &&
    key.indexOf("Thumb") == -1 &&
    !isPreviewName(value);
}

private boolean isRoiFileEntry(String key, String value) {
  return key.startsWith("RoiFileName") &&
    key.indexOf("Thumb") == -1 &&
    !isPreviewName(value);
}

private void addRoiFilename(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    // Ignore malformed ROI indexes.
  }
}

private void addPreviewFile(
  String key,
  String value,
  String path,
  SortedMap<Integer, String> sortedPreviews)
{
  String previewName = path + value.trim();

  try (RandomAccessInputStream stream = getFile(previewName)) {
    if (stream == null) {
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

private void parseCommonAxisParameters(IniList oif) {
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
  int index = 0;
  IniTable laser = oif.getTable("Laser " + index + " Parameters");

  while (laser != null) {
    if ("1".equals(laser.get("Laser Enable"))) {
      wavelengths.add(
        DataTools.parseDouble(laser.get("LaserWavelength")));
    }

    creationDate = laser.get("ImageCaputreDate");
    if (creationDate == null) {
      creationDate = laser.get("ImageCaptureDate");
    }

    laser = oif.getTable(
      "Laser " + (++index) + " Parameters");
  }
}

private boolean hasFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void parseChannelParameters(IniList oif) {
  parseGuiChannels(oif);
  parseIlluminations(oif);
}

private void parseGuiChannels(IniList oif) {
  int index = 1;
  IniTable parameters =
    oif.getTable("GUI Channel " + index + " Parameters");

  while (parameters != null) {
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
    parameters = oif.getTable(
      "GUI Channel " + (++index) + " Parameters");
  }
}

private void parseIlluminations(IniList oif) {
  int index = 1;
  IniTable parameters =
    oif.getTable("Channel " + index + " Parameters");

  while (parameters != null) {
    illuminations.add(
      normalizeIllumination(parameters.get("LightType")));
    parameters = oif.getTable(
      "Channel " + (++index) + " Parameters");
  }
}

private String normalizeIllumination(String illumination) {
  if (illumination == null) {
    return null;
  }

  String normalized = illumination.toLowerCase();
  if (normalized.indexOf("fluorescence") != -1) {
    return "Epifluorescence";
  }
  if (normalized.indexOf("transmitted") != -1) {
    return "Transmitted";
  }
  return null;
}

private void initializePreviewMetadata()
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
  IFDList previewIfds = null;

  for (String previewName : previewNames) {
    try (RandomAccessInputStream preview = getFile(previewName)) {
      TiffParser parser = new TiffParser(preview);
      previewIfds = parser.getMainIFDs();
    }
    previewMetadata.imageCount += previewIfds.size();
  }

  IFD firstIfd = previewIfds.get(0);
  previewMetadata.sizeX = (int) firstIfd.getImageWidth();
  previewMetadata.sizeY = (int) firstIfd.getImageLength();
  previewMetadata.sizeZ = 1;
  previewMetadata.sizeT = 1;
  previewMetadata.sizeC = previewMetadata.imageCount;
  previewMetadata.rgb = false;

  int bits = firstIfd.getBitsPerSample()[0];
  while (bits % 8 != 0) {
    bits++;
  }

  previewMetadata.pixelType =
    FormatTools.pixelTypeFromBytes(bits / 8, false, false);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private void initializeThumbnailReader(String path) {
  thumbReader = new BMPReader();

  if (thumbId != null) {
    thumbId = replaceExtension(thumbId, "pty", "bmp");
    thumbId = sanitizeFile(thumbId, path);
  }
}

private PtyMetadata readPtyMetadata(
  String path,
  boolean mappedOIF,
  CoreMetadata metadata)
  throws FormatException, IOException
{
  PtyMetadata result = new PtyMetadata();
  metadata.dimensionOrder = "XY";

  for (int fileIndex = 0, imageIndex = 0;
       imageIndex < getImageCount();
       fileIndex++, imageIndex++)
  {
    String file = filenames.get(fileIndex);
    while (file == null) {
      file = filenames.get(++fileIndex);
    }

    file = sanitizeFile(file, path);
    result.tiffPath = getTiffPath(file);

    PtyFile ptyFile = resolvePtyFile(
      file, result.tiffPath, mappedOIF);

    result.tiffPath = ptyFile.tiffPath;
    if (ptyFile.directTiff != null) {
      tiffs.add(imageIndex, ptyFile.directTiff);
      continue;
    }

    IniList pty = getIniFile(ptyFile.path);
    addTiffFile(pty, result.tiffPath, imageIndex);

    PlaneData plane = parsePlaneData(pty, metadata);
    metadata.bitsPerPixel = validBits;
    planes.add(plane);

    parseAcquisitionParameters(pty, metadata);

    if (hasFullMetadata()) {
      collectPtyMetadata(
        pty, imageIndex, result.values, result.baseKeys);
    }
  }

  return result;
}

private String getTiffPath(String file) {
  int separator = file.lastIndexOf(File.separator);
  return separator == -1 ? file : file.substring(0, separator);
}

private PtyFile resolvePtyFile(
  String file,
  String tiffPath,
  boolean mappedOIF)
{
  Location ptyFile = new Location(file);

  if (isOIB) {
    return new PtyFile(file, tiffPath, null);
  }

  if (ptyFile.exists()) {
    return new PtyFile(
      ptyFile.getAbsolutePath(), tiffPath, null);
  }

  LOGGER.warn(
    "Could not find .pty file ({}); guessing at the corresponding TIFF file.",
    file);

  String tiff = replaceExtension(file, "pty", "tif");
  Location tiffFile = new Location(tiff);

  if (tiffFile.exists()) {
    return new PtyFile(
      file, tiffPath, tiffFile.getAbsolutePath());
  }

  if (tiffFile.getParentFile().exists()) {
    return new PtyFile(file, tiffPath, null);
  }

  String realOifName = new Location(currentId).getName();
  String basePath = tiffFile.getParentFile().getParent();

  if (mappedOIF) {
    String mappedPath =
      basePath + File.separator + realOifName + ".files";
    Location mappedPty =
      new Location(mappedPath, ptyFile.getName());
    return new PtyFile(
      mappedPty.getAbsolutePath(), mappedPath, null);
  }

  Location directory =
    new Location(basePath, realOifName + ".files");
  Location relocatedPty =
    new Location(directory, ptyFile.getName());

  return new PtyFile(
    relocatedPty.getAbsolutePath(),
    directory.getAbsolutePath(),
    null);
}

private void addTiffFile(
  IniList pty,
  String tiffPath,
  int imageIndex)
{
  IniTable fileInfo = pty.getTable("File Info");
  String file = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(file)) {
    return;
  }

  while (file.indexOf("GST") != -1) {
    file = removeGST(file);
  }

  if (isOIB) {
    file = tiffPath + File.separator + file;
  }
  else {
    file = new Location(tiffPath, file).getAbsolutePath();
  }

  tiffs.add(
    imageIndex, replaceExtension(file, "pty", "tif"));
}

private PlaneData parsePlaneData(
  IniList pty,
  CoreMetadata metadata)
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

    boolean addAxis =
      Integer.parseInt(axis.get("Number")) > 1;
    parsePlaneAxis(dimension, axis, addAxis, metadata, plane);
  }

  return plane;
}

private void parsePlaneAxis(
  int dimension,
  IniTable axis,
  boolean addAxis,
  CoreMetadata metadata,
  PlaneData plane)
{
  if (dimension == 2) {
    appendDimension(metadata, 'C', addAxis);
  }
  else if (dimension == 3) {
    appendDimension(metadata, 'Z', addAxis);
    plane.positionZ = referenceFrameLength(
      axis.get("AbsPositionValue"));
  }
  else if (dimension == 4) {
    appendDimension(metadata, 'T', addAxis);
    plane.deltaT =
      Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
  }
  else if (dimension == 7) {
    plane.positionX =
      optionalReferenceFrameLength(
        axis.get("AbsPositionValueX"));
    plane.positionY =
      optionalReferenceFrameLength(
        axis.get("AbsPositionValueY"));
  }
}

private void appendDimension(
  CoreMetadata metadata,
  char dimension,
  boolean enabled)
{
  if (enabled &&
      getDimensionOrder().indexOf(dimension) == -1)
  {
    metadata.dimensionOrder += dimension;
  }
}

private Length referenceFrameLength(String value) {
  return new Length(Double.valueOf(value), UNITS.REFERENCEFRAME);
}

private Length optionalReferenceFrameLength(String value) {
  if (value == null) {
    return null;
  }

  try {
    return referenceFrameLength(value);
  }
  catch (NumberFormatException e) {
    return null;
  }
}

private void parseAcquisitionParameters(
  IniList pty,
  CoreMetadata metadata)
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
    metadata.bitsPerPixel =
      Integer.parseInt(validBitCounts);
  }
}

private void collectPtyMetadata(
  IniList pty,
  int imageIndex,
  Map<String, String> values,
  List<String> baseKeys)
{
  for (IniTable table : pty) {
    String[] keys =
      table.keySet().toArray(new String[table.size()]);

    for (String key : keys) {
      values.put(
        imageMetadataKey(imageIndex, key), table.get(key));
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
    if ("DataName".equals(key) ||
        key.indexOf("FileName") >= 0)
    {
      break;
    }

    String first = values.get(imageMetadataKey(0, key));
    if (hasEqualValuesForAllImages(key, first, values)) {
      addGlobalMeta(key, first);
    }
    else {
      for (int image = 0; image < getImageCount(); image++) {
        String metadataKey = imageMetadataKey(image, key);
        addGlobalMeta(metadataKey, values.get(metadataKey));
      }
    }
  }
}

private boolean hasEqualValuesForAllImages(
  String key,
  String first,
  Map<String, String> values)
{
  for (int image = 1; image < getImageCount(); image++) {
    if (!first.equals(values.get(imageMetadataKey(image, key)))) {
      return false;
    }
  }
  return true;
}

private void buildUsedFiles(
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

  String[] files = mappedOIF ?
    Location.getIdMap().keySet().toArray(new String[0]) :
    directory.list(true);

  for (String file : files) {
    if (mappedOIF) {
      usedFiles.add(file);
      continue;
    }

    String path =
      new Location(tiffPath, file).getAbsolutePath();
    if (isAssociatedFile(path)) {
      usedFiles.add(path);
    }
  }
}

private boolean isAssociatedFile(String path) {
  String lowerCase = path.toLowerCase();
  return lowerCase.endsWith(".tif") ||
    lowerCase.endsWith(".pty") ||
    lowerCase.endsWith(".roi") ||
    lowerCase.endsWith(".lut") ||
    lowerCase.endsWith(".bmp");
}

private void calculateCoreDimensions(CoreMetadata metadata) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    int axisSize = Integer.parseInt(size[i]);
    if (pixelSize[i] == null) {
      pixelSize[i] = 1.0;
    }
    applyAxisSize(metadata, code[i], axisSize, pixelSize[i]);
  }

  setDefaultDimensions(metadata);
  reconcileImageCount(metadata);
  completeDimensionOrder(metadata);

  metadata.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void applyAxisSize(
  CoreMetadata metadata,
  String axisCode,
  int axisSize,
  double extent)
{
  if ("X".equals(axisCode)) {
    metadata.sizeX = axisSize;
  }
  else if ("Y".equals(axisCode) && axisSize > 1) {
    metadata.sizeY = axisSize;
  }
  else if ("Z".equals(axisCode)) {
    applyZAxis(metadata, axisSize, extent);
  }
  else if ("T".equals(axisCode)) {
    applyTAxis(metadata, axisSize, extent);
  }
  else if (axisSize > 0) {
    if (getSizeC() == 0) {
      metadata.sizeC = axisSize;
    }
    else {
      metadata.sizeC *= axisSize;
    }
  }
}

private void applyZAxis(
  CoreMetadata metadata,
  int axisSize,
  double extent)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeZ = axisSize;
  pixelSizeZ =
    Math.abs((extent / (getSizeZ() - 1)) / 1000);
}

private void applyTAxis(
  CoreMetadata metadata,
  int axisSize,
  double extent)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeT = axisSize;
  pixelSizeT =
    Math.abs((extent / (getSizeT() - 1)) / 1000);
}

private void setDefaultDimensions(CoreMetadata metadata) {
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
    difference /= getSizeC();

    if (getSizeT() > 1 && getSizeZ() == 1) {
      metadata.sizeT -= difference;
    }
    else if (getSizeZ() > 1 && getSizeT() == 1) {
      metadata.sizeZ -= difference;
    }
  }
  else {
    metadata.imageCount += difference;
  }
}

private void completeDimensionOrder(CoreMetadata metadata) {
  if (getSizeC() > 1 &&
      getSizeZ() == 1 &&
      getSizeT() == 1)
  {
    appendMissingDimension(metadata, 'C');
  }

  appendMissingDimension(metadata, 'Z');
  appendMissingDimension(metadata, 'C');
  appendMissingDimension(metadata, 'T');
}

private void appendMissingDimension(
  CoreMetadata metadata,
  char dimension)
{
  if (getDimensionOrder().indexOf(dimension) == -1) {
    metadata.dimensionOrder += dimension;
  }
}

private void initializeThumbnailMetadata() {
  try (RandomAccessInputStream thumbnail = getFile(thumbId)) {
    byte[] bytes = new byte[(int) thumbnail.length()];
    thumbnail.read(bytes);

    Location.mapFile(
      "thumbnail.bmp", new ByteArrayHandle(bytes));
    try {
      thumbReader.setId("thumbnail.bmp");
      for (int series = 0;
           series < getSeriesCount();
           series++)
      {
        core.get(series).thumbSizeX = thumbReader.getSizeX();
        core.get(series).thumbSizeY = thumbReader.getSizeY();
      }
      thumbReader.close();
    }
    finally {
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

private void initializeTiffMetadata()
  throws FormatException, IOException
{
  for (int series = 0;
       series < getSeriesCount();
       series++)
  {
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
    TiffParser parser = new TiffParser(stream);
    ifds.add(parser.getMainIFDs());
  }
  finally {
    stream.close();
  }
}

private void normalizeCreationDate() {
  if (creationDate != null) {
    creationDate = creationDate.replaceAll("'", "");
    creationDate =
      DateTools.formatDate(creationDate, DATE_FORMAT);
  }
}

private void populateImageMetadata(MetadataStore store) {
  for (int series = 0;
       series < getSeriesCount();
       series++)
  {
    store.setImageName("Series " + (series + 1), series);

    if (creationDate != null) {
      store.setImageAcquisitionDate(
        new Timestamp(creationDate), series);
    }
  }
}

private static final class PathInfo {
  private final String dataPath;

  private PathInfo(String dataPath) {
    this.dataPath = dataPath;
  }
}

private static final class PtyFile {
  private final String path;
  private final String tiffPath;
  private final String directTiff;

  private PtyFile(
    String path,
    String tiffPath,
    String directTiff)
  {
    this.path = path;
    this.tiffPath = tiffPath;
    this.directTiff = directTiff;
  }
}

private static final class PtyMetadata {
  private final Map<String, String> values =
    new HashMap<String, String>();
  private final List<String> baseKeys =
    new ArrayList<String>();
  private String tiffPath;
}