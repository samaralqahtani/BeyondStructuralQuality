protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFile(findRelatedTiff(id));
    return;
  }

  if (!isGroupFiles()) {
    initializeSingleFile(id);
    return;
  }

  initializeGroupedFiles(id);
}

private String findRelatedTiff(String id) throws FormatException, IOException {
  Location base = new Location(id).getAbsoluteFile();
  Location plate = resolvePlateFromTextFile(base);

  String[] plateContents = plate.list(true);
  Arrays.sort(plateContents);

  for (String entry : plateContents) {
    if (!entry.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, entry);
    String[] wellContents = well.list(true);
    Arrays.sort(wellContents);

    for (String file : wellContents) {
      String path = new Location(well, file).getAbsolutePath();
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        return path;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location resolvePlateFromTextFile(Location base) {
  Location parent = base.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = experiment.list(true);
    Arrays.sort(plates);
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

private void initializeGroupedFiles(String id)
  throws FormatException, IOException
{
  analysisFiles = new ArrayList<AnalysisFile>();

  LOGGER.info("Building list of TIFF files");

  Location plate = findPlateDirectory(id);
  String plateName = plate.getName();
  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  Location experiment = plate.getParentFile();

  collectBatchResults(experiment, plateNumber);
  List<String> wellDirectories = collectPlateContents(plate);

  int wellCount = wellDirectories.size();
  LOGGER.debug("Found {} wells.", wellCount);

  WellLayout layout = initializeWells(wellDirectories);
  populateCoreMetadata(layout);
  populateAnalysisMetadata();

  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  determineWellColumns(wellCount);
  populatePlateMetadata(store, wellCount);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(
      store, experiment, plateName, wellCount, level);
  }
}

private Location findPlateDirectory(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();

  if (!isPlateDirectoryName(plate.getName())) {
    plate = plate.getParentFile();
  }
  return plate;
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 && name.replaceAll("\\d", "").startsWith("-"));
}

private void collectBatchResults(Location experiment, int plateNumber) {
  String[] directories = experiment.list(true);
  Arrays.sort(directories);

  for (String directory : directories) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    String[] results = batchResults.list(true);
    Arrays.sort(results);

    for (String result : results) {
      collectBatchResult(batchResults, result, plateNumber);
    }
  }
}

private void collectBatchResult(
  Location batchResults, String result, int plateNumber)
{
  Location file = new Location(batchResults, result);

  if (result.startsWith("NEO_Results")) {
    resultFile = file.getAbsolutePath();
    addAnalysisFile(resultFile, null, null);
    return;
  }

  if (result.startsWith("NEO_PlateOutput_")) {
    int resultPlate = Integer.parseInt(result.substring(16, 19));
    if (resultPlate == plateNumber) {
      addAnalysisFile(file.getAbsolutePath(), 0, null);
    }
  }
}

private List<String> collectPlateContents(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();
  String[] entries = plate.list(true);
  Arrays.sort(entries);

  for (String entry : entries) {
    Location file = new Location(plate, entry);

    if (isPotentialWellDirectory(file)) {
      if (containsTiffOrSubdirectory(file)) {
        wellDirectories.add(file.getAbsolutePath());
      }
    }
    else if ("results".equals(file.getName())) {
      collectPlateResults(file);
    }
    else if ("Nugenesistemplate.txt".equals(file.getName())) {
      templateFile = file.getAbsolutePath();
    }
  }

  return wellDirectories;
}

private boolean isPotentialWellDirectory(Location directory) {
  String name = directory.getName();
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrSubdirectory(Location directory) {
  String[] entries = directory.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    if (entry.toLowerCase().endsWith(".tif") ||
      new Location(directory, entry).isDirectory())
    {
      return true;
    }
  }
  return false;
}

private void collectPlateResults(Location resultsDirectory) {
  String[] results = resultsDirectory.list(true);
  Arrays.sort(results);

  for (String result : results) {
    if (isProprietaryStateFile(result)) {
      continue;
    }

    Integer well = null;
    if (result.toLowerCase().startsWith("well")) {
      well = Integer.parseInt(result.substring(4, 8)) - 1;
    }

    Location file = new Location(resultsDirectory, result);
    addAnalysisFile(file.getAbsolutePath(), 0, well);
  }
}

private boolean isProprietaryStateFile(String filename) {
  return filename.endsWith(".sav") ||
    filename.endsWith(".dsv") ||
    filename.endsWith(".dat");
}

private void addAnalysisFile(
  String filename, Integer plate, Integer well)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;

  if (plate != null) {
    analysisFile.plate = plate;
  }
  if (well != null) {
    analysisFile.well = well;
  }

  analysisFiles.add(analysisFile);
}

private WellLayout initializeWells(List<String> wellDirectories)
  throws FormatException
{
  int wellCount = wellDirectories.size();

  readers = new MinimalTiffReader[wellCount][];
  tiffs = new String[wellCount][];
  wellNumber = new int[wellCount];

  WellLayout layout = new WellLayout(wellCount);
  String[] wells = wellDirectories.toArray(new String[wellCount]);
  Arrays.sort(wells);

  for (int wellIndex = 0; wellIndex < wellCount; wellIndex++) {
    initializeWell(wells[wellIndex], wellIndex, layout);
  }

  return layout;
}

private void initializeWell(
  String wellPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location well = new Location(wellPath);
  String wellName = well.getName().replaceAll("Well", "");
  wellNumber[wellIndex] = Integer.parseInt(wellName) - 1;

  String[] wellEntries = well.list(true);
  Arrays.sort(wellEntries);

  List<String> tiffFiles = collectTiffs(well, wellEntries);
  if (tiffFiles.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(
      well, wellEntries, tiffFiles, layout.cCount, wellIndex);
  }

  String[] files = tiffFiles.toArray(new String[0]);
  if (ArrayUtils.isEmpty(files)) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  analyzeFilePattern(files[0], wellIndex, layout);

  Arrays.sort(files);
  tiffs[wellIndex] = files;
  LOGGER.debug("Well {} has {} files.", wellIndex, files.length);

  readers[wellIndex] = new MinimalTiffReader[files.length];
  for (int fileIndex = 0; fileIndex < files.length; fileIndex++) {
    readers[wellIndex][fileIndex] = new MinimalTiffReader();
  }
}

private List<String> collectTiffs(Location directory, String[] entries) {
  List<String> files = new ArrayList<String>();

  for (String entry : entries) {
    if (isTiffFilename(entry)) {
      files.add(new Location(directory, entry).getAbsolutePath());
    }
  }

  return files;
}

private void collectChannelTiffs(
  Location well, String[] entries, List<String> files,
  int[] channelCounts, int wellIndex)
{
  for (String entry : entries) {
    Location channelDirectory = new Location(well, entry);
    if (entry.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    channelCounts[wellIndex]++;

    String[] channelEntries = channelDirectory.list(true);
    Arrays.sort(channelEntries);
    files.addAll(collectTiffs(channelDirectory, channelEntries));
  }
}

private boolean isTiffFilename(String filename) {
  String lowerCaseName = filename.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private void analyzeFilePattern(
  String firstTiffPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();
  String[] allFiles = parent.list();
  Arrays.sort(allFiles);

  List<String> names = new ArrayList<String>();
  for (String file : allFiles) {
    names.add(new Location(parent, file).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null, names.toArray(new String[names.size()]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();
  StringBuilder order = new StringBuilder("XY");

  for (int block = blocks.length - 1; block >= 0; block--) {
    String normalized = normalizePatternBlock(blocks[block]);
    processPatternBlock(
      normalized, block, counts[block], wellIndex, layout, order);
  }

  layout.order[wellIndex] = order.toString();
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf("_") + 1);
}

private void processPatternBlock(
  String blockName, int blockIndex, int count, int wellIndex,
  WellLayout layout, StringBuilder order)
  throws FormatException
{
  if ("z".equals(blockName)) {
    layout.zCount[wellIndex] = count;
    order.append('Z');
  }
  else if ("t".equals(blockName)) {
    layout.tCount[wellIndex] = count;
    order.append('T');
  }
  else if ("mode".equals(blockName)) {
    layout.cCount[wellIndex] = count;
    order.append('C');
  }
  else if ("im".equals(blockName)) {
    tileRows = count;
  }
  else if ("".equals(blockName)) {
    tileCols = count;
  }
  else if (isNumericPatternBlock(blockName)) {
    processNumericPatternBlock(
      blockIndex, count, wellIndex, layout, order);
  }
  else {
    throw new FormatException("Unsupported block '" + blockName);
  }
}

private boolean isNumericPatternBlock(String blockName) {
  return blockName.replaceAll("\\d", "").length() == 0;
}

private void processNumericPatternBlock(
  int blockIndex, int count, int wellIndex,
  WellLayout layout, StringBuilder order)
{
  switch (blockIndex) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 0:
      layout.zCount[wellIndex] = count;
      order.append('Z');
      break;
    case 1:
      layout.tCount[wellIndex] = count;
      order.append('T');
      break;
    default:
      break;
  }
}

private void populateCoreMetadata(WellLayout layout)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  int seriesCount = tiffs.length;
  bpp = new int[seriesCount];

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  MinimalTiffReader referenceReader = readers[0][0];
  referenceReader.setId(tiffs[0][0]);

  tileWidth = referenceReader.getSizeX();
  tileHeight = referenceReader.getSizeY();
  tileCols = tileCols == 0 ? 1 : tileCols;
  tileRows = tileRows == 0 ? 1 : tileRows;

  core.clear();
  for (int series = 0; series < seriesCount; series++) {
    CoreMetadata metadata =
      createCoreMetadata(series, layout, referenceReader);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  int series, WellLayout layout, MinimalTiffReader referenceReader)
{
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = defaultToOne(layout.zCount[series]);
  metadata.sizeC = defaultToOne(layout.cCount[series]);
  metadata.sizeT = defaultToOne(layout.tCount[series]);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = referenceReader.getPixelType();
  metadata.sizeC *= referenceReader.getSizeC();
  metadata.rgb = referenceReader.isRGB();
  metadata.littleEndian = referenceReader.isLittleEndian();
  metadata.interleaved = referenceReader.isInterleaved();
  metadata.indexed = referenceReader.isIndexed();
  metadata.falseColor = referenceReader.isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(layout.order[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * layout.cCount[series];
  if (metadata.imageCount == 0) {
    metadata.imageCount = 1;
  }

  return metadata;
}

private int defaultToOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder completed = new StringBuilder(order);

  appendDimensionIfMissing(completed, 'Z');
  appendDimensionIfMissing(completed, 'C');
  appendDimensionIfMissing(completed, 'T');

  return completed.toString();
}

private void appendDimensionIfMissing(StringBuilder order, char dimension) {
  if (order.indexOf(String.valueOf(dimension)) < 0) {
    order.append(dimension);
  }
}

private void populateAnalysisMetadata() throws IOException {
  LOGGER.info("Populating metadata hashtable");

  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
  {
    return;
  }

  String analysisResults = DataTools.readFile(resultFile);
  String[] lines = analysisResults.split("\n");
  AnalysisTable table = parseAnalysisTable(lines);

  if (table.columns == null) {
    return;
  }

  for (String row : table.rows) {
    addAnalysisRowMetadata(table.columns, row);
  }
}

private AnalysisTable parseAnalysisTable(String[] lines) {
  AnalysisTable table = new AnalysisTable();
  boolean keyValueSection = true;
  int separatorCount = 0;

  for (String rawLine : lines) {
    String line = rawLine.trim();
    if (line.length() == 0) {
      continue;
    }

    if (line.startsWith("******") && line.endsWith("******")) {
      separatorCount++;
    }

    if (keyValueSection) {
      addKeyValueMetadata(line);
    }
    else if (table.columns == null) {
      table.columns = line.split("\t");
    }
    else {
      table.rows.add(line);
    }

    if (separatorCount == 2) {
      keyValueSection = false;
    }
  }

  return table;
}

private void addKeyValueMetadata(String line) {
  String[] values = line.split("\t");
  if (values[0].endsWith(":")) {
    values[0] = values[0].substring(0, values[0].length() - 1);
  }
  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void addAnalysisRowMetadata(String[] columns, String row) {
  String[] values = row.split("\t");

  for (int column = 3; column < columns.length; column++) {
    addGlobalMeta(
      "Plate " + values[0] + ", Well " + values[2] + " " +
        columns[column],
      values[column]);

    if ("AreaCode".equals(columns[column])) {
      String wellID = values[column].replaceAll("\\D", "");
      wellColumns = Integer.parseInt(wellID);
    }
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
    LOGGER.warn("Could not determine the plate dimensions.");
    wellColumns = 24;
  }
}

private void populatePlateMetadata(MetadataStore store, int wellCount) {
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionID =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionID, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int plateRows = wellCount >= wellColumns ?
    wellCount / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(plateRows), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);

  for (int well = 0; well < wellCount; well++) {
    populateWellMetadata(store, well);
  }
}

private void populateWellMetadata(MetadataStore store, int well) {
  int wellIndex = wellNumber[well];
  int row = wellIndex / wellColumns;
  int column = wellIndex % wellColumns;
  String rowName = FormatTools.getWellRowName(row);

  store.setWellID(
    MetadataTools.createLSID("Well", 0, well), 0, well);
  store.setWellRow(new NonNegativeInteger(row), 0, well);
  store.setWellColumn(new NonNegativeInteger(column), 0, well);

  String imageID = MetadataTools.createLSID("Image", well);
  String wellSampleID =
    MetadataTools.createLSID("WellSample", 0, well, 0);

  store.setWellSampleID(wellSampleID, 0, well, 0);
  store.setWellSampleIndex(new NonNegativeInteger(well), 0, well, 0);
  store.setImageID(imageID, well);
  store.setImageName("Well " + rowName + (column + 1), well);
  store.setWellSampleImageRef(imageID, 0, well, 0);
  store.setPlateAcquisitionWellSampleRef(
    wellSampleID, 0, 0, well);
}

private void populateExtendedMetadata(
  MetadataStore store, Location experiment, String plateDirectoryName,
  int wellCount, MetadataLevel level)
  throws FormatException, IOException
{
  String experimentID = MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentID, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String plateName = plateDirectoryName.substring(
    plateDirectoryName.indexOf('-') + 1);
  store.setPlateName(plateName, 0);
  store.setPlateExternalIdentifier(plateName, 0);

  populateInstrumentMetadata(store, experimentID, wellCount);
  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlays(store);
  }
}

private void populateInstrumentMetadata(
  MetadataStore store, String experimentID, int wellCount)
{
  String instrumentID = MetadataTools.createLSID("Instrument", 0);

  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentID, well);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, well);
  }
}

private void collectRoiFiles() {
  roiFiles = new ArrayList<AnalysisFile>();

  for (AnalysisFile analysisFile : analysisFiles) {
    String name = new Location(analysisFile.filename).getName();
    if (name.startsWith("Well") &&
      (name.endsWith("AllModesOverlay.tif") ||
        name.endsWith("overlay.tif")))
    {
      roiFiles.add(analysisFile);
    }
  }
}

private void populateOverlays(MetadataStore store)
  throws FormatException, IOException
{
  Color[] colors = new Color[getSizeC()];
  int nextROI = 0;

  for (AnalysisFile analysisFile : analysisFiles) {
    String file = analysisFile.filename;
    String name = new Location(file).getName();

    if (!name.startsWith("Well")) {
      continue;
    }

    int[] position = getPositionFromFile(file);

    if (name.endsWith("detail.txt")) {
      nextROI = populateDetailRois(
        file, position, nextROI, store);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextROI = populateAllModesOverlay(
        file, position, colors, nextROI, store);
    }
    else if (name.endsWith("overlay.tif")) {
      nextROI += parseMasks(store, position[0], nextROI, file);
    }
  }
}

private int populateDetailRois(
  String file, int[] position, int nextROI, MetadataStore store)
  throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);

  if (header >= lines.length) {
    return nextROI;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));

  for (int row = header + 1; row < lines.length; row++) {
    populateROI(
      columnNames, lines[row].split("\t"), position[0],
      nextROI++, position[1], position[2], store);
  }

  return nextROI;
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
  String file, int[] position, Color[] colors, int nextROI,
  MetadataStore store)
  throws FormatException, IOException
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextROI;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    // Channel color is optional.
  }

  if (colors[channel] == null) {
    return nextROI;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextROI += parseMasks(store, position[0], nextROI, file);
  }

  return nextROI;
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

private static final class AnalysisTable {
  private String[] columns;
  private final List<String> rows = new ArrayList<String>();
}