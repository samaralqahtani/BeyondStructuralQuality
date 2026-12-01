protected void initFile(String id) throws FormatException, IOException {
  if (isAlreadyInitialized(id)) {
    return;
  }

  LOGGER.info("Finding HTML companion file");
  id = findHtmlCompanion(id);

  super.initFile(id);
  allFiles = new ArrayList<String>();

  WorkingDirectory workingDirectory = getWorkingDirectory(id);

  LOGGER.info("Searching for all metadata companion files");
  CompanionFiles companions = findCompanionFiles(
    id, workingDirectory.files, workingDirectory.path);

  files = companions.pixelFiles.toArray(
    new PixelsFile[companions.pixelFiles.size()]);

  LOGGER.info("Finding image files");
  extCount = countExtensions(files);

  CoreMetadata ms0 = core.get(0);
  initializeImageCount(ms0);

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");
  companions.resolveAndParseMetadata(workingDirectory.path);

  HtmlMetadata htmlMetadata = parseHtmlMetadata(companions.htmFile);
  parseDimensions(ms0);

  LOGGER.info("Populating metadata");
  validatePixelFiles();
  initializePixelMetadata(ms0);
  normalizeDimensions(ms0);

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateAcquisitionDate(store);
  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(store, htmlMetadata);
  }
}

private boolean isAlreadyInitialized(String id) {
  return currentId != null && (id.equals(currentId) || isUsedFile(id));
}

private String findHtmlCompanion(String id) throws FormatException {
  if (checkSuffix(id, HTM_SUFFIX)) {
    return id;
  }

  Location parent = new Location(id).getAbsoluteFile().getParentFile();
  if (parent == null) {
    throw new FormatException("Valid header files not found.");
  }

  String[] entries = parent.list();
  if (entries == null) {
    throw new FormatException("Valid header files not found.");
  }

  for (String entry : entries) {
    if (checkSuffix(entry, HTM_SUFFIX) && !entry.startsWith(".")) {
      return new Location(parent.getAbsolutePath(), entry).getAbsolutePath();
    }
  }

  return id;
}

private WorkingDirectory getWorkingDirectory(String id) {
  Location source = new Location(id).getAbsoluteFile();
  Location directory = source.getParentFile();
  if (directory == null) {
    directory = new Location(".");
  }

  String path = directory.getPath();
  if (!path.isEmpty()) {
    path += File.separator;
  }

  String[] entries = directory.list(true);
  if (!new Location(id).exists()) {
    entries = Location.getIdMap().keySet().toArray(new String[0]);
    path = "";
  }

  if (entries == null) {
    entries = new String[0];
  }

  return new WorkingDirectory(path, entries);
}

private CompanionFiles findCompanionFiles(
  String id, String[] entries, String workingDirectoryPath)
{
  CompanionFiles result = new CompanionFiles();
  String baseName = getBaseName(id);
  String prefix = null;

  Arrays.sort(entries);

  for (int i = 0; i < entries.length; i++) {
    String entry = entries[i];
    int dot = entry.lastIndexOf('.');

    while (dot < 0 && i < entries.length - 1) {
      entry = entries[++i];
      dot = entry.lastIndexOf('.');
    }

    String stem = dot < 0 ? entry : entry.substring(0, dot);
    if (!matchesDataset(stem, baseName, prefix)) {
      continue;
    }

    prefix = dot < 0 ? entry : entry.substring(0, dot);
    result.captureMetadataFile(entry);

    PixelsFile pixelFile = createPixelsFile(
      entry, workingDirectoryPath, dot, i);

    if (pixelFile != null) {
      result.pixelFiles.add(pixelFile);
    }
  }

  return result;
}

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String baseName = dot < 0 ? id : id.substring(0, dot);
  return baseName.substring(baseName.lastIndexOf(File.separator) + 1);
}

private boolean matchesDataset(String stem, String baseName, String prefix) {
  return stem.startsWith(baseName) ||
    baseName.startsWith(stem) ||
    prefix != null && stem.startsWith(prefix);
}

private PixelsFile createPixelsFile(
  String fileName, String workingDirectoryPath, int dot, int fileIndex)
{
  if (dot < 0) {
    return null;
  }

  PixelsFile file = new PixelsFile();
  file.path = workingDirectoryPath + fileName;

  if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
    populateTiffIndices(file, fileName, dot, fileIndex);
    return file;
  }

  try {
    file.firstIndex = parseFirstIndex(fileName, dot);
    String extension =
      dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    file.extIndex = Integer.parseInt(extension, 16);
    isTiff = false;
    return file;
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Failed to parse file extension", e);
    return null;
  }
}

private void populateTiffIndices(
  PixelsFile file, String fileName, int dot, int fileIndex)
{
  file.firstIndex = parseFirstIndex(fileName, dot);

  if (hasSeparatorAt(fileName, dot - 9)) {
    file.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = fileIndex;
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

    if (file.firstIndex < 0 && files.length > extCount) {
      metadata.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private String registerMetadataFile(String workingDirectoryPath, String file) {
  addUsedFile(workingDirectoryPath, file);
  return file == null ? null : allFiles.get(allFiles.size() - 1);
}

private HtmlMetadata parseHtmlMetadata(String htmlFile)
  throws FormatException, IOException
{
  if (htmlFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  HtmlMetadata metadata = new HtmlMetadata();
  String[] tokens = DataTools.readFile(htmlFile).split(HTML_REGEX);
  removeHtmlTokens(tokens);

  for (int i = 0; i < tokens.length - 1; i += 2) {
    if (tokens[i].contains("Exposure")) {
      parseExposure(tokens[i], metadata);
      i--;
    }
    else if ("Slice Z positions".equals(tokens[i + 1].trim())) {
      parseZPositions(tokens, i + 2, metadata.zPositions);
    }
    else if (!tokens[i].trim().isEmpty()) {
      parseKeyValue(tokens[i].trim(), tokens[i + 1].trim());
    }
  }

  return metadata;
}

private void removeHtmlTokens(String[] tokens) {
  for (int i = 0; i < tokens.length; i++) {
    if (tokens[i].indexOf('<') >= 0) {
      tokens[i] = "";
    }
  }
}

private void parseExposure(String token, HtmlMetadata metadata) {
  addGlobalMeta("Camera Data " + token.charAt(13), token);

  int exposureIndex = token.indexOf("Exposure") + 9;
  int exposureEnd = token.indexOf(' ', exposureIndex);
  String exposure = token.substring(exposureIndex, exposureEnd).trim();

  if (exposure.endsWith(",")) {
    exposure = exposure.substring(0, exposure.length() - 1);
  }

  metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
  parseWavelengths(token, metadata);
}

private void parseWavelengths(String token, HtmlMetadata metadata) {
  int emissionNm = token.indexOf("nm");
  if (emissionNm < 0) {
    return;
  }

  int openParenthesis = token.lastIndexOf('(', emissionNm);
  int slash = token.lastIndexOf('/', emissionNm);
  if (slash < 0) {
    slash = emissionNm;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(
      token.substring(openParenthesis + 1, slash).trim()));

  int excitationNm = token.indexOf("nm", emissionNm + 3);
  if (excitationNm < 0) {
    return;
  }

  int precedingSpace = token.lastIndexOf(' ', excitationNm);
  slash = token.lastIndexOf('/', excitationNm);
  if (slash < 0) {
    slash = excitationNm + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(
      token.substring(precedingSpace + 1, slash).trim()));
}

private void parseZPositions(
  String[] tokens, int startIndex, List<Double> zPositions)
{
  for (int i = startIndex; i < tokens.length; i++) {
    String token = tokens[i].trim();
    if (token.isEmpty()) {
      continue;
    }

    try {
      zPositions.add(DataTools.parseDouble(token));
    }
    catch (NumberFormatException ignored) {
      // Ignore non-numeric HTML content following the Z-position heading.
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

private void validatePixelFiles() throws FormatException {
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

private void populateExtendedMetadata(
  MetadataStore store, HtmlMetadata htmlMetadata)
{
  populatePhysicalSizes(store);
  linkInstrument(store);
  populateChannels(store, htmlMetadata);
  populatePlanes(store, htmlMetadata);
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

private void populateChannels(
  MetadataStore store, HtmlMetadata htmlMetadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < htmlMetadata.emissionWavelengths.size()) {
      Length wavelength = FormatTools.getEmissionWavelength(
        htmlMetadata.emissionWavelengths.get(channel));
      if (wavelength != null) {
        store.setChannelEmissionWavelength(wavelength, 0, channel);
      }
    }

    if (channel < htmlMetadata.excitationWavelengths.size()) {
      Length wavelength = FormatTools.getExcitationWavelength(
        htmlMetadata.excitationWavelengths.get(channel));
      if (wavelength != null) {
        store.setChannelExcitationWavelength(wavelength, 0, channel);
      }
    }
  }
}

private void populatePlanes(
  MetadataStore store, HtmlMetadata htmlMetadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    populatePlaneExposure(store, htmlMetadata, zct[1], plane);
    populatePlanePosition(store, htmlMetadata, zct[0], plane);
  }
}

private double calculateSecondsPerPlane() {
  long start = startTime == null
    ? 0
    : DateTools.getTime(startTime, DATE_FORMAT);
  long end = finishTime == null
    ? 0
    : DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);

  return (double) (end - start) / getImageCount() / 1000;
}

private void populatePlaneExposure(
  MetadataStore store, HtmlMetadata metadata, int channel, int plane)
{
  if (channel >= metadata.exposureTimes.size()) {
    return;
  }

  Double exposure = metadata.exposureTimes.get(channel);
  if (exposure != null) {
    store.setPlaneExposureTime(
      new Time(exposure, UNITS.SECOND), 0, plane);
  }
}

private void populatePlanePosition(
  MetadataStore store, HtmlMetadata metadata, int z, int plane)
{
  if (z >= metadata.zPositions.size()) {
    return;
  }

  Double zPosition = metadata.zPositions.get(z);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length zLength = zPosition == null
    ? null
    : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(zLength, 0, plane);
}

private final class CompanionFiles {
  private final List<PixelsFile> pixelFiles = new ArrayList<PixelsFile>();

  private String cfgFile;
  private String anoFile;
  private String recFile;
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;

  private void captureMetadataFile(String file) {
    if (cfgFile == null && checkSuffix(file, CFG_SUFFIX)) {
      cfgFile = file;
    }
    if (anoFile == null && checkSuffix(file, ANO_SUFFIX)) {
      anoFile = file;
    }
    if (recFile == null && checkSuffix(file, REC_SUFFIX)) {
      recFile = file;
    }
    if (timFile == null && checkSuffix(file, TIM_SUFFIX)) {
      timFile = file;
    }
    if (csvFile == null && checkSuffix(file, CSV_SUFFIX)) {
      csvFile = file;
    }
    if (zpoFile == null && checkSuffix(file, ZPO_SUFFIX)) {
      zpoFile = file;
    }
    if (htmFile == null && checkSuffix(file, HTM_SUFFIX)) {
      htmFile = file;
    }
  }

  private void resolveAndParseMetadata(String workingDirectoryPath)
    throws FormatException, IOException
  {
    registerMetadataFile(workingDirectoryPath, cfgFile);
    registerMetadataFile(workingDirectoryPath, anoFile);
    registerMetadataFile(workingDirectoryPath, recFile);

    timFile = registerMetadataFile(workingDirectoryPath, timFile);
    csvFile = registerMetadataFile(workingDirectoryPath, csvFile);
    zpoFile = registerMetadataFile(workingDirectoryPath, zpoFile);
    htmFile = registerMetadataFile(workingDirectoryPath, htmFile);

    if (timFile != null) {
      parseTimFile(timFile);
    }
    if (csvFile != null) {
      parseCSVFile(csvFile);
    }
    if (zpoFile != null && csvFile == null) {
      parseZpoFile(zpoFile);
    }
  }
}

private static final class WorkingDirectory {
  private final String path;
  private final String[] files;

  private WorkingDirectory(String path, String[] files) {
    this.path = path;
    this.files = files;
  }
}

private static final class HtmlMetadata {
  private final List<Double> exposureTimes = new ArrayList<Double>();
  private final List<Double> zPositions = new ArrayList<Double>();
  private final List<Double> emissionWavelengths = new ArrayList<Double>();
  private final List<Double> excitationWavelengths = new ArrayList<Double>();
}