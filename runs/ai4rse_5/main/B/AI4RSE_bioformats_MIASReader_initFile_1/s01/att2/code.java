@Override
protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFromResultsFile(id);
    return;
  }

  if (!isGroupFiles()) {
    initSingleFile(id);
    return;
  }

  initGroupedFiles(id);
}

private void initFromResultsFile(String id) throws FormatException, IOException {
  Location plate = findPlateForResultsFile(id);
  String tiff = findFirstTiff(plate);
  if (tiff == null) {
    throw new FormatException("Could not locate an appropriate TIFF file.");
  }
  initFile(tiff);
}

private Location findPlateForResultsFile(String id) {
  Location base = new Location(id).getAbsoluteFile();
  Location parent = base.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedList(experiment, true);
    return plates.length == 0 ? experiment : new Location(experiment, plates[0]);
  }

  return "results".equals(parent.getName()) ? parent.getParentFile() : parent;
}

private String findFirstTiff(Location plate) throws IOException {
  for (String name : sortedList(plate, true)) {
    if (!name.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, name);
    for (String file : sortedList(well, true)) {
      String path = new Location(well, file).getAbsolutePath();
      if (isTiff(path) && isThisType(path)) {
        return path;
      }
    }
  }
  return null;
}

private void initSingleFile(String id) throws FormatException, IOException {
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

private void initGroupedFiles(String id) throws FormatException, IOException {
  analysisFiles = new ArrayList<AnalysisFile>();

  LOGGER.info("Building list of TIFF files");

  DatasetLocations locations = resolveDatasetLocations(id);
  collectBatchAnalysisFiles(
    locations.experiment, locations.plateNumber, analysisFiles);

  List<String> wellDirectories = collectPlateContents(locations.plate);
  LOGGER.debug("Found {} wells.", wellDirectories.size());

  WellLayout layout = buildWellLayout(wellDirectories);
  populateCoreMetadata(layout);

  LOGGER.info("Populating metadata hashtable");
  populateAnalysisMetadata();

  LOGGER.info("Populating MetadataStore");
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populatePlateMetadata(
    store, locations.experiment, locations.plateName, wellDirectories.size());
}

private DatasetLocations resolveDatasetLocations(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();

  if (!isPlateDirectoryName(plateName)) {
    plate = plate.getParentFile();
    plateName = plate.getName();
  }

  DatasetLocations locations = new DatasetLocations();
  locations.plate = plate;
  locations.plateName = plateName;
  locations.plateNumber = Integer.parseInt(plateName.substring(0, 3));
  locations.experiment = plate.getParentFile();
  return locations;
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 && name.replaceAll("\\d", "").startsWith("-"));
}

private void collectBatchAnalysisFiles(
  Location experiment, int plateNumber, List<AnalysisFile> files)
{
  for (String directory : sortedList(experiment, true)) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    for (String result : sortedList(batchResults, true)) {
      Location file = new Location(batchResults, result);

      if (result.startsWith("NEO_Results")) {
        resultFile = file.getAbsolutePath();
        files.add(createAnalysisFile(resultFile, null, null));
      }
      else if (isPlateOutputFor(result, plateNumber)) {
        files.add(createAnalysisFile(file.getAbsolutePath(), 0, null));
      }
    }
  }
}

private boolean isPlateOutputFor(String name, int plateNumber) {
  if (!name.startsWith("NEO_PlateOutput_") || name.length() < 19) {
    return false;
  }
  return Integer.parseInt(name.substring(16, 19)) == plateNumber;
}

private List<String> collectPlateContents(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();

  for (String name : sortedList(plate, true)) {
    Location file = new Location(plate, name);

    if (isWellDirectoryName(file.getName())) {
      if (isValidWellDirectory(file)) {
        wellDirectories.add(file.getAbsolutePath());
      }
    }
    else if ("results".equals(file.getName())) {
      collectPlateAnalysisFiles(file);
    }
    else if ("Nugenesistemplate.txt".equals(file.getName())) {
      templateFile = file.getAbsolutePath();
    }
  }

  return wellDirectories;
}

private boolean isWellDirectoryName(String name) {
  return name.startsWith("Well") || name.length() == 4;
}

private boolean isValidWellDirectory(Location directory) {
  String[] contents = directory.list(true);
  if (contents == null) {
    return false;
  }

  Arrays.sort(contents);
  for (String name : contents) {
    if (isTiff(name) || new Location(directory, name).isDirectory()) {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String result : sortedList(resultsDirectory, true)) {
    if (isProprietaryStateFile(result)) {
      continue;
    }

    Integer well = null;
    if (result.toLowerCase().startsWith("well")) {
      well = Integer.valueOf(Integer.parseInt(result.substring(4, 8)) - 1);
    }

    String path = new Location(resultsDirectory, result).getAbsolutePath();
    analysisFiles.add(createAnalysisFile(path, 0, well));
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

private WellLayout buildWellLayout(List<String> wellDirectories)
  throws FormatException
{
  String[] wells = wellDirectories.toArray(new String[0]);
  Arrays.sort(wells);

  int wellCount = wells.length;
  readers = new MinimalTiffReader[wellCount][];
  tiffs = new String[wellCount][];
  wellNumber = new int[wellCount];

  WellLayout layout = new WellLayout(wellCount);

  for (int wellIndex = 0; wellIndex < wellCount; wellIndex++) {
    populateWell(wells[wellIndex], wellIndex, layout);
  }

  return layout;
}

private void populateWell(
  String wellPath, int wellIndex, WellLayout layout) throws FormatException
{
  Location well = new Location(wellPath);
  wellNumber[wellIndex] = parseWellNumber(well.getName());

  String[] contents = sortedList(well, true);
  List<String> files = collectDirectTiffs(well, contents);

  if (files.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(well, contents, files, layout, wellIndex);
  }

  String[] wellTiffs = files.toArray(new String[0]);
  if (ArrayUtils.isEmpty(wellTiffs)) {
    throw new FormatException("Empty dataset - No tiff files were found.");
  }

  parseFilePattern(wellTiffs[0], layout, wellIndex);

  Arrays.sort(wellTiffs);
  tiffs[wellIndex] = wellTiffs;
  readers[wellIndex] = createReaders(wellTiffs.length);

  LOGGER.debug("Well {} has {} files.", wellIndex, wellTiffs.length);
}

private int parseWellNumber(String wellName) {
  return Integer.parseInt(wellName.replaceAll("Well", "")) - 1;
}

private List<String> collectDirectTiffs(Location directory, String[] contents) {
  List<String> files = new ArrayList<String>();
  for (String name : contents) {
    if (isTiff(name)) {
      files.add(new Location(directory, name).getAbsolutePath());
    }
  }
  return files;
}

private void collectChannelTiffs(
  Location well, String[] contents, List<String> files,
  WellLayout layout, int wellIndex)
{
  for (String name : contents) {
    Location channel = new Location(well, name);
    if (name.length() != 1 || !channel.isDirectory()) {
      continue;
    }

    layout.cCount[wellIndex]++;
    for (String tiff : sortedList(channel, true)) {
      if (isTiff(tiff)) {
        files.add(new Location(channel, tiff).getAbsolutePath());
      }
    }
  }
}

private void parseFilePattern(
  String firstTiffPath, WellLayout layout, int wellIndex)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();
  String[] allFiles = sortedList(parent, false);
  List<String> names = new ArrayList<String>();

  for (String file : allFiles) {
    names.add(new Location(parent, file).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null, names.toArray(new String[0]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();
  layout.order[wellIndex] = "XY";

  for (int block = blocks.length - 1; block >= 0; block--) {
    String normalized = normalizePatternBlock(blocks[block]);
    processPatternBlock(
      normalized, block, counts[block], layout, wellIndex);
  }
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf('_') + 1);
}

private void processPatternBlock(
  String block, int blockIndex, int count,
  WellLayout layout, int wellIndex) throws FormatException
{
  if ("z".equals(block)) {
    layout.zCount[wellIndex] = count;
    layout.order[wellIndex] += 'Z';
  }
  else if ("t".equals(block)) {
    layout.tCount[wellIndex] = count;
    layout.order[wellIndex] += 'T';
  }
  else if ("mode".equals(block)) {
    layout.cCount[wellIndex] = count;
    layout.order[wellIndex] += 'C';
  }
  else if ("im".equals(block)) {
    tileRows = count;
  }
  else if (block.isEmpty()) {
    tileCols = count;
  }
  else if (isNumericBlock(block)) {
    processNumericPatternBlock(
      blockIndex, count, layout, wellIndex);
  }
  else {
    throw new FormatException("Unsupported block '" + block);
  }
}

private boolean isNumericBlock(String block) {
  return block.replaceAll("\\d", "").isEmpty();
}

private void processNumericPatternBlock(
  int blockIndex, int count, WellLayout layout, int wellIndex)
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
      layout.order[wellIndex] += 'Z';
      break;
    case 1:
      layout.tCount[wellIndex] = count;
      layout.order[wellIndex] += 'T';
      break;
    default:
      break;
  }
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] wellReaders = new MinimalTiffReader[count];
  for (int i = 0; i < count; i++) {
    wellReaders[i] = new MinimalTiffReader();
  }
  return wellReaders;
}

private void populateCoreMetadata(WellLayout layout)
  throws FormatException, IOException
{
  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  readers[0][0].setId(tiffs[0][0]);
  tileWidth = readers[0][0].getSizeX();
  tileHeight = readers[0][0].getSizeY();
  tileCols = tileCols == 0 ? 1 : tileCols;
  tileRows = tileRows == 0 ? 1 : tileRows;

  core.clear();
  bpp = new int[tiffs.length];

  for (int series = 0; series < tiffs.length; series++) {
    CoreMetadata metadata = createCoreMetadata(layout, series);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(WellLayout layout, int series) {
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = atLeastOne(layout.zCount[series]);
  metadata.sizeC = atLeastOne(layout.cCount[series]);
  metadata.sizeT = atLeastOne(layout.tCount[series]);
  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = readers[0][0].getPixelType();
  metadata.sizeC *= readers[0][0].getSizeC();
  metadata.rgb = readers[0][0].isRGB();
  metadata.littleEndian = readers[0][0].isLittleEndian();
  metadata.interleaved = readers[0][0].isInterleaved();
  metadata.indexed = readers[0][0].isIndexed();
  metadata.falseColor = readers[0][0].isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(layout.order[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * layout.cCount[series];
  metadata.imageCount = atLeastOne(metadata.imageCount);

  return metadata;
}

private int atLeastOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  String completed = order;
  if (completed.indexOf('Z') < 0) {
    completed += 'Z';
  }
  if (completed.indexOf('C') < 0) {
    completed += 'C';
  }
  if (completed.indexOf('T') < 0) {
    completed += 'T';
  }
  return completed;
}

private void populateAnalysisMetadata() throws IOException {
  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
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
    if (line.isEmpty()) {
      continue;
    }

    if (line.startsWith("******") && line.endsWith("******")) {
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
    addAnalysisRows(columns, rows);
  }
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

private void addAnalysisRows(String[] columns, List<String> rows) {
  for (String row : rows) {
    String[] values = row.split("\t");
    int columnCount = Math.min(columns.length, values.length);

    for (int column = 3; column < columnCount; column++) {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] + " " + columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellID = values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellID);
      }
    }
  }
}

private void populatePlateMetadata(
  MetadataStore store, Location experiment, String plateName, int wellCount)
  throws FormatException, IOException
{
  determineWellColumns(wellCount);
  initializePlate(store, wellCount);
  populateWells(store, wellCount);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level == MetadataLevel.MINIMUM) {
    return;
  }

  populateExtendedPlateMetadata(store, experiment, plateName, wellCount);
  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlays(store);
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

private void initializePlate(MetadataStore store, int wellCount) {
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionID =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionID, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount = wellCount >= wellColumns ? wellCount / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(rowCount), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);
}

private void populateWells(MetadataStore store, int wellCount) {
  for (int well = 0; well < wellCount; well++) {
    int wellIndex = wellNumber[well];
    int row = wellIndex / wellColumns;
    int column = wellIndex % wellColumns;
    String rowName = FormatTools.getWellRowName(row);

    String wellID = MetadataTools.createLSID("Well", 0, well);
    store.setWellID(wellID, 0, well);
    store.setWellRow(new NonNegativeInteger(row), 0, well);
    store.setWellColumn(new NonNegativeInteger(column), 0, well);

    String imageID = MetadataTools.createLSID("Image", well);
    String sampleID = MetadataTools.createLSID("WellSample", 0, well, 0);

    store.setWellSampleID(sampleID, 0, well, 0);
    store.setWellSampleIndex(new NonNegativeInteger(well), 0, well, 0);
    store.setImageID(imageID, well);
    store.setImageName("Well " + rowName + (column + 1), well);
    store.setWellSampleImageRef(imageID, 0, well, 0);
    store.setPlateAcquisitionWellSampleRef(sampleID, 0, 0, well);
  }
}

private void populateExtendedPlateMetadata(
  MetadataStore store, Location experiment, String plateName, int wellCount)
  throws IOException
{
  String experimentID = MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentID, 0);
  store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String displayName = plateName.substring(plateName.indexOf('-') + 1);
  store.setPlateName(displayName, 0);
  store.setPlateExternalIdentifier(displayName, 0);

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
    int well = position[0];

    if (name.endsWith("detail.txt")) {
      nextROI = populateDetailRois(file, position, nextROI, store);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextROI = populateChannelOverlay(
        file, position, well, nextROI, colors, store);
    }
    else if (name.endsWith("overlay.tif")) {
      nextROI += parseMasks(store, well, nextROI, file);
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

  List<String> columns = Arrays.asList(lines[header].split("\t"));
  for (int row = header + 1; row < lines.length; row++) {
    populateROI(
      columns, lines[row].split("\t"), position[0], nextROI++,
      position[1], position[2], store);
  }

  return nextROI;
}

private int findDetailHeader(String[] lines) {
  int index = 0;
  while (index < lines.length && !lines[index].startsWith("Label")) {
    index++;
  }
  return index;
}

private int populateChannelOverlay(
  String file, int[] position, int well, int nextROI,
  Color[] colors, MetadataStore store)
  throws FormatException, IOException
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextROI;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException ignored) {
    // Color metadata is optional.
  }

  if (colors[channel] == null) {
    return nextROI;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextROI += parseMasks(store, well, nextROI, file);
  }
  return nextROI;
}

private boolean isTiff(String name) {
  String lowerCaseName = name.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private String[] sortedList(Location location, boolean includeHidden) {
  String[] values = location.list(includeHidden);
  if (values == null) {
    return new String[0];
  }
  Arrays.sort(values);
  return values;
}

private static final class DatasetLocations {
  private Location experiment;
  private Location plate;
  private String plateName;
  private int plateNumber;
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