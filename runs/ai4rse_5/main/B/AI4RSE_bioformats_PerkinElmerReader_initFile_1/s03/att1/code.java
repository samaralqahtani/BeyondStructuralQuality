protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
    return;
  }

  id = findHtmlCompanion(id);
  super.initFile(id);

  allFiles = new ArrayList<String>();

  Location workingDir = getWorkingDirectory(id);
  String workingDirPath = getWorkingDirectoryPath(workingDir);
  String[] directoryFiles = getDirectoryFiles(id, workingDir);

  LOGGER.info("Searching for all metadata companion files");

  Arrays.sort(directoryFiles);

  String baseName = getBaseName(id);
  String[] companionFiles = new String[7];
  List<PixelsFile> discoveredFiles = discoverFiles(
    directoryFiles, baseName, workingDirPath, companionFiles);

  files = discoveredFiles.toArray(new PixelsFile[discoveredFiles.size()]);
  extCount = countExtensions(files);

  CoreMetadata metadata = core.get(0);
  initializeImageCount(metadata);

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");

  String timFile = registerCompanion(workingDirPath, companionFiles[3]);
  String csvFile = registerCompanion(workingDirPath, companionFiles[4]);
  String zpoFile = registerCompanion(workingDirPath, companionFiles[5]);
  String htmFile = registerCompanion(workingDirPath, companionFiles[6]);

  registerCompanion(workingDirPath, companionFiles[0]);
  registerCompanion(workingDirPath, companionFiles[1]);
  registerCompanion(workingDirPath, companionFiles[2]);

  parseCompanionMetadata(timFile, csvFile, zpoFile);

  List<Double> exposureTimes = new ArrayList<Double>();
  List<Double> zPositions = new ArrayList<Double>();
  List<Double> emissionWavelengths = new ArrayList<Double>();
  List<Double> excitationWavelengths = new ArrayList<Double>();

  parseHtmlMetadata(
    htmFile, exposureTimes, zPositions,
    emissionWavelengths, excitationWavelengths);

  parseDimensions(metadata);

  LOGGER.info("Populating metadata");

  validateImageFiles();
  initializePixelMetadata(metadata);
  normalizeDimensions(metadata);
  populateMetadataStore(
    exposureTimes, zPositions, emissionWavelengths, excitationWavelengths);
}

private String findHtmlCompanion(String id) {
  LOGGER.info("Finding HTML companion file");

  if (checkSuffix(id, HTM_SUFFIX)) {
    return id;
  }

  Location parent = new Location(id).getAbsoluteFile().getParentFile();
  if (parent == null) {
    return id;
  }

  String[] children = parent.list();
  if (children == null) {
    return id;
  }

  for (String child : children) {
    if (checkSuffix(child, HTM_SUFFIX) && !child.startsWith(".")) {
      return new Location(parent.getAbsolutePath(), child).getAbsolutePath();
    }
  }
  return id;
}

private Location getWorkingDirectory(String id) {
  Location workingDir = new Location(id).getAbsoluteFile().getParentFile();
  return workingDir == null ? new Location(".") : workingDir;
}

private String getWorkingDirectoryPath(Location workingDir) {
  String path = workingDir.getPath();
  return path.isEmpty() ? path : path + File.separator;
}

private String[] getDirectoryFiles(String id, Location workingDir) {
  String[] directoryFiles = workingDir.list(true);
  if (!new Location(id).exists()) {
    directoryFiles = Location.getIdMap().keySet().toArray(new String[0]);
  }
  return directoryFiles == null ? new String[0] : directoryFiles;
}

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String base = dot < 0 ? id : id.substring(0, dot);
  int separator = base.lastIndexOf(File.separator);
  return base.substring(separator + 1);
}

private List<PixelsFile> discoverFiles(
  String[] directoryFiles, String baseName, String workingDirPath,
  String[] companionFiles)
{
  LOGGER.info("Finding image files");

  List<PixelsFile> discovered = new ArrayList<PixelsFile>();
  String prefix = null;

  for (String fileName : directoryFiles) {
    int dot = fileName.lastIndexOf('.');
    if (dot < 0) {
      continue;
    }

    String stem = fileName.substring(0, dot);
    if (!belongsToDataset(stem, baseName, prefix)) {
      continue;
    }

    prefix = stem;
    recordCompanionFile(fileName, companionFiles);

    PixelsFile pixelsFile = createPixelsFile(
      fileName, dot, workingDirPath, directoryFiles, discovered.size());
    if (pixelsFile != null) {
      discovered.add(pixelsFile);
    }
  }
  return discovered;
}

private boolean belongsToDataset(String stem, String baseName, String prefix) {
  return stem.startsWith(baseName) ||
    baseName.startsWith(stem) ||
    prefix != null && stem.startsWith(prefix);
}

private void recordCompanionFile(String fileName, String[] companionFiles) {
  companionFiles[0] = firstMatchingFile(
    companionFiles[0], fileName, CFG_SUFFIX);
  companionFiles[1] = firstMatchingFile(
    companionFiles[1], fileName, ANO_SUFFIX);
  companionFiles[2] = firstMatchingFile(
    companionFiles[2], fileName, REC_SUFFIX);
  companionFiles[3] = firstMatchingFile(
    companionFiles[3], fileName, TIM_SUFFIX);
  companionFiles[4] = firstMatchingFile(
    companionFiles[4], fileName, CSV_SUFFIX);
  companionFiles[5] = firstMatchingFile(
    companionFiles[5], fileName, ZPO_SUFFIX);
  companionFiles[6] = firstMatchingFile(
    companionFiles[6], fileName, HTM_SUFFIX);
}

private String firstMatchingFile(
  String current, String candidate, String[] suffixes)
{
  return current == null && checkSuffix(candidate, suffixes)
    ? candidate : current;
}

private PixelsFile createPixelsFile(
  String fileName, int dot, String workingDirPath,
  String[] directoryFiles, int discoveredIndex)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirPath + fileName;

  if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
    configureTiffFile(file, fileName, dot, discoveredIndex);
    return file;
  }

  try {
    file.firstIndex = parseFirstIndex(fileName, dot);
    String extension = dot + 1 < fileName.length()
      ? fileName.substring(dot + 1) : "";
    file.extIndex = Integer.parseInt(extension, 16);
    isTiff = false;
    return file;
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Failed to parse file extension", e);
    return null;
  }
}

private void configureTiffFile(
  PixelsFile file, String fileName, int dot, int discoveredIndex)
{
  file.firstIndex = parseFirstIndex(fileName, dot);

  if (hasSeparatorAt(fileName, dot - 9)) {
    file.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = discoveredIndex;
    file.extIndex = 0;
  }
}

private int parseFirstIndex(String fileName, int dot) {
  if (hasSeparatorAt(fileName, dot - 4)) {
    return Integer.parseInt(fileName.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasSeparatorAt(String value, int index) {
  return index >= 0 && index < value.length() && value.charAt(index) == '_';
}

private int countExtensions(PixelsFile[] pixelFiles) {
  List<Integer> extensions = new ArrayList<Integer>();
  for (PixelsFile file : pixelFiles) {
    if (!extensions.contains(file.extIndex)) {
      extensions.add(file.extIndex);
    }
  }
  return extensions.size();
}

private void initializeImageCount(CoreMetadata metadata) {
  metadata.imageCount = 0;

  for (PixelsFile file : files) {
    allFiles.add(file.path);
    metadata.imageCount++;

    if (file.firstIndex < 0 && files.length > extCount && extCount > 1) {
      metadata.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private String registerCompanion(String workingDirPath, String fileName) {
  if (fileName == null) {
    return null;
  }

  addUsedFile(workingDirPath, fileName);
  return allFiles.get(allFiles.size() - 1);
}

private void parseCompanionMetadata(
  String timFile, String csvFile, String zpoFile) throws IOException
{
  if (timFile != null) {
    parseTimFile(timFile);
  }
  if (csvFile != null) {
    parseCSVFile(csvFile);
  }
  else if (zpoFile != null) {
    parseZpoFile(zpoFile);
  }
}

private void parseHtmlMetadata(
  String htmFile, List<Double> exposureTimes, List<Double> zPositions,
  List<Double> emissionWavelengths, List<Double> excitationWavelengths)
  throws FormatException, IOException
{
  if (htmFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
  removeMarkupTokens(tokens);

  for (int index = 0; index < tokens.length - 1; index += 2) {
    String token = tokens[index];

    if (token.contains("Exposure")) {
      parseExposureToken(
        token, exposureTimes, emissionWavelengths, excitationWavelengths);
      index--;
    }
    else if ("Slice Z positions".equals(tokens[index + 1].trim())) {
      parseZPositions(tokens, index + 2, zPositions);
    }
    else if (!token.trim().isEmpty()) {
      parseKeyValue(token.trim(), tokens[index + 1].trim());
    }
  }
}

private void removeMarkupTokens(String[] tokens) {
  for (int i = 0; i < tokens.length; i++) {
    if (tokens[i].indexOf('<') >= 0) {
      tokens[i] = "";
    }
  }
}

private void parseExposureToken(
  String token, List<Double> exposureTimes,
  List<Double> emissionWavelengths, List<Double> excitationWavelengths)
{
  int cameraIndex = token.length() > 13 ? 13 : token.length() - 1;
  if (cameraIndex >= 0) {
    addGlobalMeta("Camera Data " + token.charAt(cameraIndex), token);
  }

  int exposureStart = token.indexOf("Exposure") + 9;
  int exposureEnd = token.indexOf(' ', exposureStart);
  if (exposureEnd < 0) {
    exposureEnd = token.length();
  }

  String exposure = token.substring(exposureStart, exposureEnd).trim();
  if (exposure.endsWith(",")) {
    exposure = exposure.substring(0, exposure.length() - 1);
  }
  exposureTimes.add(Double.parseDouble(exposure) / 1000);

  parseWavelengths(token, emissionWavelengths, excitationWavelengths);
}

private void parseWavelengths(
  String token, List<Double> emissionWavelengths,
  List<Double> excitationWavelengths)
{
  int firstNm = token.indexOf("nm");
  if (firstNm < 0) {
    return;
  }

  int openParen = token.lastIndexOf('(', firstNm);
  int slash = token.lastIndexOf('/', firstNm);
  if (slash < 0) {
    slash = firstNm;
  }
  emissionWavelengths.add(
    DataTools.parseDouble(token.substring(openParen + 1, slash).trim()));

  int secondNm = token.indexOf("nm", firstNm + 3);
  if (secondNm < 0) {
    return;
  }

  int separator = token.lastIndexOf(' ', secondNm);
  slash = token.lastIndexOf('/', secondNm);
  if (slash < 0) {
    slash = secondNm + 2;
  }
  excitationWavelengths.add(
    DataTools.parseDouble(token.substring(separator + 1, slash).trim()));
}

private void parseZPositions(
  String[] tokens, int startIndex, List<Double> zPositions)
{
  for (int i = startIndex; i < tokens.length; i++) {
    String value = tokens[i].trim();
    if (value.isEmpty()) {
      continue;
    }

    try {
      zPositions.add(DataTools.parseDouble(value));
    }
    catch (NumberFormatException e) {
      LOGGER.debug("Failed to parse Z position: {}", value, e);
    }
  }
}

private void parseDimensions(CoreMetadata metadata) {
  if (details == null) {
    return;
  }

  int value = 0;
  for (String token : details.split("\\s")) {
    if ("Wavelengths".equals(token)) {
      metadata.sizeC = value;
    }
    else if ("Frames".equals(token)) {
      metadata.sizeT = value;
    }
    else if ("Slices".equals(token)) {
      metadata.sizeZ = value;
    }

    try {
      value = Integer.parseInt(token);
    }
    catch (NumberFormatException e) {
      value = 0;
    }
  }
}

private void validateImageFiles() throws FormatException {
  if (files.length == 0) {
    throw new FormatException("TIFF files not found.");
  }
}

private void initializePixelMetadata(CoreMetadata metadata)
  throws FormatException, IOException
{
  if (isTiff) {
    tiff.setId(getFile(0));
    metadata.pixelType = tiff.getPixelType();
    return;
  }

  int bytesPerPixel;
  try (RandomAccessInputStream stream =
    new RandomAccessInputStream(getFile(0)))
  {
    bytesPerPixel =
      (int) (stream.length() - 6) / (getSizeX() * getSizeY());
  }

  if (bytesPerPixel % 3 == 0) {
    bytesPerPixel /= 3;
  }
  metadata.pixelType =
    FormatTools.pixelTypeFromBytes(bytesPerPixel, false, false);
}

private void normalizeDimensions(CoreMetadata metadata) {
  if (getSizeZ() <= 0) {
    metadata.sizeZ = 1;
  }
  if (getSizeC() <= 0) {
    metadata.sizeC = 1;
  }

  int planesPerTimepoint = getSizeZ() * getSizeC();
  if (getSizeT() <= 0 || getImageCount() % planesPerTimepoint == 0) {
    metadata.sizeT = getImageCount() / planesPerTimepoint;
  }
  else {
    metadata.imageCount = planesPerTimepoint * getSizeT();
    if (getImageCount() > files.length) {
      metadata.imageCount = files.length;
      metadata.sizeT = getImageCount() / planesPerTimepoint;
    }
  }

  metadata.dimensionOrder = "XYCTZ";
  metadata.rgb = isTiff && tiff.isRGB();
  metadata.interleaved = false;
  metadata.littleEndian = !isTiff || tiff.isLittleEndian();
  metadata.metadataComplete = true;
  metadata.indexed = isTiff && tiff.isIndexed();
  metadata.falseColor = false;

  int expectedImageCount = getSizeZ() * getSizeC() * getSizeT();
  if (getImageCount() != expectedImageCount) {
    metadata.imageCount = expectedImageCount;
  }

  if (!isTiff && extCount > getSizeT()) {
    extCount = getSizeT() * getSizeC();
  }
}

private void populateMetadataStore(
  List<Double> exposureTimes, List<Double> zPositions,
  List<Double> emissionWavelengths, List<Double> excitationWavelengths)
{
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);
  populateAcquisitionDate(store);

  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  populatePhysicalSizes(store);
  linkInstrument(store);
  populateChannelWavelengths(
    store, emissionWavelengths, excitationWavelengths);
  populatePlanes(store, exposureTimes, zPositions);
}

private void populateAcquisitionDate(MetadataStore store) {
  if (finishTime == null) {
    return;
  }

  Timestamp timestamp =
    Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
  if (timestamp != null) {
    store.setImageAcquisitionDate(timestamp, 0);
  }
}

private void populatePhysicalSizes(MetadataStore store) {
  Length physicalSizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length physicalSizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

  if (physicalSizeX != null) {
    store.setPixelsPhysicalSizeX(physicalSizeX, 0);
  }
  if (physicalSizeY != null) {
    store.setPixelsPhysicalSizeY(physicalSizeY, 0);
  }
}

private void linkInstrument(MetadataStore store) {
  String instrumentId = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentId, 0);
  store.setImageInstrumentRef(instrumentId, 0);
}

private void populateChannelWavelengths(
  MetadataStore store, List<Double> emissionWavelengths,
  List<Double> excitationWavelengths)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < emissionWavelengths.size()) {
      Length emission = FormatTools.getEmissionWavelength(
        emissionWavelengths.get(channel));
      if (emission != null) {
        store.setChannelEmissionWavelength(emission, 0, channel);
      }
    }

    if (channel < excitationWavelengths.size()) {
      Length excitation = FormatTools.getExcitationWavelength(
        excitationWavelengths.get(channel));
      if (excitation != null) {
        store.setChannelExcitationWavelength(excitation, 0, channel);
      }
    }
  }
}

private void populatePlanes(
  MetadataStore store, List<Double> exposureTimes,
  List<Double> zPositions)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);
    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    setPlaneExposureTime(store, plane, zct[1], exposureTimes);
    setPlanePosition(store, plane, zct[0], zPositions);
  }
}

private double calculateSecondsPerPlane() {
  long start = startTime == null
    ? 0 : DateTools.getTime(startTime, DATE_FORMAT);
  long end = finishTime == null
    ? 0 : DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);

  return (double) (end - start) / getImageCount() / 1000;
}

private void setPlaneExposureTime(
  MetadataStore store, int plane, int channel,
  List<Double> exposureTimes)
{
  if (channel >= exposureTimes.size()) {
    return;
  }

  Double exposureTime = exposureTimes.get(channel);
  if (exposureTime != null) {
    store.setPlaneExposureTime(
      new Time(exposureTime, UNITS.SECOND), 0, plane);
  }
}

private void setPlanePosition(
  MetadataStore store, int plane, int zIndex,
  List<Double> zPositions)
{
  if (zIndex >= zPositions.size()) {
    return;
  }

  Double zPosition = zPositions.get(zIndex);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length z = zPosition == null
    ? null : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(z, 0, plane);
}