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

  CompanionFiles companions = new CompanionFiles();
  files = findPixelFiles(
    id,
    workingDirectory.files,
    workingDirectory.path,
    companions
  );

  LOGGER.info("Finding image files");

  extCount = countExtensions(files);
  initializeImageCount(core.get(0));

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");

  resolveCompanionPaths(workingDirectory.path, companions);
  parseCompanionMetadata(companions);

  HtmlMetadata htmlMetadata = parseHtmlMetadata(companions.htm);
  CoreMetadata ms0 = core.get(0);
  parseDimensionsFromDetails(ms0);

  LOGGER.info("Populating metadata");

  validatePixelFiles();
  initializePixelMetadata(ms0);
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

private PixelsFile[] findPixelFiles(
  String id,
  String[] entries,
  String workingDirectory,
  CompanionFiles companions)
{
  List<PixelsFile> pixelFiles = new ArrayList<PixelsFile>();
  String expectedName = getBaseName(id);
  String prefix = null;

  Arrays.sort(entries);

  for (String entry : entries) {
    int dot = entry.lastIndexOf('.');
    if (dot < 0) {
      continue;
    }

    String baseName = entry.substring(0, dot);
    if (!matchesDataset(baseName, expectedName, prefix)) {
      continue;
    }

    prefix = baseName;
    companions.capture(entry);

    PixelsFile pixelFile = createPixelFile(entry, workingDirectory, dot);
    if (pixelFile != null) {
      pixelFiles.add(pixelFile);
    }
  }

  return pixelFiles.toArray(new PixelsFile[pixelFiles.size()]);
}

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String baseName = dot < 0 ? id : id.substring(0, dot);
  int separator = baseName.lastIndexOf(File.separator);
  return baseName.substring(separator + 1);
}

private boolean matchesDataset(
  String candidate,
  String expectedName,
  String prefix)
{
  return candidate.startsWith(expectedName) ||
    expectedName.startsWith(candidate) ||
    prefix != null && candidate.startsWith(prefix);
}

private PixelsFile createPixelFile(
  String fileName,
  String workingDirectory,
  int dot)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectory + fileName;

  if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
    populateTiffIndices(file, fileName, dot);
    return file;
  }

  try {
    file.firstIndex = parseFirstIndex(fileName, dot);
    String extension = dot + 1 < fileName.length()
      ? fileName.substring(dot + 1)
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

private void populateTiffIndices(
  PixelsFile file,
  String fileName,
  int dot)
{
  file.firstIndex = parseFirstIndex(fileName, dot);

  if (hasIndexMarker(fileName, dot - 9)) {
    file.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = dot;
    file.extIndex = 0;
  }
}

private int parseFirstIndex(String fileName, int dot) {
  if (hasIndexMarker(fileName, dot - 4)) {
    return Integer.parseInt(fileName.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasIndexMarker(String fileName, int index) {
  return index >= 0 &&
    index < fileName.length() &&
    fileName.charAt(index) == '_';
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

private void resolveCompanionPaths(
  String workingDirectory,
  CompanionFiles companions)
{
  companions.cfg = addCompanionFile(workingDirectory, companions.cfg);
  companions.ano = addCompanionFile(workingDirectory, companions.ano);
  companions.rec = addCompanionFile(workingDirectory, companions.rec);
  companions.tim = addCompanionFile(workingDirectory, companions.tim);
  companions.csv = addCompanionFile(workingDirectory, companions.csv);
  companions.zpo = addCompanionFile(workingDirectory, companions.zpo);
  companions.htm = addCompanionFile(workingDirectory, companions.htm);
}

private String addCompanionFile(String workingDirectory, String file) {
  if (file == null) {
    return null;
  }

  addUsedFile(workingDirectory, file);
  return allFiles.get(allFiles.size() - 1);
}

private void parseCompanionMetadata(CompanionFiles companions)
  throws FormatException, IOException
{
  if (companions.tim != null) {
    parseTimFile(companions.tim);
  }
  if (companions.csv != null) {
    parseCSVFile(companions.csv);
  }
  if (companions.zpo != null && companions.csv == null) {
    parseZpoFile(companions.zpo);
  }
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

  int openingParenthesis = token.lastIndexOf('(', emissionNm);
  int separator = token.lastIndexOf('/', emissionNm);
  if (separator < 0) {
    separator = emissionNm;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(
      token.substring(openingParenthesis + 1, separator).trim()
    )
  );

  int excitationNm = token.indexOf("nm", emissionNm + 3);
  if (excitationNm < 0) {
    return;
  }

  int start = token.lastIndexOf(' ', excitationNm);
  separator = token.lastIndexOf('/', excitationNm);
  if (separator < 0) {
    separator = excitationNm + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(token.substring(start + 1, separator).trim())
  );
}

private void parseZPositions(
  String[] tokens,
  int start,
  List<Double> zPositions)
{
  for (int i = start; i < tokens.length; i++) {
    String value = tokens[i].trim();
    if (value.isEmpty()) {
      continue;
    }

    try {
      zPositions.add(DataTools.parseDouble(value));
    }
    catch (NumberFormatException e) {
      LOGGER.debug("Failed to parse Z position: " + value, e);
    }
  }
}

private void parseDimensionsFromDetails(CoreMetadata metadata) {
  if (details == null) {
    return;
  }

  String[] tokens = details.split("\\s");
  int value = 0;

  for (String token : tokens) {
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
}

private void configureCoreMetadata(CoreMetadata metadata) {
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
  MetadataStore store,
  HtmlMetadata htmlMetadata)
{
  populatePhysicalDimensions(store);
  linkInstrument(store);
  populateChannelWavelengths(store, htmlMetadata);
  populatePlaneMetadata(store, htmlMetadata);
}

private void populatePhysicalDimensions(MetadataStore store) {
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
  MetadataStore store,
  HtmlMetadata metadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < metadata.emissionWavelengths.size()) {
      Length emission = FormatTools.getEmissionWavelength(
        metadata.emissionWavelengths.get(channel)
      );
      if (emission != null) {
        store.setChannelEmissionWavelength(emission, 0, channel);
      }
    }

    if (channel < metadata.excitationWavelengths.size()) {
      Length excitation = FormatTools.getExcitationWavelength(
        metadata.excitationWavelengths.get(channel)
      );
      if (excitation != null) {
        store.setChannelExcitationWavelength(excitation, 0, channel);
      }
    }
  }
}

private void populatePlaneMetadata(
  MetadataStore store,
  HtmlMetadata metadata)
{
  long start = startTime == null
    ? 0
    : DateTools.getTime(startTime, DATE_FORMAT);
  long end = finishTime == null
    ? 0
    : DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);

  double secondsPerPlane =
    (double) (end - start) / getImageCount() / 1000;

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND),
      0,
      plane
    );

    populatePlaneExposure(store, metadata, plane, zct[1]);
    populatePlanePosition(store, metadata, plane, zct[0]);
  }
}

private void populatePlaneExposure(
  MetadataStore store,
  HtmlMetadata metadata,
  int plane,
  int channel)
{
  if (channel >= metadata.exposureTimes.size()) {
    return;
  }

  Double exposure = metadata.exposureTimes.get(channel);
  if (exposure != null) {
    store.setPlaneExposureTime(
      new Time(exposure, UNITS.SECOND),
      0,
      plane
    );
  }
}

private void populatePlanePosition(
  MetadataStore store,
  HtmlMetadata metadata,
  int plane,
  int z)
{
  if (z >= metadata.zPositions.size()) {
    return;
  }

  Double position = metadata.zPositions.get(z);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length zPosition = position == null
    ? null
    : new Length(position, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(zPosition, 0, plane);
}

private final class CompanionFiles {
  private String cfg;
  private String ano;
  private String rec;
  private String tim;
  private String csv;
  private String zpo;
  private String htm;

  private void capture(String file) {
    if (cfg == null && checkSuffix(file, CFG_SUFFIX)) {
      cfg = file;
    }
    if (ano == null && checkSuffix(file, ANO_SUFFIX)) {
      ano = file;
    }
    if (rec == null && checkSuffix(file, REC_SUFFIX)) {
      rec = file;
    }
    if (tim == null && checkSuffix(file, TIM_SUFFIX)) {
      tim = file;
    }
    if (csv == null && checkSuffix(file, CSV_SUFFIX)) {
      csv = file;
    }
    if (zpo == null && checkSuffix(file, ZPO_SUFFIX)) {
      zpo = file;
    }
    if (htm == null && checkSuffix(file, HTM_SUFFIX)) {
      htm = file;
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