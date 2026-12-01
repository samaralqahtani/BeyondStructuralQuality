protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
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
  initializeImageFiles();

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");
  registerAndParseCompanionMetadata(workingDirectory.path, companions);

  if (companions.htmFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  HtmlMetadata htmlMetadata = parseHtmlMetadata(companions.htmFile);
  CoreMetadata ms0 = core.get(0);

  parseDimensionsFromDetails(ms0);

  LOGGER.info("Populating metadata");

  if (files.length == 0) {
    throw new FormatException("TIFF files not found.");
  }

  initializePixelType(ms0);
  normalizeDimensions(ms0);
  configureCoreMetadata(ms0);

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);
  populateAcquisitionDate(store);

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(store, htmlMetadata);
  }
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
  Location input = new Location(id).getAbsoluteFile();
  Location directory = input.getParentFile();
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
  String id, String[] entries, String workingDirectory)
{
  CompanionFiles result = new CompanionFiles();
  String baseName = getBaseNameWithoutExtension(id);
  String prefix = null;

  Arrays.sort(entries);

  for (int i = 0; i < entries.length; i++) {
    String entry = entries[i];
    int dot = entry.lastIndexOf('.');

    if (dot < 0) {
      continue;
    }

    String stem = entry.substring(0, dot);
    if (!matchesDataset(stem, baseName, prefix)) {
      continue;
    }

    prefix = stem;
    result.captureHeader(entry);

    PixelsFile pixelFile = createPixelsFile(
      entry, workingDirectory, dot, i);

    if (pixelFile != null) {
      result.pixelFiles.add(pixelFile);
    }
  }

  return result;
}

private String getBaseNameWithoutExtension(String id) {
  int dot = id.lastIndexOf('.');
  String name = dot < 0 ? id : id.substring(0, dot);
  return name.substring(name.lastIndexOf(File.separator) + 1);
}

private boolean matchesDataset(String stem, String baseName, String prefix) {
  return stem.startsWith(baseName) ||
    baseName.startsWith(stem) ||
    prefix != null && stem.startsWith(prefix);
}

private PixelsFile createPixelsFile(
  String fileName, String workingDirectory, int dot, int fileIndex)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectory + fileName;

  if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
    populateTiffIndexes(file, fileName, dot, fileIndex);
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

private void populateTiffIndexes(
  PixelsFile file, String fileName, int dot, int fileIndex)
{
  file.firstIndex = parseFirstIndex(fileName, dot);

  if (hasIndexSeparator(fileName, dot - 9)) {
    file.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = fileIndex;
    file.extIndex = 0;
  }
}

private int parseFirstIndex(String fileName, int dot) {
  if (hasIndexSeparator(fileName, dot - 4)) {
    return Integer.parseInt(fileName.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasIndexSeparator(String fileName, int index) {
  return index >= 0 &&
    index < fileName.length() &&
    fileName.charAt(index) == '_';
}

private void initializeImageFiles() {
  List<Integer> extensions = new ArrayList<Integer>();

  for (PixelsFile file : files) {
    if (!extensions.contains(file.extIndex)) {
      extensions.add(file.extIndex);
    }
  }

  extCount = extensions.size();

  CoreMetadata ms0 = core.get(0);
  ms0.imageCount = 0;

  for (PixelsFile file : files) {
    allFiles.add(file.path);
    ms0.imageCount++;

    if (file.firstIndex < 0 && files.length > extCount && extCount > 1) {
      ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private void registerAndParseCompanionMetadata(
  String workingDirectory, CompanionFiles companions)
  throws FormatException, IOException
{
  registerUsedFile(workingDirectory, companions.cfgFile);
  registerUsedFile(workingDirectory, companions.anoFile);
  registerUsedFile(workingDirectory, companions.recFile);

  companions.timFile =
    registerUsedFile(workingDirectory, companions.timFile);
  companions.csvFile =
    registerUsedFile(workingDirectory, companions.csvFile);
  companions.zpoFile =
    registerUsedFile(workingDirectory, companions.zpoFile);
  companions.htmFile =
    registerUsedFile(workingDirectory, companions.htmFile);

  if (companions.timFile != null) {
    parseTimFile(companions.timFile);
  }
  if (companions.csvFile != null) {
    parseCSVFile(companions.csvFile);
  }
  if (companions.zpoFile != null && companions.csvFile == null) {
    parseZpoFile(companions.zpoFile);
  }
}

private String registerUsedFile(String workingDirectory, String fileName) {
  addUsedFile(workingDirectory, fileName);
  return fileName == null ? null : allFiles.get(allFiles.size() - 1);
}

private HtmlMetadata parseHtmlMetadata(String htmFile) throws IOException {
  HtmlMetadata metadata = new HtmlMetadata();
  String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

  removeHtmlTags(tokens);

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

private void removeHtmlTags(String[] tokens) {
  for (int i = 0; i < tokens.length; i++) {
    if (tokens[i].indexOf('<') >= 0) {
      tokens[i] = "";
    }
  }
}

private void parseExposure(String token, HtmlMetadata metadata) {
  addGlobalMeta("Camera Data " + token.charAt(13), token);

  int exposureStart = token.indexOf("Exposure") + 9;
  int exposureEnd = token.indexOf(' ', exposureStart);
  String exposure = token.substring(exposureStart, exposureEnd).trim();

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

  int parenthesis = token.lastIndexOf('(', emissionNm);
  int slash = token.lastIndexOf('/', emissionNm);
  if (slash < 0) {
    slash = emissionNm;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(token.substring(parenthesis + 1, slash).trim()));

  int excitationNm = token.indexOf("nm", emissionNm + 3);
  if (excitationNm < 0) {
    return;
  }

  int space = token.lastIndexOf(' ', excitationNm);
  slash = token.lastIndexOf('/', excitationNm);
  if (slash < 0) {
    slash = excitationNm + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(token.substring(space + 1, slash).trim()));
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
    catch (NumberFormatException ignored) {
      // Ignore non-numeric HTML content following the Z-position heading.
    }
  }
}

private void parseDimensionsFromDetails(CoreMetadata metadata) {
  if (details == null) {
    return;
  }

  int previousNumber = 0;
  for (String token : details.split("\\s")) {
    if ("Wavelengths".equals(token)) {
      metadata.sizeC = previousNumber;
    }
    else if ("Frames".equals(token)) {
      metadata.sizeT = previousNumber;
    }
    else if ("Slices".equals(token)) {
      metadata.sizeZ = previousNumber;
    }

    try {
      previousNumber = Integer.parseInt(token);
    }
    catch (NumberFormatException e) {
      previousNumber = 0;
    }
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
  }
  else {
    metadata.imageCount = planesPerTimepoint * getSizeT();

    if (getImageCount() > files.length) {
      metadata.imageCount = files.length;
      metadata.sizeT = getImageCount() / planesPerTimepoint;
    }
  }
}

private void configureCoreMetadata(CoreMetadata metadata)
  throws FormatException, IOException
{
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
  populateChannelWavelengths(store, htmlMetadata);
  populatePlaneMetadata(store, htmlMetadata);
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
  MetadataStore store, HtmlMetadata metadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < metadata.emissionWavelengths.size()) {
      Length wavelength = FormatTools.getEmissionWavelength(
        metadata.emissionWavelengths.get(channel));

      if (wavelength != null) {
        store.setChannelEmissionWavelength(wavelength, 0, channel);
      }
    }

    if (channel < metadata.excitationWavelengths.size()) {
      Length wavelength = FormatTools.getExcitationWavelength(
        metadata.excitationWavelengths.get(channel));

      if (wavelength != null) {
        store.setChannelExcitationWavelength(wavelength, 0, channel);
      }
    }
  }
}

private void populatePlaneMetadata(
  MetadataStore store, HtmlMetadata metadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    populatePlaneExposure(store, metadata.exposureTimes, zct[1], plane);
    populatePlanePosition(store, metadata.zPositions, zct[0], plane);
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
  MetadataStore store, List<Double> exposureTimes,
  int channel, int plane)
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

  private final List<PixelsFile> pixelFiles =
    new ArrayList<PixelsFile>();

  private void captureHeader(String fileName) {
    cfgFile = firstMatchingFile(cfgFile, fileName, CFG_SUFFIX);
    anoFile = firstMatchingFile(anoFile, fileName, ANO_SUFFIX);
    recFile = firstMatchingFile(recFile, fileName, REC_SUFFIX);
    timFile = firstMatchingFile(timFile, fileName, TIM_SUFFIX);
    csvFile = firstMatchingFile(csvFile, fileName, CSV_SUFFIX);
    zpoFile = firstMatchingFile(zpoFile, fileName, ZPO_SUFFIX);
    htmFile = firstMatchingFile(htmFile, fileName, HTM_SUFFIX);
  }

  private String firstMatchingFile(
    String current, String candidate, String suffix)
  {
    return current == null && checkSuffix(candidate, suffix)
      ? candidate
      : current;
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