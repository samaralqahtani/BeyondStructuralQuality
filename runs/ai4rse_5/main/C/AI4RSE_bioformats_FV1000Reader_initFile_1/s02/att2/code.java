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
  String path = getDatasetPath(oifName, mappedOIF);
  oifName = resolveOifCase(oifName);

  initializeAxisMetadata();

  IniList oif = getIniFile(oifName);
  parseSaveInfo(oif, path);
  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseCommonAxisMetadata(oif);
  parseReferenceImageMetadata(oif);
  parseLaserMetadata(oif);
  parseExtendedOifMetadata(oif);

  LOGGER.info("Initializing helper readers");

  initializePreviewSeries();

  CoreMetadata primary = core.get(0);
  primary.imageCount = filenames.size();
  tiffs = new ArrayList<String>(getImageCount());

  thumbReader = new BMPReader();
  prepareThumbnail(path);

  LOGGER.info("Reading additional metadata");

  PtyMetadata ptyMetadata =
    readPtyMetadata(path, mappedOIF, primary);
  addPtyGlobalMetadata(ptyMetadata);

  if (tiffs.size() != getImageCount()) {
    primary.imageCount = tiffs.size();
  }

  initializeUsedFiles(
    id, oifName, ptyMetadata.tiffPath, mappedOIF);

  LOGGER.info("Populating metadata");

  calculateCoreMetadata(primary);
  initializeThumbnail();
  initializeLookupTable();
  initializeIfds();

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

private String resolveOifName(String id)
  throws FormatException, IOException
{
  if (isOIB) {
    return mapOIBFiles();
  }

  if (!checkSuffix(id, OIF_SUFFIX)) {
    currentId = findOIFFile(id);
    initFile(currentId);
  }
  return currentId;
}

private String getDatasetPath(String oifName, boolean mappedOIF) {
  String oifPath =
    new Location(oifName).getAbsoluteFile().getAbsolutePath();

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

private String resolveOifCase(String oifName)
  throws FormatException
{
  RandomAccessInputStream stream = null;
  try {
    stream = getFile(oifName);
    return oifName;
  }
  catch (IOException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
  finally {
    if (stream != null) {
      try {
        stream.close();
      }
      catch (IOException e) {
        LOGGER.debug("Could not close OIF file", e);
      }
    }
  }
}

private void initializeAxisMetadata() {
  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];
}

private void parseSaveInfo(IniList oif, String path) {
  IniTable saveInfo = oif.getTable("ProfileSaveInfo");
  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  String[] keys =
    saveInfo.keySet().toArray(new String[saveInfo.size()]);
  for (String key : keys) {
    String value =
      sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isDataFileEntry(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiFileEntry(key, value)) {
      addRoiFileEntry(key, value);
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
    else if (key.indexOf("Thumb") >= 0) {
      if (thumbId == null) {
        thumbId = value.trim();
      }
    }
    else if (key.startsWith("LutFileName")) {
      lutNames.add(path + value);
    }
    else if (isPreviewName(value)) {
      addPreviewEntry(key, value, path, sortedPreviews);
    }
  }

  previewNames.addAll(sortedPreviews.values());
}

private boolean isDataFileEntry(String key, String value) {
  return key.startsWith("IniFileName") &&
    key.indexOf("Thumb") < 0 && !isPreviewName(value);
}

private boolean isRoiFileEntry(String key, String value) {
  return key.startsWith("RoiFileName") &&
    key.indexOf("Thumb") < 0 && !isPreviewName(value);
}

private void addRoiFileEntry(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Invalid ROI file index: {}", key, e);
  }
}

private void addPreviewEntry(
  String key,
  String value,
  String path,
  SortedMap<Integer, String> sortedPreviews)
{
  String previewName = path + value.trim();
  RandomAccessInputStream stream = null;

  try {
    stream = getFile(previewName);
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
  catch (FormatException e) {
    LOGGER.debug("Preview file not found", e);
  }
  catch (IOException e) {
    LOGGER.debug("Preview file not found", e);
  }
  finally {
    if (stream != null) {
      try {
        stream.close();
      }
      catch (IOException e) {
        LOGGER.debug("Could not close preview file", e);
      }
    }
  }
}

private void parseCommonAxisMetadata(IniList oif) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    IniTable parameters =
      oif.getTable("Axis " + i + " Parameters Common");

    code[i] = parameters.get("AxisCode");
    size[i] = parameters.get("MaxSize");

    double end =
      DataTools.parseDouble(parameters.get("EndPosition"));
    double start =
      DataTools.parseDouble(parameters.get("StartPosition"));
    pixelSize[i] = end - start;
  }
}

private void parseReferenceImageMetadata(IniList oif) {
  IniTable parameters =
    oif.getTable("Reference Image Parameter");

  imageDepth =
    Integer.parseInt(parameters.get("ImageDepth"));
  pixelSizeX = parameters.get("WidthConvertValue");
  pixelSizeY = parameters.get("HeightConvertValue");

  String bitCounts = parameters.get("ValidBitCounts");
  if (bitCounts != null) {
    validBits = Integer.parseInt(bitCounts);
  }
}

private void parseLaserMetadata(IniList oif) {
  int index = 0;
  IniTable laser =
    oif.getTable("Laser " + index + " Parameters");

  while (laser != null) {
    if ("1".equals(laser.get("Laser Enable"))) {
      wavelengths.add(
        DataTools.parseDouble(laser.get("LaserWavelength")));
    }

    creationDate = laser.get("ImageCaputreDate");
    if (creationDate == null) {
      creationDate = laser.get("ImageCaptureDate");
    }

    index++;
    laser = oif.getTable("Laser " + index + " Parameters");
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
  return getMetadataOptions().getMetadataLevel() !=
    MetadataLevel.MINIMUM;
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
      DataTools.parseDouble(
        parameters.get("EmissionWavelength"));
    channel.excitationFilter =
      channel.getFilter(parameters.get("ExcitationDM Name"));
    channel.exWave =
      DataTools.parseDouble(
        parameters.get("ExcitationWavelength"));

    channels.add(channel);

    index++;
    parameters =
      oif.getTable("GUI Channel " + index + " Parameters");
  }
}

private void parseIlluminations(IniList oif) {
  int index = 1;
  IniTable parameters =
    oif.getTable("Channel " + index + " Parameters");

  while (parameters != null) {
    illuminations.add(
      normalizeIllumination(parameters.get("LightType")));

    index++;
    parameters =
      oif.getTable("Channel " + index + " Parameters");
  }
}

private String normalizeIllumination(String value) {
  if (value == null) {
    return null;
  }

  String normalized = value.toLowerCase();
  if (normalized.indexOf("fluorescence") >= 0) {
    return "Epifluorescence";
  }
  if (normalized.indexOf("transmitted") >= 0) {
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
    RandomAccessInputStream stream = getFile(previewName);
    try {
      IFDList previewIfds =
        new TiffParser(stream).getMainIFDs();
      previewMetadata.imageCount += previewIfds.size();

      if (firstIfd == null && !previewIfds.isEmpty()) {
        firstIfd = previewIfds.get(0);
      }
    }
    finally {
      stream.close();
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

  int bits = firstIfd.getBitsPerSample()[0];
  while (bits % 8 != 0) {
    bits++;
  }

  previewMetadata.pixelType =
    FormatTools.pixelTypeFromBytes(bits / 8, false, false);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private void prepareThumbnail(String path) {
  if (thumbId == null) {
    return;
  }

  thumbId = replaceExtension(thumbId, "pty", "bmp");
  thumbId = sanitizeFile(thumbId, path);
}

private PtyMetadata readPtyMetadata(
  String path,
  boolean mappedOIF,
  CoreMetadata primary)
  throws FormatException, IOException
{
  PtyMetadata result = new PtyMetadata();
  primary.dimensionOrder = "XY";

  int fileIndex = 0;
  int imageIndex = 0;

  while (imageIndex < getImageCount()) {
    String file = filenames.get(fileIndex);
    while (file == null) {
      fileIndex++;
      file = filenames.get(fileIndex);
    }

    file = sanitizeFile(file, path);
    result.tiffPath = getParentPath(file);

    PtyLocation location =
      resolvePtyLocation(file, result.tiffPath, mappedOIF);
    result.tiffPath = location.tiffPath;

    if (location.directTiff != null) {
      tiffs.add(imageIndex, location.directTiff);
    }
    else {
      IniList pty = getIniFile(location.file);
      addTiffFromPty(pty, result.tiffPath, imageIndex);
      planes.add(parsePlaneMetadata(pty, primary));
      parseAcquisitionMetadata(pty, primary);

      if (hasExtendedMetadata()) {
        collectPtyMetadata(pty, imageIndex, result);
      }
    }

    fileIndex++;
    imageIndex++;
  }

  return result;
}

private String getParentPath(String file) {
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
    "Could not find .pty file ({}); guessing at the " +
    "corresponding TIFF file.", file);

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

private void addTiffFromPty(
  IniList pty,
  String tiffPath,
  int imageIndex)
{
  IniTable fileInfo = pty.getTable("File Info");
  String dataName = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(dataName)) {
    return;
  }

  while (dataName.indexOf("GST") >= 0) {
    dataName = removeGST(dataName);
  }

  String file;
  if (isOIB) {
    file = tiffPath + File.separator + dataName;
  }
  else {
    file = new Location(tiffPath, dataName).getAbsolutePath();
  }

  file = replaceExtension(file, "pty", "tif");
  tiffs.add(imageIndex, file);
}

private PlaneData parsePlaneMetadata(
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
  CoreMetadata metadata,
  int dimension,
  boolean varying)
{
  if (!varying) {
    return;
  }

  if (dimension == 2) {
    appendDimension(metadata, 'C');
  }
  else if (dimension == 3) {
    appendDimension(metadata, 'Z');
  }
  else if (dimension == 4) {
    appendDimension(metadata, 'T');
  }
}

private void appendDimension(
  CoreMetadata metadata,
  char dimension)
{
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
    plane.positionZ = new Length(
      Double.valueOf(axis.get("AbsPositionValue")),
      UNITS.REFERENCEFRAME);
  }
  else if (dimension == 4) {
    plane.deltaT =
      Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
  }
  else if (dimension == 7) {
    plane.positionX =
      parseOptionalPosition(axis.get("AbsPositionValueX"));
    plane.positionY =
      parseOptionalPosition(axis.get("AbsPositionValueY"));
  }
}

private Length parseOptionalPosition(String value) {
  if (value == null) {
    return null;
  }

  try {
    return new Length(
      Double.valueOf(value), UNITS.REFERENCEFRAME);
  }
  catch (NumberFormatException e) {
    return null;
  }
}

private void parseAcquisitionMetadata(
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

  String bitCounts = acquisition.get("ValidBitCounts");
  if (bitCounts != null) {
    primary.bitsPerPixel = Integer.parseInt(bitCounts);
  }
}

private void collectPtyMetadata(
  IniList pty,
  int imageIndex,
  PtyMetadata result)
{
  for (IniTable table : pty) {
    String[] keys =
      table.keySet().toArray(new String[table.size()]);

    for (String key : keys) {
      result.values.put(
        imageMetadataKey(imageIndex, key), table.get(key));

      if (!result.baseKeys.contains(key)) {
        result.baseKeys.add(key);
      }
    }
  }
}

private String imageMetadataKey(int imageIndex, String key) {
  return "Image " + imageIndex + " : " + key;
}

private void addPtyGlobalMetadata(PtyMetadata ptyMetadata) {
  for (String key : ptyMetadata.baseKeys) {
    if ("DataName".equals(key) ||
        key.indexOf("FileName") >= 0)
    {
      break;
    }

    String first =
      ptyMetadata.values.get(imageMetadataKey(0, key));

    if (isCommonPtyValue(key, first, ptyMetadata.values)) {
      addGlobalMeta(key, first);
    }
    else {
      addPerImagePtyMetadata(key, ptyMetadata.values);
    }
  }
}

private boolean isCommonPtyValue(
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

private void addPerImagePtyMetadata(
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

  String[] entries;
  if (mappedOIF) {
    entries =
      Location.getIdMap().keySet().toArray(new String[0]);
  }
  else {
    entries = directory.list(true);
  }

  for (String entry : entries) {
    if (mappedOIF) {
      usedFiles.add(entry);
    }
    else {
      addUsedFile(tiffPath, entry);
    }
  }
}

private void addUsedFile(String directory, String entry) {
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

private void calculateCoreMetadata(CoreMetadata primary) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    int axisSize = Integer.parseInt(size[i]);
    if (pixelSize[i] == null) {
      pixelSize[i] = 1.0;
    }

    applyAxisMetadata(
      primary, code[i], axisSize, pixelSize[i]);
  }

  applyDefaultDimensions(primary);
  reconcileDimensions(primary);
  completeDimensionOrder(primary);

  primary.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void applyAxisMetadata(
  CoreMetadata metadata,
  String axisCode,
  int axisSize,
  double axisRange)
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
  }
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
  pixelSizeZ =
    Math.abs((axisRange / (getSizeZ() - 1)) / 1000);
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
  pixelSizeT =
    Math.abs((axisRange / (getSizeT() - 1)) / 1000);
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

private void reconcileDimensions(CoreMetadata metadata) {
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
  if (getSizeC() > 1 &&
      getSizeZ() == 1 &&
      getSizeT() == 1)
  {
    appendDimension(metadata, 'C');
  }

  appendDimension(metadata, 'Z');
  appendDimension(metadata, 'C');
  appendDimension(metadata, 'T');
}

private void initializeThumbnail() {
  RandomAccessInputStream thumbnail = null;

  try {
    thumbnail = getFile(thumbId);
    byte[] bytes = new byte[(int) thumbnail.length()];
    thumbnail.read(bytes);
    thumbnail.close();
    thumbnail = null;

    Location.mapFile(
      "thumbnail.bmp", new ByteArrayHandle(bytes));

    try {
      thumbReader.setId("thumbnail.bmp");
      for (int i = 0; i < getSeriesCount(); i++) {
        core.get(i).thumbSizeX = thumbReader.getSizeX();
        core.get(i).thumbSizeY = thumbReader.getSizeY();
      }
    }
    finally {
      thumbReader.close();
      Location.mapFile("thumbnail.bmp", null);
    }
  }
  catch (IOException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
  catch (FormatException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
  finally {
    if (thumbnail != null) {
      try {
        thumbnail.close();
      }
      catch (IOException e) {
        LOGGER.debug("Could not close thumbnail", e);
      }
    }
  }
}

private void initializeLookupTable() {
  lut = new short[getSizeC()][3][65536];
  int count = (int) Math.min(getSizeC(), lutNames.size());

  for (int channel = 0; channel < count; channel++) {
    try {
      readLookupTable(channel, lutNames.get(channel));
    }
    catch (IOException e) {
      LOGGER.debug("Could not read LUT", e);
      lut = null;
      return;
    }
    catch (FormatException e) {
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
  RandomAccessInputStream stream = getFile(file);

  try {
    stream.seek(stream.length() - buffer.length);
    stream.read(buffer);
  }
  finally {
    stream.close();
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

private void initializeIfds()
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
    TiffParser parser = new TiffParser(stream);
    ifds.add(parser.getMainIFDs());
  }
  finally {
    stream.close();
  }
}

private void normalizeCreationDate() {
  if (creationDate == null) {
    return;
  }

  creationDate = creationDate.replaceAll("'", "");
  creationDate =
    DateTools.formatDate(creationDate, DATE_FORMAT);
}

private void populateImageMetadata(MetadataStore store) {
  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageName(
      "Series " + (series + 1), series);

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