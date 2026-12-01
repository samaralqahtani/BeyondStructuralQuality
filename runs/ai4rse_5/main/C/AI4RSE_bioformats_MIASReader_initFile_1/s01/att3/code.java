protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFile(findRepresentativeTiff(id));
    return;
  }

  if (!isGroupFiles()) {
    initializeSingleFile(id);
    return;
  }

  LOGGER.info("Building list of TIFF files");

  analysisFiles = new ArrayList<AnalysisFile>();

  DatasetLayout layout = locateDataset(id);
  collectExperimentAnalysisFiles(layout);
  collectPlateContents(layout);

  WellLayout wellLayout = initializeWells(layout.wellDirectories);
  populateCoreMetadata(wellLayout);

  LOGGER.info("Populating metadata hashtable");
  populateAnalysisMetadata();

  LOGGER.info("Populating MetadataStore");
  populateMetadataStore(layout);
}

private String findRepresentativeTiff(String id)
  throws FormatException, IOException
{
  Location file = new Location(id).getAbsoluteFile();
  Location plate = findPlateForTextFile(file);

  for (String wellName : sortedEntries(plate, true)) {
    if (!wellName.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, wellName);
    for (String name : sortedEntries(well, true)) {
      String path = new Location(well, name).getAbsolutePath();
      if (checkSuffix(path, new String[] {"tif", "tiff"}) &&
        isThisType(path))
      {
        return path;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location findPlateForTextFile(Location file) {
  Location parent = file.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedEntries(experiment, true);
    return new Location(experiment, plates[0]);
  }

  if ("results".equals(parent.getName())) {
    return parent.getParentFile();
  }

  return parent;
}

private void initializeSingleFile(String id)
  throws FormatException, IOException
{
  tiffs = new String[][] {{id}};
  readers = new MinimalTiffReader[][] {{new MinimalTiffReader()}};

  TiffReader reader = new TiffReader();
  try {
    reader.setMetadataStore(getMetadataStore());
    reader.setId(id);

    core = new ArrayList<CoreMetadata>(reader.getCoreMetadataList());
    metadataStore = reader.getMetadataStore();

    for (Map.Entry<String, Object> entry :
      reader.getGlobalMetadata().entrySet())
    {
      addGlobalMeta(entry.getKey(), entry.getValue());
    }
  }
  finally {
    reader.close();
  }

  tileRows = 1;
  tileCols = 1;
}

private DatasetLayout locateDataset(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();

  if (!isPlateDirectoryName(plateName)) {
    plate = plate.getParentFile();
    plateName = plate.getName();
  }

  DatasetLayout layout = new DatasetLayout();
  layout.plate = plate;
  layout.plateName = plateName;
  layout.plateNumber = Integer.parseInt(plateName.substring(0, 3));
  layout.experiment = plate.getParentFile();
  layout.wellDirectories = new ArrayList<String>();
  return layout;
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 &&
      name.replaceAll("\\d", "").startsWith("-"));
}

private void collectExperimentAnalysisFiles(DatasetLayout layout) {
  for (String directoryName :
    sortedEntries(layout.experiment, true))
  {
    if (!"Batchresults".equals(directoryName)) {
      continue;
    }

    Location directory =
      new Location(layout.experiment, directoryName);

    for (String resultName : sortedEntries(directory, true)) {
      collectExperimentAnalysisFile(
        directory, resultName, layout.plateNumber);
    }
  }
}

private void collectExperimentAnalysisFile(
  Location directory, String resultName, int plateNumber)
{
  Location file = new Location(directory, resultName);

  if (resultName.startsWith("NEO_Results")) {
    resultFile = file.getAbsolutePath();
    analysisFiles.add(createAnalysisFile(resultFile, null, null));
    return;
  }

  if (resultName.startsWith("NEO_PlateOutput_")) {
    int resultPlate =
      Integer.parseInt(resultName.substring(16, 19));

    if (resultPlate == plateNumber) {
      analysisFiles.add(createAnalysisFile(
        file.getAbsolutePath(), Integer.valueOf(0), null));
    }
  }
}

private void collectPlateContents(DatasetLayout layout) {
  for (String entry : sortedEntries(layout.plate, true)) {
    Location file = new Location(layout.plate, entry);
    String name = file.getName();

    if (isWellDirectoryName(name)) {
      if (containsTiffOrDirectory(file)) {
        layout.wellDirectories.add(file.getAbsolutePath());
      }
    }
    else if ("results".equals(name)) {
      collectPlateAnalysisFiles(file);
    }
    else if ("Nugenesistemplate.txt".equals(name)) {
      templateFile = file.getAbsolutePath();
    }
  }
}

private boolean isWellDirectoryName(String name) {
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrDirectory(Location directory) {
  String[] entries = directory.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);

  for (String entry : entries) {
    Location file = new Location(directory, entry);
    if (entry.toLowerCase().endsWith(".tif") ||
      file.isDirectory())
    {
      return true;
    }
  }

  return false;
}

private void collectPlateAnalysisFiles(Location directory) {
  for (String resultName : sortedEntries(directory, true)) {
    if (isProprietaryStateFile(resultName)) {
      continue;
    }

    Integer well = null;
    if (resultName.toLowerCase().startsWith("well")) {
      well = Integer.valueOf(
        Integer.parseInt(resultName.substring(4, 8)) - 1);
    }

    Location file = new Location(directory, resultName);
    analysisFiles.add(createAnalysisFile(
        file.getAbsolutePath(), Integer.valueOf(0), well));
  }
}

private boolean isProprietaryStateFile(String name) {
  return name.endsWith(".sav") ||
    name.endsWith(".dsv") ||
    name.endsWith(".dat");
}

private AnalysisFile createAnalysisFile(
  String filename, Integer plate, Integer well)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;

  if (plate != null) {
    analysisFile.plate = plate.intValue();
  }
  if (well != null) {
    analysisFile.well = well.intValue();
  }

  return analysisFile;
}

private WellLayout initializeWells(List<String> wellDirectories)
  throws FormatException
{
  String[] wells =
    wellDirectories.toArray(new String[wellDirectories.size()]);
  Arrays.sort(wells);

  LOGGER.debug("Found {} wells.", wells.length);

  readers = new MinimalTiffReader[wells.length][];
  tiffs = new String[wells.length][];
  wellNumber = new int[wells.length];

  WellLayout layout = new WellLayout(wells.length);

  for (int well = 0; well < wells.length; well++) {
    initializeWell(well, wells[well], layout);
  }

  return layout;
}

private void initializeWell(
  int wellIndex, String wellPath, WellLayout layout)
  throws FormatException
{
  Location well = new Location(wellPath);
  wellNumber[wellIndex] = parseWellNumber(well.getName());

  String[] entries = sortedEntries(well, true);
  List<String> files = collectTiffs(well, entries);

  if (files.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(
      well, entries, files, layout, wellIndex);
  }

  if (files.isEmpty()) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  String[] wellTiffs =
    files.toArray(new String[files.size()]);

  analyzeFilePattern(wellTiffs[0], wellIndex, layout);

  Arrays.sort(wellTiffs);
  tiffs[wellIndex] = wellTiffs;
  readers[wellIndex] = createTiffReaders(wellTiffs.length);

  LOGGER.debug(
    "Well {} has {} files.", wellIndex, wellTiffs.length);
}

private int parseWellNumber(String name) {
  return Integer.parseInt(name.replaceAll("Well", "")) - 1;
}

private List<String> collectTiffs(
  Location directory, String[] entries)
{
  List<String> files = new ArrayList<String>();

  for (String entry : entries) {
    if (isTiffName(entry)) {
      files.add(
        new Location(directory, entry).getAbsolutePath());
    }
  }

  return files;
}

private void collectChannelTiffs(
  Location well,
  String[] entries,
  List<String> files,
  WellLayout layout,
  int wellIndex)
{
  for (String entry : entries) {
    Location channel = new Location(well, entry);

    if (entry.length() != 1 || !channel.isDirectory()) {
      continue;
    }

    layout.cCount[wellIndex]++;

    for (String filename : sortedEntries(channel, true)) {
      if (isTiffName(filename)) {
        files.add(
          new Location(channel, filename).getAbsolutePath());
      }
    }
  }
}

private boolean isTiffName(String name) {
  String lowerName = name.toLowerCase();
  return lowerName.endsWith(".tif") ||
    lowerName.endsWith(".tiff");
}

private MinimalTiffReader[] createTiffReaders(int count) {
  MinimalTiffReader[] result = new MinimalTiffReader[count];

  for (int index = 0; index < count; index++) {
    result[index] = new MinimalTiffReader();
  }

  return result;
}

private void analyzeFilePattern(
  String firstTiffPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();

  String[] entries = sortedEntries(parent, false);
  List<String> names = new ArrayList<String>();

  for (String entry : entries) {
    names.add(new Location(parent, entry).getName());
  }

  String patternText = FilePattern.findPattern(
    firstTiff.getName(),
    null,
    names.toArray(new String[names.size()]));

  FilePattern pattern = new FilePattern(patternText);
  String[] prefixes = pattern.getPrefixes();
  int[] counts = pattern.getCount();
  StringBuilder order = new StringBuilder("XY");

  for (int block = prefixes.length - 1; block >= 0; block--) {
    processPatternBlock(
      normalizePatternPrefix(prefixes[block]),
      block,
      counts[block],
      wellIndex,
      layout,
      order);
  }

  layout.order[wellIndex] = order.toString();
}

private String normalizePatternPrefix(String prefix) {
  String normalized = prefix.toLowerCase();
  return normalized.substring(
    normalized.lastIndexOf('_') + 1);
}

private void processPatternBlock(
  String prefix,
  int block,
  int count,
  int wellIndex,
  WellLayout layout,
  StringBuilder order)
  throws FormatException
{
  if ("z".equals(prefix)) {
    setDimension(layout.zCount, wellIndex, count, order, 'Z');
  }
  else if ("t".equals(prefix)) {
    setDimension(layout.tCount, wellIndex, count, order, 'T');
  }
  else if ("mode".equals(prefix)) {
    setDimension(layout.cCount, wellIndex, count, order, 'C');
  }
  else if ("im".equals(prefix)) {
    tileRows = count;
  }
  else if (prefix.length() == 0) {
    tileCols = count;
  }
  else if (isNumericPrefix(prefix)) {
    processNumericPatternBlock(
      block, count, wellIndex, layout, order);
  }
  else {
    throw new FormatException(
      "Unsupported block '" + prefix + "'");
  }
}

private void setDimension(
  int[] dimensions,
  int index,
  int count,
  StringBuilder order,
  char dimension)
{
  dimensions[index] = count;
  order.append(dimension);
}

private boolean isNumericPrefix(String prefix) {
  return prefix.replaceAll("\\d", "").length() == 0;
}

private void processNumericPatternBlock(
  int block,
  int count,
  int wellIndex,
  WellLayout layout,
  StringBuilder order)
{
  switch (block) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 1:
      setDimension(
        layout.tCount, wellIndex, count, order, 'T');
      break;
    case 0:
      setDimension(
        layout.zCount, wellIndex, count, order, 'Z');
      break;
    default:
      break;
  }
}

private void populateCoreMetadata(WellLayout layout)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  readers[0][0].setId(tiffs[0][0]);

  tileWidth = readers[0][0].getSizeX();
  tileHeight = readers[0][0].getSizeY();
  tileCols = atLeastOne(tileCols);
  tileRows = atLeastOne(tileRows);

  bpp = new int[tiffs.length];
  core.clear();

  for (int series = 0; series < tiffs.length; series++) {
    CoreMetadata metadata =
      createCoreMetadata(series, layout);
    core.add(metadata);

    bpp[series] =
      FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  int series, WellLayout layout)
{
  MinimalTiffReader source = readers[0][0];
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = atLeastOne(layout.zCount[series]);
  metadata.sizeC = atLeastOne(layout.cCount[series]);
  metadata.sizeT = atLeastOne(layout.tCount[series]);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = source.getPixelType();
  metadata.sizeC *= source.getSizeC();
  metadata.rgb = source.isRGB();
  metadata.littleEndian = source.isLittleEndian();
  metadata.interleaved = source.isInterleaved();
  metadata.indexed = source.isIndexed();
  metadata.falseColor = source.isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(layout.order[series]);

  metadata.imageCount = atLeastOne(
    metadata.sizeZ *
    metadata.sizeT *
    layout.cCount[series]);

  return metadata;
}

private int atLeastOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder completed = new StringBuilder(order);

  appendMissingDimension(completed, 'Z');
  appendMissingDimension(completed, 'C');
  appendMissingDimension(completed, 'T');

  return completed.toString();
}

private void appendMissingDimension(
  StringBuilder order, char dimension)
{
  if (order.indexOf(String.valueOf(dimension)) < 0) {
    order.append(dimension);
  }
}

private void populateAnalysisMetadata() throws IOException {
  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() ==
      MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] columns = null;
  List<String> rows = new ArrayList<String>();
  boolean keyValueSection = true;
  int separatorCount = 0;

  String[] lines = DataTools.readFile(resultFile).split("\n");

  for (String rawLine : lines) {
    String line = rawLine.trim();

    if (line.length() == 0) {
      continue;
    }

    if (isAnalysisSeparator(line)) {
      separatorCount++;
    }

    if (keyValueSection) {
      addKeyValueMetadata(line);
    }
    else if (columns == null) {
      columns = line.split("\t");
    }
    else {
      rows.add(line);
    }

    if (separatorCount == 2) {
      keyValueSection = false;
    }
  }

  if (columns != null) {
    addAnalysisTableMetadata(columns, rows);
  }
}

private boolean isAnalysisSeparator(String line) {
  return line.startsWith("******") &&
    line.endsWith("******");
}

private void addKeyValueMetadata(String line) {
  String[] values = line.split("\t");

  if (values[0].endsWith(":")) {
    values[0] = values[0].substring(
      0, values[0].length() - 1);
  }

  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void addAnalysisTableMetadata(
  String[] columns, List<String> rows)
{
  for (String row : rows) {
    String[] values = row.split("\t");

    for (int column = 3;
      column < columns.length;
      column++)
    {
      addGlobalMeta(
        "Plate " + values[0] +
        ", Well " + values[2] +
        " " + columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellId =
          values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellId);
      }
    }
  }
}

private void populateMetadataStore(DatasetLayout layout)
  throws FormatException, IOException
{
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  int wellCount = tiffs.length;

  determineWellColumns(wellCount);
  populatePlateMetadata(store, wellCount);
  populateWellMetadata(store, wellCount);

  MetadataLevel level =
    getMetadataOptions().getMetadataLevel();

  if (level == MetadataLevel.MINIMUM) {
    return;
  }

  populateExtendedMetadata(store, layout, wellCount);
  roiFiles = collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlayMetadata(store);
  }
}

private void determineWellColumns(int wellCount) {
  if (wellColumns != 0) {
    return;
  }

  if (wellCount == 96) {
    wellColumns = 12;
  }
  else if (wellCount == 384) {
    wellColumns = 24;
  }
  else {
    LOGGER.warn(
      "Could not determine the plate dimensions.");
    wellColumns = 24;
  }
}

private void populatePlateMetadata(
  MetadataStore store, int wellCount)
{
  store.setPlateID(
    MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionId =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);

  store.setPlateAcquisitionID(acquisitionId, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount = wellCount >= wellColumns
    ? wellCount / wellColumns
    : 1;

  store.setPlateRows(
    new PositiveInteger(rowCount), 0);
  store.setPlateColumns(
    new PositiveInteger(wellColumns), 0);
}

private void populateWellMetadata(
  MetadataStore store, int wellCount)
{
  for (int well = 0; well < wellCount; well++) {
    populateSingleWellMetadata(store, well);
  }
}

private void populateSingleWellMetadata(
  MetadataStore store, int well)
{
  int wellIndex = wellNumber[well];
  int row = wellIndex / wellColumns;
  int column = wellIndex % wellColumns;
  String rowName = FormatTools.getWellRowName(row);

  store.setWellID(
    MetadataTools.createLSID("Well", 0, well),
    0,
    well);
  store.setWellRow(
    new NonNegativeInteger(row), 0, well);
  store.setWellColumn(
    new NonNegativeInteger(column), 0, well);

  String imageId =
    MetadataTools.createLSID("Image", well);
  String sampleId =
    MetadataTools.createLSID("WellSample", 0, well, 0);

  store.setWellSampleID(sampleId, 0, well, 0);
  store.setWellSampleIndex(
    new NonNegativeInteger(well), 0, well, 0);
  store.setImageID(imageId, well);
  store.setImageName(
    "Well " + rowName + (column + 1), well);
  store.setWellSampleImageRef(
    imageId, 0, well, 0);
  store.setPlateAcquisitionWellSampleRef(
    sampleId, 0, 0, well);
}

private void populateExtendedMetadata(
  MetadataStore store,
  DatasetLayout layout,
  int wellCount)
  throws IOException
{
  String experimentId =
    MetadataTools.createLSID("Experiment", 0);

  store.setExperimentID(experimentId, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(
    layout.experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String displayPlateName = layout.plateName.substring(
    layout.plateName.indexOf('-') + 1);

  store.setPlateName(displayPlateName, 0);
  store.setPlateExternalIdentifier(displayPlateName, 0);

  String instrumentId =
    MetadataTools.createLSID("Instrument", 0);

  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setInstrumentID(instrumentId, 0);
    store.setImageInstrumentRef(instrumentId, well);
  }
}

private List<AnalysisFile> collectRoiFiles() {
  List<AnalysisFile> files =
    new ArrayList<AnalysisFile>();

  for (AnalysisFile analysisFile : analysisFiles) {
    String name =
      new Location(analysisFile.filename).getName();

    if (isRoiFile(name)) {
      files.add(analysisFile);
    }
  }

  return files;
}

private boolean isRoiFile(String name) {
  return name.startsWith("Well") &&
    (name.endsWith("AllModesOverlay.tif") ||
      name.endsWith("overlay.tif"));
}

private void populateOverlayMetadata(MetadataStore store)
  throws FormatException, IOException
{
  Color[] colors = new Color[getSizeC()];
  int nextRoi = 0;

  for (AnalysisFile analysisFile : analysisFiles) {
    String file = analysisFile.filename;
    String name = new Location(file).getName();

    if (!name.startsWith("Well")) {
      continue;
    }

    int[] position = getPositionFromFile(file);
    nextRoi = populateAnalysisFileMetadata(
      file, name, position, colors, nextRoi, store);
  }
}

private int populateAnalysisFileMetadata(
  String file,
  String name,
  int[] position,
  Color[] colors,
  int nextRoi,
  MetadataStore store)
  throws FormatException, IOException
{
  if (name.endsWith("detail.txt")) {
    return populateDetailRois(
      file, position, nextRoi, store);
  }

  if (name.endsWith("AllModesOverlay.tif")) {
    return populateAllModesOverlay(
      file, position, colors, nextRoi, store);
  }

  if (name.endsWith("overlay.tif")) {
    return nextRoi + parseMasks(
      store, position[0], nextRoi, file);
  }

  return nextRoi;
}

private int populateDetailRois(
  String file,
  int[] position,
  int nextRoi,
  MetadataStore store)
  throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);

  if (header >= lines.length) {
    return nextRoi;
  }

  List<String> columns =
    Arrays.asList(lines[header].split("\t"));

  for (int line = header + 1;
    line < lines.length;
    line++)
  {
    populateROI(
      columns,
      lines[line].split("\t"),
      position[0],
      nextRoi,
      position[1],
      position[2],
      store);
    nextRoi++;
  }

  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  int header = 0;

  while (header < lines.length &&
    !lines[header].startsWith("Label"))
  {
    header++;
  }

  return header;
}

private int populateAllModesOverlay(
  String file,
  int[] position,
  Color[] colors,
  int nextRoi,
  MetadataStore store)
  throws FormatException, IOException
{
  int channel = position[3];

  if (colors[channel] != null) {
    return nextRoi;
  }

  colors[channel] = readOptionalChannelColor(file);

  if (colors[channel] == null) {
    return nextRoi;
  }

  for (int series = 0;
    series < getSeriesCount();
    series++)
  {
    store.setChannelColor(
      colors[channel], series, channel);
  }

  if (channel == 0) {
    nextRoi += parseMasks(
      store, position[0], nextRoi, file);
  }

  return nextRoi;
}

private Color readOptionalChannelColor(String file)
  throws FormatException
{
  try {
    return getChannelColorFromFile(file);
  }
  catch (IOException e) {
    return null;
  }
}

private String[] sortedEntries(
  Location location, boolean noHidden)
{
  String[] entries =
    noHidden ? location.list(true) : location.list();

  if (entries == null) {
    return new String[0];
  }

  Arrays.sort(entries);
  return entries;
}

private static final class DatasetLayout {
  private Location plate;
  private Location experiment;
  private String plateName;
  private int plateNumber;
  private List<String> wellDirectories;
}

private static final class WellLayout {
  private final int[] zCount;
  private final int[] cCount;
  private final int[] tCount;
  private final String[] order;

  private WellLayout(int wellCount) {
    zCount = new int[wellCount];
    cCount = new int[wellCount];
    tCount = new int[wellCount];
    order = new String[wellCount];
  }
}