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

  String baseName = getBaseName(id);
  FileSearchResult searchResult =
    findCompanionAndImageFiles(workingDirectory.files, workingDirectory.path, baseName);

  files = searchResult.pixelFiles.toArray(
    new PixelsFile[searchResult.pixelFiles.size()]);
  extCount = countExtensions(files);

  CoreMetadata metadata = core.get(0);
  initializeImageCount(metadata);

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");

  CompanionFiles companions = registerCompanionFiles(
    workingDirectory.path, searchResult.companionFiles);
  parseCompanionMetadata(companions);

  HtmlMetadata htmlMetadata = parseHtmlMetadata(companions.htmFile);
  parseDimensionsFromDetails(metadata);

  LOGGER.info("Populating metadata");

  validateImageFiles();
  initializePixelMetadata(metadata);
  normalizeDimensions(metadata);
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
  Location absoluteFile = new Location(id).getAbsoluteFile();
  Location directory = absoluteFile.getParentFile();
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

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String name = dot < 0 ? id : id.substring(0, dot);
  return name.substring(name.lastIndexOf(File.separator) + 1);
}

private FileSearchResult findCompanionAndImageFiles(
  String[] entries, String workingDirectory, String baseName)
{
  Arrays.sort(entries);

  FileSearchResult result = new FileSearchResult();
  String prefix = null;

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
    identifyCompanionFile(result.companionFiles, entry);

    PixelsFile pixelFile = createPixelsFile(entry, workingDirectory, dot, i);
    if (pixelFile != null) {
      result.pixelFiles.add(pixelFile);
    }
  }

  return result;
}

private boolean matchesDataset(String stem, String baseName, String prefix) {
  return stem.startsWith(baseName) ||
    baseName.startsWith(stem) ||
    prefix != null && stem.startsWith(prefix);
}

private void identifyCompanionFile(CompanionFiles companions, String entry) {
  if (companions.cfgFile == null && checkSuffix(entry, CFG_SUFFIX)) {
    companions.cfgFile = entry;
  }
  if (companions.anoFile == null && checkSuffix(entry, ANO_SUFFIX)) {
    companions.anoFile = entry;
  }
  if (companions.recFile == null && checkSuffix(entry, REC_SUFFIX)) {
    companions.recFile = entry;
  }
  if (companions.timFile == null && checkSuffix(entry, TIM_SUFFIX)) {
    companions.timFile = entry;
  }
  if (companions.csvFile == null && checkSuffix(entry, CSV_SUFFIX)) {
    companions.csvFile = entry;
  }
  if (companions.zpoFile == null && checkSuffix(entry, ZPO_SUFFIX)) {
    companions.zpoFile = entry;
  }
  if (companions.htmFile == null && checkSuffix(entry, HTM_SUFFIX)) {
    companions.htmFile = entry;
  }
}

private PixelsFile createPixelsFile(
  String entry, String workingDirectory, int dot, int fileIndex)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectory + entry;

  if (checkSuffix(entry, TiffReader.TIFF_SUFFIXES)) {
    populateTiffIndices(file, entry, dot, fileIndex);
    return file;
  }

  try {
    file.firstIndex = parseFirstIndex(entry, dot);
    String extension = dot + 1 < entry.length() ? entry.substring(dot + 1) : "";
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
  PixelsFile file, String entry, int dot, int fileIndex)
{
  file.firstIndex = parseFirstIndex(entry, dot);

  if (hasIndexSeparator(entry, dot - 9)) {
    file.extIndex = Integer.parseInt(entry.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = fileIndex;
    file.extIndex = 0;
  }
}

private int parseFirstIndex(String entry, int dot) {
  if (hasIndexSeparator(entry, dot - 4)) {
    return Integer.parseInt(entry.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasIndexSeparator(String entry, int index) {
  return index >= 0 && index < entry.length() && entry.charAt(index) == '_';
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

private CompanionFiles registerCompanionFiles(
  String workingDirectory, CompanionFiles companions)
{
  addUsedFile(workingDirectory, companions.cfgFile);
  addUsedFile(workingDirectory, companions.anoFile);
  addUsedFile(workingDirectory, companions.recFile);

  companions.timFile = registerCompanionFile(
    workingDirectory, companions.timFile);
  companions.csvFile = registerCompanionFile(
    workingDirectory, companions.csvFile);
  companions.zpoFile = registerCompanionFile(
    workingDirectory, companions.zpoFile);
  companions.htmFile = registerCompanionFile(
    workingDirectory, companions.htmFile);

  return companions;
}

private String registerCompanionFile(String workingDirectory, String file) {
  addUsedFile(workingDirectory, file);
  return file == null ? null : allFiles.get(allFiles.size() - 1);
}

private void parseCompanionMetadata(CompanionFiles companions)
  throws IOException
{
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

private HtmlMetadata parseHtmlMetadata(String htmFile)
  throws FormatException, IOException
{
  if (htmFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  HtmlMetadata metadata = new HtmlMetadata();
  String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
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
    catch (NumberFormatException e) {
      LOGGER.debug("Failed to parse Z position: {}", value);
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
  }
  else {
    metadata.pixelType = getRawPixelType();
  }
}

private int getRawPixelType() throws IOException, FormatException {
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
  return FormatTools.pixelTypeFromBytes(bytesPerPixel, false, false);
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

private void populateMetadataStore(HtmlMetadata htmlMetadata) {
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
  MetadataStore store, HtmlMetadata htmlMetadata)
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
  MetadataStore store, HtmlMetadata htmlMetadata)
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
  long start = startTime == null ?
    0 : DateTools.getTime(startTime, DATE_FORMAT);
  long end = finishTime == null ?
    0 : DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);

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
  Length zLength = zPosition == null ?
    null : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(zLength, 0, plane);
}

private static final class WorkingDirectory {
  private final String path;
  private final String[] files;

  private WorkingDirectory(String path, String[] files) {
    this.path = path;
    this.files = files;
  }
}

private static final class FileSearchResult {
  private final CompanionFiles companionFiles = new CompanionFiles();
  private final List<PixelsFile> pixelFiles = new ArrayList<PixelsFile>();
}

private static final class CompanionFiles {
  private String cfgFile;
  private String anoFile;
  private String recFile;
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;
}

private static final class HtmlMetadata {
  private final List<Double> exposureTimes = new ArrayList<Double>();
  private final List<Double> zPositions = new ArrayList<Double>();
  private final List<Double> emissionWavelengths = new ArrayList<Double>();
  private final List<Double> excitationWavelengths = new ArrayList<Double>();
}