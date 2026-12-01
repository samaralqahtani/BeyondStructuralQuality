protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
    return;
  }

  LOGGER.info("Finding HTML companion file");
  id = findHtmlCompanion(id);
  super.initFile(id);

  allFiles = new ArrayList<>();

  WorkingDirectory directory = getWorkingDirectory(id);
  CompanionFiles companions = findCompanionAndPixelFiles(
    id, directory.path, directory.files);

  files = companions.pixelFiles.toArray(new PixelsFile[0]);
  extCount = countExtensions(files);

  CoreMetadata metadata = core.get(0);
  initializeImageCount(metadata);

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");
  registerAndParseCompanionFiles(directory.path, companions);

  ParsedHtmlMetadata htmlMetadata = parseHtmlMetadata(companions.htmFile);
  parseDimensionsFromDetails(metadata);

  LOGGER.info("Populating metadata");
  initializeCoreMetadata(metadata);
  populateMetadataStore(htmlMetadata);
}

private String findHtmlCompanion(String id) {
  if (checkSuffix(id, HTM_SUFFIX)) {
    return id;
  }

  Location parent = new Location(id).getAbsoluteFile().getParentFile();
  if (parent == null) {
    return id;
  }

  String[] entries = parent.list();
  if (entries == null) {
    return id;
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

private CompanionFiles findCompanionAndPixelFiles(
  String id, String workingDirectory, String[] entries)
{
  LOGGER.info("Searching for all metadata companion files");

  CompanionFiles result = new CompanionFiles();
  String check = getBaseNameWithoutExtension(id);
  String prefix = null;

  Arrays.sort(entries);

  for (String entry : entries) {
    int dot = entry.lastIndexOf('.');
    if (dot < 0) {
      continue;
    }

    String stem = entry.substring(0, dot);
    if (!belongsToDataset(stem, check, prefix)) {
      continue;
    }

    prefix = stem;
    result.captureCompanion(entry);

    PixelsFile pixelFile = createPixelsFile(entry, workingDirectory, dot);
    if (pixelFile != null) {
      result.pixelFiles.add(pixelFile);
    }
  }

  return result;
}

private String getBaseNameWithoutExtension(String id) {
  int dot = id.lastIndexOf('.');
  String name = dot < 0 ? id : id.substring(0, dot);
  int separator = name.lastIndexOf(File.separator);
  return name.substring(separator + 1);
}

private boolean belongsToDataset(String stem, String check, String prefix) {
  return stem.startsWith(check) ||
    check.startsWith(stem) ||
    (prefix != null && stem.startsWith(prefix));
}

private PixelsFile createPixelsFile(
  String entry, String workingDirectory, int dot)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectory + entry;
  file.firstIndex = parseFirstIndex(entry, dot);

  if (checkSuffix(entry, TiffReader.TIFF_SUFFIXES)) {
    if (hasMarker(entry, dot - 9)) {
      file.extIndex = Integer.parseInt(entry.substring(dot - 8, dot - 4));
    }
    else {
      file.firstIndex = Arrays.binarySearch(new String[0], entry);
      file.extIndex = 0;
    }
    return file;
  }

  try {
    String extension = dot + 1 < entry.length()
      ? entry.substring(dot + 1)
      : "";
    file.extIndex = Integer.parseInt(extension, 16);
    isTiff = false;
    return file;
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Failed to parse file extension", e);
    return null;
  }
}

private int parseFirstIndex(String entry, int dot) {
  if (hasMarker(entry, dot - 4)) {
    return Integer.parseInt(entry.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasMarker(String value, int index) {
  return index >= 0 && index < value.length() && value.charAt(index) == '_';
}

private int countExtensions(PixelsFile[] pixelFiles) {
  LOGGER.info("Finding image files");

  List<Integer> extensions = new ArrayList<>();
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

private void registerAndParseCompanionFiles(
  String workingDirectory, CompanionFiles companions) throws IOException
{
  addUsedFile(workingDirectory, companions.cfgFile);
  addUsedFile(workingDirectory, companions.anoFile);
  addUsedFile(workingDirectory, companions.recFile);

  String timFile = registerUsedFile(workingDirectory, companions.timFile);
  String csvFile = registerUsedFile(workingDirectory, companions.csvFile);
  String zpoFile = registerUsedFile(workingDirectory, companions.zpoFile);
  companions.htmFile = registerUsedFile(workingDirectory, companions.htmFile);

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

private String registerUsedFile(String workingDirectory, String file) {
  addUsedFile(workingDirectory, file);
  return file == null ? null : allFiles.get(allFiles.size() - 1);
}

private ParsedHtmlMetadata parseHtmlMetadata(String htmFile)
  throws FormatException, IOException
{
  if (htmFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  ParsedHtmlMetadata metadata = new ParsedHtmlMetadata();
  String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
  removeHtmlTokens(tokens);

  for (int index = 0; index < tokens.length - 1; index += 2) {
    if (tokens[index].contains("Exposure")) {
      parseExposure(tokens[index], metadata);
      index--;
    }
    else if ("Slice Z positions".equals(tokens[index + 1].trim())) {
      parseZPositions(tokens, index + 2, metadata.zPositions);
    }
    else if (!tokens[index].trim().isEmpty()) {
      parseKeyValue(tokens[index].trim(), tokens[index + 1].trim());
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

private void parseExposure(String token, ParsedHtmlMetadata metadata) {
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

private void parseWavelengths(String token, ParsedHtmlMetadata metadata) {
  int nmIndex = token.indexOf("nm");
  if (nmIndex < 0) {
    return;
  }

  int parenthesis = token.lastIndexOf('(', nmIndex);
  int slash = token.lastIndexOf('/', nmIndex);
  if (slash < 0) {
    slash = nmIndex;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(token.substring(parenthesis + 1, slash).trim()));

  int excitationNmIndex = token.indexOf("nm", nmIndex + 3);
  if (excitationNmIndex < 0) {
    return;
  }

  int space = token.lastIndexOf(' ', excitationNmIndex);
  slash = token.lastIndexOf('/', excitationNmIndex);
  if (slash < 0) {
    slash = excitationNmIndex + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(token.substring(space + 1, slash).trim()));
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
    catch (NumberFormatException e) {
      LOGGER.debug("Failed to parse Z position: {}", token);
    }
  }
}

private void parseDimensionsFromDetails(CoreMetadata metadata) {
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

private void initializeCoreMetadata(CoreMetadata metadata)
  throws FormatException, IOException
{
  if (files.length == 0) {
    throw new FormatException("TIFF files not found.");
  }

  initializePixelType(metadata);
  normalizeDimensions(metadata);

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

private void initializePixelType(CoreMetadata metadata)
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
    return;
  }

  metadata.imageCount = planesPerTimepoint * getSizeT();
  if (getImageCount() > files.length) {
    metadata.imageCount = files.length;
    metadata.sizeT = getImageCount() / planesPerTimepoint;
  }
}

private void populateMetadataStore(ParsedHtmlMetadata htmlMetadata) {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);
  populateAcquisitionDate(store);

  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  populatePhysicalSizes(store);
  linkInstrument(store);
  populateChannels(store, htmlMetadata);
  populatePlanes(store, htmlMetadata);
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

private void populateChannels(
  MetadataStore store, ParsedHtmlMetadata htmlMetadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < htmlMetadata.emissionWavelengths.size()) {
      Length emission = FormatTools.getEmissionWavelength(
        htmlMetadata.emissionWavelengths.get(channel));
      if (emission != null) {
        store.setChannelEmissionWavelength(emission, 0, channel);
      }
    }

    if (channel < htmlMetadata.excitationWavelengths.size()) {
      Length excitation = FormatTools.getExcitationWavelength(
        htmlMetadata.excitationWavelengths.get(channel));
      if (excitation != null) {
        store.setChannelExcitationWavelength(excitation, 0, channel);
      }
    }
  }
}

private void populatePlanes(
  MetadataStore store, ParsedHtmlMetadata htmlMetadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);
    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    populatePlaneExposure(store, htmlMetadata.exposureTimes, zct[1], plane);
    populatePlanePosition(store, htmlMetadata.zPositions, zct[0], plane);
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
  MetadataStore store, List<Double> exposureTimes, int channel, int plane)
{
  if (channel >= exposureTimes.size()) {
    return;
  }

  Double exposure = exposureTimes.get(channel);
  if (exposure != null) {
    store.setPlaneExposureTime(
      new Time(exposure, UNITS.SECOND), 0, plane);
  }
}

private void populatePlanePosition(
  MetadataStore store, List<Double> zPositions, int z, int plane)
{
  if (z >= zPositions.size()) {
    return;
  }

  Double zPosition = zPositions.get(z);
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
  private String cfgFile;
  private String anoFile;
  private String recFile;
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;
  private final List<PixelsFile> pixelFiles = new ArrayList<>();

  private void captureCompanion(String file) {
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
}

private static final class WorkingDirectory {
  private final String path;
  private final String[] files;

  private WorkingDirectory(String path, String[] files) {
    this.path = path;
    this.files = files;
  }
}

private static final class ParsedHtmlMetadata {
  private final List<Double> exposureTimes = new ArrayList<>();
  private final List<Double> zPositions = new ArrayList<>();
  private final List<Double> emissionWavelengths = new ArrayList<>();
  private final List<Double> excitationWavelengths = new ArrayList<>();
}